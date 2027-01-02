import AlKitab
import SwiftUI

extension ResourceKind {
    var titleKey: String {
        switch self {
        case .translation: return "strTitleTranslations"
        case .tafsir: return "strTitleTafsir"
        default: return "wordByWord"
        }
    }
}

struct ResourceDownloadsView: View {
    let kind: ResourceKind
    let labels: AppLabels
    let languageTag: String

    @EnvironmentObject private var preferences: ReaderResourcePreferences
    @State private var catalog: [ContentResource] = []
    @State private var installed: [InstalledResource] = []
    @State private var progress: [String: Int] = [:]
    @State private var downloads: [String: Task<Void, Never>] = [:]
    @State private var catalogFailed = false
    @State private var downloadFailed = false

    private let store = ResourceStore.shared

    var body: some View {
        List {
            if !offlineEntries.isEmpty {
                Section(labels.text("strLabelDownloaded")) {
                    ForEach(offlineEntries, id: \.id) { item in
                        selectionToggle(id: item.id, title: item.title, author: item.author, language: item.languageName)
                    }
                }
            }
            if catalog.isEmpty {
                if catalogFailed {
                    Button(labels.text("strLabelRetry")) { Task { await refresh() } }
                } else {
                    ProgressView()
                }
            } else {
                ForEach(catalog, id: \.id) { entry in
                    resourceRow(entry)
                }
            }
        }
        .navigationTitle(labels.text(kind.titleKey))
        .task { await refresh() }
        .refreshable { await refresh() }
        .alert(labels.text("strMsgSomethingWrong"), isPresented: $downloadFailed) {
            Button(labels.text("strLabelDone"), role: .cancel) {}
        }
    }

    private var offlineEntries: [InstalledResource] {
        let visibleIDs = Set(catalog.map(\.id))
        return installed.filter { !visibleIDs.contains($0.id) }
    }

    private func resourceRow(_ entry: ContentResource) -> some View {
        let installedRevision = installed.first(where: { $0.id == entry.id })?.revision
        return VStack(alignment: .leading, spacing: 8) {
            if installedRevision == nil {
                description(title: entry.title, author: entry.author, language: entry.languageName)
            } else {
                selectionToggle(id: entry.id, title: entry.title, author: entry.author, language: entry.languageName)
            }

            if let task = downloads[entry.id] {
                HStack {
                    if let percent = progress[entry.id], percent > 0 {
                        ProgressView(value: Double(percent), total: 100)
                    } else {
                        ProgressView()
                    }
                    Button(labels.text("strLabelCancel")) { task.cancel() }
                        .buttonStyle(.borderless)
                }
            } else if installedRevision == entry.revision {
                Label(labels.text("strLabelDownloaded"), systemImage: "checkmark.circle")
                    .font(.footnote)
                    .foregroundStyle(.secondary)
            } else {
                Button(labels.text(installedRevision == nil ? "strTitleDownloadTranslations" : "strLabelUpdate")) {
                    install(entry)
                }
                .buttonStyle(.borderless)
            }
        }
        .padding(.vertical, 4)
    }

    private func selectionToggle(id: String, title: String, author: String, language: String) -> some View {
        Toggle(isOn: Binding(
            get: { preferences.contains(kind: kind, id: id) },
            set: { preferences.set(kind: kind, id: id, selected: $0) }
        )) {
            description(title: title, author: author, language: language)
        }
    }

    private func description(title: String, author: String, language: String) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(title)
            let detail = [author, language].filter { !$0.isEmpty && $0 != title }.joined(separator: " · ")
            if !detail.isEmpty {
                Text(detail).font(.subheadline).foregroundStyle(.secondary)
            }
        }
    }

    private func refresh() async {
        installed = await store.installed(kind: kind)
        do {
            let entries = try await store.catalog(kind: kind)
            let preferred = ResourceCatalog.shared.suggested(resources: entries, kind: kind, effectiveLanguage: languageTag)
            catalog = preferred.map { first in [first] + entries.filter { $0.id != first.id } } ?? entries
            catalogFailed = false
        } catch {
            if !Task.isCancelled { catalogFailed = true }
        }
    }

    private func install(_ entry: ContentResource) {
        let id = entry.id
        downloads[id] = Task {
            defer {
                downloads.removeValue(forKey: id)
                progress.removeValue(forKey: id)
            }
            do {
                try await store.install(entry) { percentage in
                    Task { @MainActor in
                        if downloads[id] != nil { progress[id] = percentage }
                    }
                }
                installed = await store.installed(kind: kind)
                preferences.markInstalled()
            } catch {
                if !Task.isCancelled { downloadFailed = true }
            }
        }
    }
}
