import AlKitab
import Foundation
import SwiftUI

@main
struct AlKitabApp: App {
    var body: some Scene {
        WindowGroup {
            QuranOpeningView()
        }
    }
}

private struct QuranOpeningView: View {
    @Environment(\.locale) private var locale
    @State private var openingVerse: String?
    @State private var loadFailed = false

    var body: some View {
        VStack(spacing: 24) {
            Text("Al-Kitab")
                .font(.largeTitle)

            if let openingVerse {
                Text(verbatim: openingVerse)
                    .font(.title2)
                    .multilineTextAlignment(.center)
                    .environment(\.layoutDirection, .rightToLeft)
            } else if loadFailed {
                Text("Couldn’t open the bundled Quran.")
            } else {
                ProgressView()
            }
        }
        .padding()
        .environment(
            \.layoutDirection,
            ReaderLanguage.shared.isRtlLanguage(langCode: locale.identifier)
                ? .rightToLeft : .leftToRight
        )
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
