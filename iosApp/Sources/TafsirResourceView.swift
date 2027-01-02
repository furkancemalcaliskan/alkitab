import AlKitab
import Foundation
import SwiftUI

struct TafsirRequest: Identifiable {
    let sourceID: String
    let reference: VerseReference

    var id: Int32 {
        QuranMeta.shared.getAyahId(chapterNo: reference.chapterNo, verseNo: reference.verseNo)
    }
}

struct TafsirResourceView: View {
    let request: TafsirRequest
    let labels: AppLabels
    let background: Color
    let foreground: Color
    let accent: Color
    let arabicFont: Font
    let textScript: String
    let translations: [OfflineTranslation]

    @Environment(\.dismiss) private var dismiss
    @Environment(\.locale) private var locale
    @State private var tafsir: OfflineTafsir?
    @State private var verses: [QuranCorpusVerse] = []
    @State private var finished = false

    var body: some View {
        NavigationStack {
            Group {
                if let tafsir {
                    ScrollView {
                        VStack(alignment: .leading, spacing: 18) {
                            groupedVerses(tafsir.content.references)
                            Text(tafsir.title)
                                .font(.headline)
                            Text(verbatim: tafsir.content.text)
                                .textSelection(.enabled)
                                .frame(maxWidth: .infinity, alignment: .leading)
                                .environment(
                                    \.layoutDirection,
                                    ReaderLanguage.shared.isRtlLanguage(langCode: tafsir.languageTag) ? .rightToLeft : .leftToRight
                                )
                        }
                        .padding()
                    }
                } else if finished {
                    Text(labels.text("noResults"))
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                } else {
                    ProgressView().frame(maxWidth: .infinity, maxHeight: .infinity)
                }
            }
            .background(background.ignoresSafeArea())
            .foregroundStyle(foreground)
            .tint(accent)
            .navigationTitle(labels.text("strTitleTafsir"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbarBackground(background, for: .navigationBar)
            .toolbarBackground(.visible, for: .navigationBar)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(labels.text("strLabelDone")) { dismiss() }
                }
            }
        }
        .task(id: request.id) { await loadTafsir() }
    }

    private func groupedVerses(_ references: [VerseReference]) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            if let first = references.first, let last = references.last {
                Text(rangeTitle(first: first, last: last))
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(accent)
                    .environment(\.layoutDirection, .leftToRight)
            }

            ForEach(verses, id: \.reference) { verse in
                Text(verbatim: verse.text)
                    .font(arabicFont)
                    .multilineTextAlignment(.leading)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .environment(\.layoutDirection, .rightToLeft)

                ForEach(translations, id: \.id) { edition in
                    if let translated = edition.book.verse(reference: verse.reference) {
                        VerseTranslationView(edition: edition, verse: translated, labels: labels)
                    }
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(14)
        .background(accent.opacity(0.08), in: RoundedRectangle(cornerRadius: 16))
    }

    private func rangeTitle(first: VerseReference, last: VerseReference) -> String {
        let chapter = first.chapterNo.formatted(.number.locale(locale))
        let start = first.verseNo.formatted(.number.locale(locale))
        let end = last.verseNo.formatted(.number.locale(locale))
        return first == last ? "\(chapter):\(start)" : "\(chapter):\(start)–\(end)"
    }

    private func loadTafsir() async {
        defer { if !Task.isCancelled { finished = true } }
        guard let entry = try? await ResourceStore.shared.tafsir(id: request.sourceID, reference: request.reference),
              let url = Bundle.main.url(forResource: "alkitab", withExtension: "db") else { return }
        let references = Set(entry.content.references.map(\.verseNo))
        let reference = request.reference
        let script = QuranScripts.shared.bundledTextScript(preferredCode: textScript)
        let items = await Task.detached(priority: .userInitiated) {
            guard let section = ReaderNavigation.shared.section(type: .chapter, number: reference.chapterNo) else {
                return [QuranCorpusVerse]()
            }
            let corpus = BundledQuranCorpus(databasePath: url.path)
            return (try? corpus.readSection(section: section, scriptCode: script))?.verses.filter {
                references.contains($0.reference.verseNo)
            } ?? []
        }.value
        guard !Task.isCancelled else { return }
        verses = items
        tafsir = entry
    }
}
