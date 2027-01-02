import AlKitab
import Foundation
import SwiftUI

struct MushafReaderView: View {
    let labels: AppLabels
    let appColors: AppPaletteColors
    let readerColors: ReaderPaletteColors?
    let initialVerse: VerseReference?
    let onPosition: (VerseReference) -> Void

    @Environment(\.dismiss) private var dismiss
    @Environment(\.locale) private var locale
    @AppStorage("reader.ios.mushaf_page") private var savedPage = 1
    @State private var artwork: MushafArtwork?
    @State private var bismillah = ""
    @State private var page: MushafPage?
    @State private var pageNumber: Int32 = 0
    @State private var pageCount: Int32 = 0
    @State private var selectedVerse: VerseReference?
    @State private var showsVerse = false
    @State private var pageInput = ""
    @State private var showsPagePicker = false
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

    private var databasePath: String? {
        Bundle.main.url(forResource: "alkitab", withExtension: "db")?.path
    }

    var body: some View {
        NavigationStack {
            GeometryReader { geometry in
                let width = max(1, min(geometry.size.width - 28, 620))
                Group {
                    if let artwork, let page, page.number == pageNumber {
                        ScrollView {
                            VStack(spacing: 0) {
                                ForEach(page.lines, id: \.number) { line in
                                    pageLine(line, artwork: artwork, width: width)
                                }
                            }
                            .frame(width: width)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 14)
                        }
                        .id(page.number)
                        .simultaneousGesture(pageTurnGesture)
                    } else if loadFailed {
                        Text(labels.text("strMsgSomethingWrong"))
                            .padding()
                            .frame(maxWidth: .infinity, maxHeight: .infinity)
                    } else {
                        ProgressView().frame(maxWidth: .infinity, maxHeight: .infinity)
                    }
                }
            }
            .foregroundStyle(foreground)
            .background(background.ignoresSafeArea())
            .tint(accent)
            .navigationTitle(labels.text("modeMushaf"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbarBackground(background, for: .navigationBar)
            .toolbarBackground(.visible, for: .navigationBar)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(labels.text("strLabelDone")) { dismiss() }
                }
            }
            .safeAreaInset(edge: .bottom, spacing: 0) { navigationControls }
            .alert(labels.text("readingLayoutPage"), isPresented: $showsPagePicker) {
                TextField(labels.text("readingLayoutPage"), text: $pageInput)
                    .keyboardType(.numberPad)
                Button(labels.text("strLabelDone")) {
                    if let number = enteredPage { navigate(to: number) }
                }
                .disabled(enteredPage == nil)
                Button(labels.text("strLabelCancel"), role: .cancel) {}
            }
            .confirmationDialog(labels.text("strTitleVerseOptions"), isPresented: $showsVerse, presenting: selectedVerse) { verse in
                Button(labels.text("modeVerseByVerse")) {
                    onPosition(verse)
                    dismiss()
                }
                Button(labels.text("strLabelCancel"), role: .cancel) {}
            } message: { verse in
                Text(verseLabel(verse))
            }
        }
        .task { await loadReader() }
        .task(id: pageNumber) { await loadPage(pageNumber) }
    }

    private var navigationControls: some View {
        HStack {
            turnButton(direction: -1)
            Spacer()
            if pageNumber > 0 {
                Button {
                    pageInput = String(pageNumber)
                    showsPagePicker = true
                } label: {
                    Text(labels.number("strLabelPageNo", value: pageNumber, locale: locale))
                        .font(.subheadline.weight(.medium))
                        .frame(minHeight: 44)
                }
            }
            Spacer()
            turnButton(direction: 1)
        }
        .padding(.horizontal)
        .background(background)
        .overlay(alignment: .top) { Divider() }
        .environment(\.layoutDirection, .rightToLeft)
    }

    private func turnButton(direction: Int32) -> some View {
        let next = direction > 0
        let target = pageNumber + direction
        return Button {
            navigate(to: target)
        } label: {
            Label(labels.text(next ? "strLabelNext" : "strLabelBack"),
                  systemImage: next ? "chevron.forward" : "chevron.backward")
                .labelStyle(.iconOnly)
                .frame(minWidth: 44, minHeight: 44)
        }
        .disabled(!isValidPage(target))
    }

    private var pageTurnGesture: some Gesture {
        DragGesture(minimumDistance: 45).onEnded { value in
            let offset = value.translation
            guard abs(offset.width) > abs(offset.height) * 1.5 else { return }
            navigate(to: pageNumber + (offset.width > 0 ? 1 : -1))
        }
    }

    @ViewBuilder
    private func pageLine(_ line: MushafLine, artwork: MushafArtwork, width: CGFloat) -> some View {
        let size = width * 0.067
        switch line.kind {
        case .title:
            Text(verbatim: line.chapterName ?? "")
                .font(ReaderFontStore.bundled?.swiftUIFont(size: size) ?? .system(size: size))
                .foregroundStyle(accent)
                .frame(maxWidth: .infinity)
                .padding(.vertical, 9)
                .overlay(RoundedRectangle(cornerRadius: 8).strokeBorder(accent.opacity(0.4)))
                .padding(.vertical, 6)
        case .bismillah:
            Text(verbatim: bismillah)
                .font(ReaderFontStore.bundled?.swiftUIFont(size: size) ?? .system(size: size))
                .frame(maxWidth: .infinity)
                .padding(.vertical, 6)
        default:
            let geometry = artwork.atlas.layoutLine(line: line, width: Double(width), fontSize: Double(size))
            ZStack(alignment: .topLeading) {
                Canvas { graphics, _ in
                    artwork.draw(geometry.glyphs, in: graphics, color: foreground)
                }
                .accessibilityHidden(true)
                ForEach(geometry.verseRegions, id: \.verse) { region in
                    Button {
                        selectedVerse = region.verse
                        showsVerse = true
                    } label: {
                        Rectangle().fill(region.verse == selectedVerse ? accent.opacity(0.18) : .clear)
                            .contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                    .frame(width: region.width, height: geometry.height)
                    .position(x: region.x + region.width / 2, y: geometry.height / 2)
                    .accessibilityLabel(verseLabel(region.verse))
                }
            }
            .frame(width: width, height: geometry.height)
            .environment(\.layoutDirection, .leftToRight)
        }
    }

    private func verseLabel(_ verse: VerseReference) -> String {
        let chapter = verse.chapterNo.formatted(.number.locale(locale))
        let number = verse.verseNo.formatted(.number.locale(locale))
        return "\(chapter):\(number)"
    }

    private var enteredPage: Int32? {
        let digits = pageInput.compactMap(\.wholeNumberValue)
        guard digits.count == pageInput.count, digits.count <= 3,
              let number = Int32(digits.map(String.init).joined()), isValidPage(number) else { return nil }
        return number
    }

    private func isValidPage(_ number: Int32) -> Bool {
        number > 0 && number <= pageCount
    }

    private func navigate(to number: Int32) {
        guard isValidPage(number) else { return }
        selectedVerse = nil
        pageNumber = number
    }

    private func loadReader() async {
        guard let path = databasePath else {
            loadFailed = true
            return
        }
        let verse = initialVerse
        let assets = await Task.detached(priority: .userInitiated) {
            let database = BundledMushaf(databasePath: path)
            let count = (try? database.pageCount()) ?? 0
            let match = verse.flatMap { try? database.pageForVerse(verse: $0) } ?? 0
            let opening = try? BundledQuranCorpus(databasePath: path)
                .verse(chapterNo: 1, verseNo: 1, scriptCode: "uthmani")
            let bismillah = opening?.words.dropLast().joined(separator: " ") ?? ""
            return (MushafArtwork.load(), count, match, bismillah)
        }.value
        guard !Task.isCancelled else { return }
        guard let drawable = assets.0, assets.1 > 0 else {
            loadFailed = true
            return
        }
        artwork = drawable
        bismillah = assets.3
        pageCount = assets.1
        selectedVerse = assets.2 > 0 ? initialVerse : nil
        pageNumber = assets.2 > 0 ? assets.2 : min(max(Int32(clamping: savedPage), 1), pageCount)
    }

    private func loadPage(_ number: Int32) async {
        guard isValidPage(number), let path = databasePath else { return }
        loadFailed = false
        let result = await Task.detached(priority: .userInitiated) {
            try? BundledMushaf(databasePath: path).readPage(pageNumber: number)
        }.value
        guard !Task.isCancelled, pageNumber == number else { return }
        guard let result else { loadFailed = true; return }
        page = result
        savedPage = Int(number)
        if let anchor = selectedVerse ?? result.firstVerse { onPosition(anchor) }
    }
}
