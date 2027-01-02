import AlKitab
import Foundation
import SwiftUI

struct QuranReaderIndex: View {
    let labels: AppLabels
    let chapters: [QuranChapterTitle]
    let content: ReaderSectionContent?
    let onSection: (ReaderSection) -> Void
    let onVerse: (VerseReference) -> Void

    @Environment(\.dismiss) private var dismiss
    @Environment(\.locale) private var locale
    @State private var tab = IndexTab.chapters

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                Picker(labels.text("strTitleQuran"), selection: $tab) {
                    ForEach(IndexTab.allCases, id: \.self) { item in
                        Text(labels.text(item.rawValue)).tag(item)
                    }
                }
                .pickerStyle(.segmented)
                .padding()

                List {
                    switch tab {
                    case .chapters:
                        ForEach(chapters, id: \.chapterNo) { chapter in
                            Button {
                                selectSection(type: .chapter, number: chapter.chapterNo)
                            } label: {
                                HStack {
                                    Text(chapter.chapterNo.formatted(.number.locale(locale)))
                                        .monospacedDigit()
                                        .foregroundStyle(.secondary)
                                    Text(chapter.name)
                                        .foregroundStyle(.primary)
                                    if chapter.arabicName != chapter.name {
                                        Spacer()
                                        Text(chapter.arabicName)
                                            .foregroundStyle(.secondary)
                                            .environment(\.layoutDirection, .rightToLeft)
                                    }
                                }
                            }
                        }
                    case .juz:
                        divisionList(type: .juz, label: "strLabelJuzNo")
                    case .hizb:
                        divisionList(type: .hizb, label: "labelHizbNo")
                    case .verses:
                        ForEach(content?.verses ?? [], id: \.reference) { verse in
                            Button(referenceTitle(verse.reference)) {
                                onVerse(verse.reference)
                                dismiss()
                            }
                        }
                    }
                }
                .listStyle(.plain)
            }
            .navigationTitle(labels.text("strTitleQuran"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(labels.text("strLabelDone")) { dismiss() }
                }
            }
        }
    }

    private func divisionList(type: ReadType, label: String) -> some View {
        ForEach(1...type.lastNumber, id: \.self) { number in
            Button(labels.number(label, value: number, locale: locale)) {
                selectSection(type: type, number: number)
            }
        }
    }

    private func selectSection(type: ReadType, number: Int32) {
        guard let section = ReaderNavigation.shared.section(type: type, number: number) else { return }
        onSection(section)
        dismiss()
    }

    private func referenceTitle(_ verse: VerseReference) -> String {
        let verseTitle = labels.number("strLabelVerseNo", value: verse.verseNo, locale: locale)
        guard let chapter = chapters.first(where: { $0.chapterNo == verse.chapterNo }) else {
            return verseTitle
        }
        return "\(chapter.name) · \(verseTitle)"
    }

    private enum IndexTab: String, CaseIterable {
        case chapters = "strTitleReaderChapters"
        case juz = "strTitleReaderJuz"
        case hizb = "strTitleReaderHizb"
        case verses
    }
}

extension AppLabels {
    func number(_ key: String, value: Int32, locale: Locale) -> String {
        let number = value.formatted(.number.locale(locale))
        return String(format: text(key), locale: locale, number)
    }
}
