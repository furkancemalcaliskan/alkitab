import AlKitab
import SwiftUI

@main
struct AlKitabApp: App {
    @Environment(\.locale) private var locale

    var body: some Scene {
        WindowGroup {
            Text("Al-Kitab")
                .font(.largeTitle)
                .environment(
                    \.layoutDirection,
                    ReaderLanguage.shared.isRtlLanguage(langCode: locale.identifier)
                        ? .rightToLeft : .leftToRight
                )
        }
    }
}
