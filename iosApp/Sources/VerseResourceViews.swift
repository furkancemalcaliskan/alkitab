import AlKitab
import SwiftUI

struct VerseTranslationView: View {
    let edition: OfflineTranslation
    let verse: ReadingTranslation
    let labels: AppLabels

    @Environment(\.locale) private var locale

    var body: some View {
        VStack(alignment: .leading, spacing: 5) {
            Text(edition.title)
                .font(.caption)
                .foregroundStyle(.secondary)
            Text(verbatim: verse.text)
                .font(.body)
                .textSelection(.enabled)
            if !verse.footnotes.isEmpty {
                DisclosureGroup(labels.text("strTitleFootnotes")) {
                    VStack(alignment: .leading, spacing: 8) {
                        ForEach(verse.footnotes.indices, id: \.self) { index in
                            let note = verse.footnotes[index]
                            let number = note.number.formatted(.number.locale(locale))
                            Text(verbatim: "[\(number)] \(note.text)")
                                .font(.subheadline)
                                .textSelection(.enabled)
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(.top, 4)
                }
                .font(.subheadline)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .environment(
            \.layoutDirection,
            ReaderLanguage.shared.isRtlLanguage(langCode: edition.languageTag) ? .rightToLeft : .leftToRight
        )
    }
}

struct WordMeaningsView: View {
    let words: [String]
    let meanings: [ReadingWordMeaning]
    let labels: AppLabels

    var body: some View {
        DisclosureGroup(labels.text("wordByWord")) {
            VStack(alignment: .leading, spacing: 9) {
                ForEach(meanings, id: \.wordIndex) { item in
                    let index = Int(item.wordIndex)
                    if words.indices.contains(index) {
                        VStack(alignment: .leading, spacing: 3) {
                            Text(verbatim: words[index]).font(.title3)
                            if let meaning = item.translation {
                                Text(verbatim: meaning).font(.body)
                            }
                            if let transliteration = item.transliteration {
                                Text(verbatim: transliteration)
                                    .font(.subheadline)
                                    .foregroundStyle(.secondary)
                            }
                        }
                        .accessibilityElement(children: .combine)
                        .frame(maxWidth: .infinity, alignment: .leading)
                    }
                }
            }
            .padding(.top, 8)
        }
        .font(.subheadline)
    }
}
