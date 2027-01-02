import AlKitab
import Foundation
import SwiftUI
import UIKit
import UniformTypeIdentifiers

struct QuranReaderView: View {
    let labels: AppLabels
    let languageTag: String
    let appColors: AppPaletteColors
    let readerColors: ReaderPaletteColors?

    @AppStorage("reader.position") private var savedPosition = ""
    @AppStorage("reader.ios.arabic_scale") private var arabicScale = 1.0
    @AppStorage("reader.ios.text_script") private var textScript = "uthmani"
    @AppStorage("reader.ios.use_imported_font") private var useImportedFont = false
    @StateObject private var fonts = ReaderFontStore()
    @State private var showsFontImporter = false
    @State private var showsMushaf = false
    @State private var mushafStart: VerseReference?
    @State private var mushafPosition: VerseReference?
    @ScaledMetric(relativeTo: .title2) private var arabicPointSize: CGFloat = 29
    @Environment(\.locale) private var locale
    @EnvironmentObject private var readingResources: ReaderResourcePreferences
    @State private var translations: [OfflineTranslation] = []
    @State private var wordByWord: WordByWordPayload?
    @State private var canonicalWords: [Int32: [String]] = [:]
    @State private var tafsirRequest: TafsirRequest?
    @State private var chapters: [QuranChapterTitle] = []
    @State private var request: ReadingRequest?
    @State private var content: ReaderSectionContent?
    @State private var scrollRequest: VerseScrollRequest?
    @State private var pendingScrollID: Int32?
    @State private var showsIndex = false
    @State private var loadFailed = false

    private var background: Color {
        Color(argb: readerColors?.backgroundArgb ?? appColors.backgroundArgb)
    }

    private var foreground: Color {
        Color(argb: readerColors?.foregroundArgb ?? appColors.foregroundArgb)
    }

    private var accent: Color {
        Color(argb: readerColors?.secondaryArgb ?? appColors.accentArgb)
    }

    var body: some View {
        Group {
            if let content {
                verseScroll(content)
                    .safeAreaInset(edge: .bottom, spacing: 0) {
                        sectionControls(content.section)
                    }
            } else if loadFailed {
                Text(labels.text("strMsgSomethingWrong"))
                    .padding()
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
            } else {
                ProgressView()
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
            }
        }
        .foregroundStyle(foreground)
        .background(background.ignoresSafeArea())
        .tint(accent)
        .navigationTitle(labels.text("strTitleQuran"))
        .navigationBarTitleDisplayMode(.inline)
        .toolbarBackground(background, for: .navigationBar)
        .toolbarBackground(.visible, for: .navigationBar)
        .toolbar {
            ToolbarItem(placement: .principal) {
                Button {
                    showsIndex = true
                } label: {
                    Label(sectionTitle, systemImage: "list.bullet")
                        .lineLimit(1)
                }
            }
            ToolbarItem(placement: .primaryAction) {
                readingMenu
            }
        }
        .sheet(isPresented: $showsIndex) {
            QuranReaderIndex(
                labels: labels,
                chapters: chapters,
                content: content,
                onSection: openSection,
                onVerse: scrollToVerse
            )
        }
        .sheet(isPresented: $showsMushaf, onDismiss: restoreMushafPosition) {
            MushafReaderView(
                labels: labels, appColors: appColors, readerColors: readerColors,
                initialVerse: mushafStart, onPosition: rememberMushafPosition
            )
        }
        .sheet(item: $tafsirRequest) { request in
            TafsirResourceView(
                request: request, labels: labels, background: background, foreground: foreground,
                accent: accent, arabicFont: arabicFont, textScript: textScript, translations: translations
            )
        }
        .fileImporter(isPresented: $showsFontImporter, allowedContentTypes: [.font]) { result in
            switch result {
            case .success(let url): if fonts.install(from: url) { useImportedFont = true }
            case .failure: fonts.importFailed = true
            }
        }
        .alert(labels.text("content_import_error_font"), isPresented: $fonts.importFailed) {
            Button(labels.text("strLabelDone"), role: .cancel) {}
        }
        .onChange(of: textScript) { _ in reloadCurrentPosition() }
        .task(id: readingResources.revision) {
            await loadReadingResources()
        }
        .task(id: languageTag) {
            await loadChapterTitles()
        }
        .task {
            guard request == nil else { return }
            let saved = ReaderNavigation.shared.restorePosition(encoded: savedPosition)
            if let section = saved?.section ?? ReaderNavigation.shared.section(type: .chapter, number: 1) {
                request = ReadingRequest(section: section, verse: saved?.verse)
            }
        }
        .task(id: request?.id) {
            guard let request else { return }
            await loadSection(request)
        }
    }

