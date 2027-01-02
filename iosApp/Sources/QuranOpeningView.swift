import AlKitab
import Foundation
import SwiftUI

struct QuranOpeningView: View {
    let labels: AppLabels
    let appColors: AppPaletteColors
    let readerColors: ReaderPaletteColors?
    @State private var openingVerse: String?
    @State private var loadFailed = false

    var body: some View {
        ScrollView {
            VStack(spacing: 24) {
                if let openingVerse {
                    Text(verbatim: openingVerse)
                        .font(.title2)
                        .multilineTextAlignment(.center)
                        .environment(\.layoutDirection, .rightToLeft)
                } else if loadFailed {
                    Text(labels.text("strMsgSomethingWrong"))
                } else {
                    ProgressView()
                }
            }
            .frame(maxWidth: .infinity)
            .padding(24)
            .foregroundStyle(Color(argb: readerColors?.foregroundArgb ?? appColors.foregroundArgb))
        }
        .background(Color(argb: readerColors?.backgroundArgb ?? appColors.backgroundArgb).ignoresSafeArea())
        .task {
            guard let url = Bundle.main.url(forResource: "alkitab", withExtension: "db") else {
                loadFailed = true
                return
            }

            let path = url.path
            let text = await Task.detached(priority: .userInitiated) {
                try? BundledQuranCorpus(databasePath: path)
                    .verse(chapterNo: 1, verseNo: 1, scriptCode: "uthmani")?.text
            }.value

            guard !Task.isCancelled else { return }
            openingVerse = text
            loadFailed = text == nil
        }
    }
}
