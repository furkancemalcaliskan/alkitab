import AlKitab
import SwiftUI

struct SetupView: View {
    let settings: AppSettingsView
    let onComplete: () -> Void

    @EnvironmentObject private var preferences: ReaderResourcePreferences
    @State private var index = 0
    @State private var automaticOffer = false
    @State private var automaticTask: Task<Void, Never>?
    @State private var automaticUnavailable = false

    private let steps = OnboardingFlow.shared.steps(includeResources: true)

    var body: some View {
        let labels = settings.labels
        let step = steps[index].id
        let isLastStep = index == steps.count - 1

        NavigationStack {
            Form {
                if automaticTask != nil {
                    ProgressView(labels.text("textDownloading"))
                } else {
                    setupSection(step)
                }
            }
            .scrollContentBackground(.hidden)
            .background(Color(argb: settings.colors.backgroundArgb).ignoresSafeArea())
            .navigationTitle(title(for: step))
            .safeAreaInset(edge: .bottom) {
                HStack {
                    if let automaticTask {
                        Button(labels.text("strLabelCancel")) { automaticTask.cancel() }
                    } else {
                        if index > 0 {
                            Button(labels.text("strLabelBack")) { index -= 1 }
                        }
                        Spacer()
                        Button(labels.text(isLastStep ? "strLabelDone" : "strLabelNext")) {
                            if isLastStep {
                                onComplete()
                            } else if step == "theme" {
                                automaticOffer = true
                            } else {
                                index += 1
                            }
                        }
                        .buttonStyle(.borderedProminent)
                    }
                }
                .padding()
                .background(Color(argb: settings.colors.surfaceArgb))
            }
            .confirmationDialog(labels.text("onboardAutoResourcesTitle"), isPresented: $automaticOffer, titleVisibility: .visible) {
                Button(labels.text("onboardAutoResourcesDownload")) { startAutomaticSetup() }
                Button(labels.text("onboardAutoResourcesManual")) { openManualSetup() }
                Button(labels.text("strLabelCancel"), role: .cancel) {}
            } message: {
                Text(labels.text("onboardAutoResourcesDescription"))
            }
            .alert(labels.text("onboardAutoResourcesUnavailable"), isPresented: $automaticUnavailable) {
                Button(labels.text("strLabelDone"), role: .cancel) {}
            }
        }
    }

    @ViewBuilder
    private func setupSection(_ step: String) -> some View {
        switch step {
        case "language":
            Section {
                settings.languagePicker
            } footer: {
                Text(settings.labels.text("onboardDescLanguage"))
            }
        case "theme":
            Section {
                settings.appearancePickers
            } footer: {
                Text(settings.labels.text("onboardDescTheme"))
            }
        case "translations":
            Section {
                resourceLink(.translation)
            } footer: {
                Text(settings.labels.text("onboardDescTranslations"))
            }
        default:
            Section {
                resourceLink(.tafsir)
                if let wbw = ResourceCatalog.shared.kinds.first(where: { $0.key == "wbw" }) {
                    resourceLink(wbw)
                }
            } footer: {
                Text(settings.labels.text("onboardDescTafsir"))
            }
        }
    }

    private func title(for step: String) -> String {
        switch step {
        case "language": return settings.labels.text("strTitleAppLanguage")
        case "theme": return settings.labels.text("strTitleTheme")
        case "translations": return settings.labels.text("strTitleTranslations")
        default: return settings.labels.text("strTitleTafsir")
        }
    }

    private func resourceLink(_ kind: ResourceKind) -> some View {
        NavigationLink(settings.labels.text(kind.titleKey)) {
            ResourceDownloadsView(kind: kind, labels: settings.labels, languageTag: settings.languageTag)
        }
        .listRowBackground(Color(argb: settings.colors.surfaceArgb))
    }

    private func openManualSetup() {
        index = steps.firstIndex(where: { $0.id == "translations" }) ?? index
    }

    private func startAutomaticSetup() {
        let language = settings.languageTag
        automaticTask = Task {
            defer { automaticTask = nil }

            let store = ResourceStore.shared
            do {
                let translation = try await store.preferredInstallation(kind: .translation, languageTag: language)
                let tafsir: String?
                if translation == nil {
                    tafsir = nil
                } else {
                    tafsir = try await store.preferredInstallation(kind: .tafsir, languageTag: language)
                }
                guard let pair = ReadingResourceSelection.shared.readyPair(translationId: translation, tafsirId: tafsir) else {
                    openManualSetup()
                    automaticUnavailable = true
                    return
                }
                let wbw: String?
                if let kind = ResourceCatalog.shared.kinds.first(where: { $0.key == "wbw" }) {
                    wbw = try? await store.preferredInstallation(kind: kind, languageTag: language)
                } else {
                    wbw = nil
                }
                try Task.checkCancellation()
                preferences.applyAutomatic(translation: pair.translationId, tafsir: pair.tafsirId, wbw: wbw)
                onComplete()
            } catch {
                openManualSetup()
                if !Task.isCancelled { automaticUnavailable = true }
            }
        }
    }
}