    private var readingMenu: some View {
        Menu {
            Button {
                mushafStart = ReaderNavigation.shared.restorePosition(encoded: savedPosition)?.verse
                mushafPosition = nil
                showsMushaf = true
            } label: {
                Label(labels.text("modeMushaf"), systemImage: "book")
            }

            Picker(labels.text("strTitleScripts"), selection: $textScript) {
                ForEach(QuranScripts.shared.bundledTextScripts, id: \.self) { code in
                    Text(QuranScripts.shared.localizedName(code: code, languageTag: languageTag)).tag(code)
                }
            }

            Menu(labels.text("backupCustomFonts")) {
                if let installed = fonts.installedFont {
                    Picker(labels.text("backupCustomFonts"), selection: $useImportedFont) {
                        Text(labels.text("theme_default")).tag(false)
                        Text(installed.displayName).tag(true)
                    }
                }
                Button(labels.text("labelImport")) { showsFontImporter = true }
            }

            Picker(labels.text("strTitleReaderTextSizeArabic"), selection: $arabicScale) {
                ForEach([1.0, 1.25, 1.5, 2.0, 2.5, 3.0], id: \.self) { scale in
                    Text(scale.formatted(.percent.locale(locale))).tag(scale)
                }
            }
        } label: {
            Label(labels.text("strTitleScripts"), systemImage: "ellipsis.circle")
        }
    }

    private var arabicFont: Font {
        let size = arabicPointSize * CGFloat(arabicScale)
        if useImportedFont, let imported = fonts.installedFont {
            return imported.swiftUIFont(size: size)
        }
        if textScript == QuranScripts.shared.bundledTextScripts.first {
            return ReaderFontStore.bundled?.swiftUIFont(size: size) ?? .system(size: size)
        }
        return .system(size: size)
    }

    private func rememberMushafPosition(_ reference: VerseReference) {
        mushafPosition = reference
        let current = content?.section
        let inCurrentSection = content?.verses.contains(where: { $0.reference == reference }) == true
        let chapter = ReaderNavigation.shared.section(type: .chapter, number: reference.chapterNo)
        if let section = inCurrentSection ? current : chapter {
            savedPosition = ReaderPosition(section: section, verse: reference).encode()
        }
    }

    private func restoreMushafPosition() {
        if let reference = mushafPosition, reference != mushafStart {
            reloadCurrentPosition()
        }
    }

    private func reloadCurrentPosition() {
        guard let saved = ReaderNavigation.shared.restorePosition(encoded: savedPosition) else { return }
        content = nil
        scrollRequest = nil
        pendingScrollID = nil
        loadFailed = false
        request = ReadingRequest(section: saved.section, verse: saved.verse)
    }

    private var sectionTitle: String {
        guard let section = request?.section else { return labels.text("strTitleQuran") }
        switch section.type {
        case .chapter:
            return chapters.first(where: { $0.chapterNo == section.number })?.name
                ?? labels.number("strLabelSurah", value: section.number, locale: locale)
        case .juz:
            return labels.number("strLabelJuzNo", value: section.number, locale: locale)
        default:
            return labels.number("labelHizbNo", value: section.number, locale: locale)
        }
    }

    private func verseScroll(_ content: ReaderSectionContent) -> some View {
        GeometryReader { viewport in
            ScrollViewReader { proxy in
                ScrollView {
                    LazyVStack(spacing: 0) {
                        ForEach(content.verses, id: \.id) { verse in
                            verseRow(verse)
                                .background {
                                    GeometryReader { row in
                                        Color.clear.preference(
                                            key: VerseFrames.self,
                                            value: [verse.id: row.frame(in: .named("reader"))]
                                        )
                                    }
                                }
                        }
                    }
                    .padding(.horizontal)
                }
                .coordinateSpace(name: "reader")
                .onPreferenceChange(VerseFrames.self) { frames in
                    trackPosition(content: content, frames: frames, height: viewport.size.height)
                }
                .task(id: scrollRequest) {
                    guard let scrollRequest else { return }
                    await Task.yield()
                    guard !Task.isCancelled else { return }
                    proxy.scrollTo(scrollRequest.verseID, anchor: .top)
                }
            }
        }
    }

    private func verseRow(_ verse: QuranCorpusVerse) -> some View {
        let reference = verse.reference
        let citation = "\(reference.chapterNo.formatted(.number.locale(locale))):\(reference.verseNo.formatted(.number.locale(locale)))"
        let chapter = chapters.first { $0.chapterNo == reference.chapterNo }?.name
        let source = chapter.map { "\($0) \(citation)" } ?? citation
        let shareText = "\(verse.text)\n[\(source)]"

        return VStack(alignment: .leading, spacing: 12) {
            HStack {
                Text(citation)
                    .font(.subheadline)
                    .monospacedDigit()
                    .foregroundStyle(accent)
                    .environment(\.layoutDirection, .leftToRight)
                Spacer()
                Menu {
                    Button {
                        UIPasteboard.general.string = shareText
                    } label: {
                        Label(labels.text("strLabelCopy"), systemImage: "doc.on.doc")
                    }
                    ShareLink(item: shareText) {
                        Label(labels.text("strLabelShare"), systemImage: "square.and.arrow.up")
                    }
                } label: {
                    Label(labels.text("strTitleVerseOptions"), systemImage: "ellipsis.circle")
                        .labelStyle(.iconOnly)
                        .frame(minWidth: 44, minHeight: 44)
                }
            }

            Text(verbatim: verse.text)
                .font(arabicFont)
                .multilineTextAlignment(.leading)
                .frame(maxWidth: .infinity, alignment: .leading)
                .environment(\.layoutDirection, .rightToLeft)
                .padding(.bottom, 12)

            ForEach(translations, id: \.id) { edition in
                if let translated = edition.book.verse(reference: reference) {
                    VerseTranslationView(edition: edition, verse: translated, labels: labels)
                }
            }

            if let wordByWord {
                let meanings = ReadingResources.shared.meanings(book: wordByWord, reference: reference)
                if let words = canonicalWords[reference.id], !meanings.isEmpty {
                    WordMeaningsView(words: words, meanings: meanings, labels: labels)
                }
            }

            if let tafsir = readingResources.choices["tafsir"]?.first {
                Button {
                    tafsirRequest = TafsirRequest(sourceID: tafsir, reference: reference)
                } label: {
                    Label(labels.text("strTitleTafsir"), systemImage: "book")
                        .font(.subheadline)
                        .padding(.vertical, 4)
                }
                .buttonStyle(.borderless)
            }

            Divider()
        }
        .padding(.top, 12)
    }

    private func sectionControls(_ section: ReaderSection) -> some View {
        HStack {
            sectionButton(section, direction: -1)
            Spacer()
            sectionButton(section, direction: 1)
        }
        .padding(.horizontal)
        .padding(.vertical, 6)
        .background(background)
        .overlay(alignment: .top) { Divider() }
    }

    private func sectionButton(_ section: ReaderSection, direction: Int32) -> some View {
        let next = direction > 0
        let adjacent = section.adjacent(direction: direction)
        let labelKey: String
        switch section.type {
        case .chapter: labelKey = next ? "nextChapter" : "previousChapter"
        case .juz: labelKey = next ? "nextJuz" : "previousJuz"
        default: labelKey = next ? "nextHizb" : "previousHizb"
        }
        return Button {
            if let adjacent { openSection(adjacent) }
        } label: {
            Label(labels.text(labelKey), systemImage: next ? "chevron.forward" : "chevron.backward")
                .labelStyle(.iconOnly)
                .frame(minWidth: 44, minHeight: 44)
        }
        .disabled(adjacent == nil)
    }

    private func openSection(_ section: ReaderSection) {
        content = nil
        scrollRequest = nil
        pendingScrollID = nil
        loadFailed = false
        request = ReadingRequest(section: section, verse: nil)
    }

    private func scrollToVerse(_ verse: VerseReference) {
        guard let section = content?.section else { return }
        savedPosition = ReaderPosition(section: section, verse: verse).encode()
        pendingScrollID = verse.id
        scrollRequest = VerseScrollRequest(verseID: verse.id)
    }

    private func trackPosition(content: ReaderSectionContent, frames: [Int32: CGRect], height: CGFloat) {
        guard request?.section == content.section else { return }
        let visibleIDs = frames.filter { $0.value.maxY > 1 && $0.value.minY < height }.keys
        if let pendingScrollID {
            if visibleIDs.contains(pendingScrollID) { self.pendingScrollID = nil }
            return
        }
        guard let firstID = visibleIDs.min(),
              let reference = content.verses.first(where: { $0.id == firstID })?.reference else { return }
        let encoded = ReaderPosition(section: content.section, verse: reference).encode()
        if encoded != savedPosition { savedPosition = encoded }
    }

    private func loadReadingResources() async {
        let choices = readingResources.choices
        let revision = readingResources.revision
        let store = ResourceStore.shared
        let editions = await store.translationEditions(ids: choices["translation"] ?? [])
        let words = await store.wordByWordEdition(id: choices["wbw"]?.first)
        guard !Task.isCancelled, readingResources.revision == revision else { return }
        translations = editions
        wordByWord = words
    }

    private func loadChapterTitles() async {
        guard let path = databasePath else { return }
        let tag = languageTag
        let titles = await Task.detached(priority: .userInitiated) {
            try? BundledQuranCorpus(databasePath: path).chapterTitles(languageTag: tag)
        }.value
        guard !Task.isCancelled else { return }
        chapters = titles ?? []
    }

    private func loadSection(_ request: ReadingRequest) async {
        guard let path = databasePath else {
            loadFailed = true
            return
        }
        let section = request.section
        let script = QuranScripts.shared.bundledTextScript(preferredCode: textScript)
        let sectionData = await Task.detached(priority: .userInitiated) {
            let corpus = BundledQuranCorpus(databasePath: path)
            let visible = try? corpus.readSection(section: section, scriptCode: script)
            let canonical = script == "uthmani" ? nil : (try? corpus.readSection(section: section, scriptCode: "uthmani"))
            return (visible, canonical)
        }.value
        guard !Task.isCancelled, self.request?.id == request.id else { return }
        guard let result = sectionData.0, let position = result.resolvePosition(preferredVerse: request.verse),
              let verse = position.verse else {
            loadFailed = true
            return
        }

        if verse != result.verses.first?.reference {
            pendingScrollID = verse.id
            scrollRequest = VerseScrollRequest(verseID: verse.id)
        }
        let wordSource = script == "uthmani" ? result.verses : (sectionData.1?.verses ?? [])
        canonicalWords = Dictionary(uniqueKeysWithValues: wordSource.map { ($0.id, $0.words) })
        content = result
        savedPosition = position.encode()
    }

    private var databasePath: String? {
        Bundle.main.url(forResource: "alkitab", withExtension: "db")?.path
    }
}

private struct ReadingRequest {
    let id = UUID()
    let section: ReaderSection
    let verse: VerseReference?
}

private struct VerseScrollRequest: Equatable {
    let id = UUID()
    let verseID: Int32
}

private struct VerseFrames: PreferenceKey {
    static let defaultValue: [Int32: CGRect] = [:]

    static func reduce(value: inout [Int32: CGRect], nextValue: () -> [Int32: CGRect]) {
        value.merge(nextValue()) { _, new in new }
    }
}

private extension VerseReference {
    var id: Int32 { QuranMeta.shared.getAyahId(chapterNo: chapterNo, verseNo: verseNo) }
}

private extension QuranCorpusVerse {
    var id: Int32 { reference.id }
}
