import AlKitab
import Foundation
import SwiftUI

struct AlKitabRoot: View {
    @AppStorage("key.app.language") private var language = "default"
    @AppStorage("v2.theme_mode") private var themeMode = "app.theme.default"
    @AppStorage("v2.theme_color") private var appPalette = "default"
    @AppStorage("reader.palette") private var readerPalette = "default"
    @AppStorage("app.action.onboarding_required") private var setupRequired = true
    @Environment(\.colorScheme) private var colorScheme

    private var preferredScheme: ColorScheme? {
        ThemePreferences.shared.darkOverride(mode: themeMode).map {
            $0.boolValue ? .dark : .light
        }
    }

    var body: some View {
        let languageTag = AppLanguages.shared.effectiveTag(
            selectedTag: language,
            systemLanguages: Locale.preferredLanguages
        )
        let labels = AppLabels(languageTag: languageTag)
        let colors = ThemePreferences.shared.appColors(
            paletteId: appPalette,
            isDark: ThemePreferences.shared.isDark(mode: themeMode, systemIsDark: colorScheme == .dark)
        )
        let settings = AppSettingsView(
            labels: labels,
            colors: colors,
            language: $language,
            themeMode: $themeMode,
            appPalette: $appPalette,
            readerPalette: $readerPalette
        )

        Group {
            if setupRequired {
                SetupView(settings: settings) {
                    setupRequired = false
                }
            } else {
                TabView {
                    NavigationStack {
                        QuranReaderView(
                            labels: labels,
                            languageTag: languageTag,
                            appColors: colors,
                            readerColors: ThemePreferences.shared.readerPalettes
                                .first { $0.id == readerPalette }?.colors
                        )
                    }
                    .tabItem {
                        Label(labels.text("strTitleQuran"), systemImage: "book")
                    }

                    NavigationStack {
                        Text(labels.text("strMsgBookmarkNoItems"))
                            .font(.body)
                            .foregroundStyle(Color(argb: colors.foregroundArgb))
                            .frame(maxWidth: .infinity, maxHeight: .infinity)
                            .background(Color(argb: colors.backgroundArgb).ignoresSafeArea())
                            .navigationTitle(labels.text("library"))
                    }
                    .tabItem {
                        Label(labels.text("library"), systemImage: "bookmark")
                    }

                    NavigationStack {
                        settings
                            .navigationTitle(labels.text("strTitleSettings"))
                    }
                    .tabItem {
                        Label(labels.text("strTitleSettings"), systemImage: "gearshape")
                    }
                }
            }
        }
        .environment(\.locale, Locale(identifier: languageTag))
        .environment(
            \.layoutDirection,
            ReaderLanguage.shared.isRtlLanguage(langCode: languageTag) ? .rightToLeft : .leftToRight
        )
        .tint(Color(argb: colors.accentArgb))
        .preferredColorScheme(preferredScheme)
    }
}

struct AppLabels {
    private let bundle: Bundle?

    init(languageTag: String) {
        let localization: String
        switch languageTag {
        case "zh-CN": localization = "zh-Hans"
        case "zh-TW": localization = "zh-Hant"
        default: localization = languageTag
        }
        bundle = Bundle.main.url(forResource: localization, withExtension: "lproj")
            .flatMap { Bundle(url: $0) }
    }

    func text(_ key: String) -> String {
        bundle?.localizedString(forKey: key, value: nil, table: nil)
            ?? Bundle.main.localizedString(forKey: key, value: nil, table: nil)
    }
}

extension Color {
    init(argb: Int64) {
        self.init(
            red: Double((argb >> 16) & 255) / 255,
            green: Double((argb >> 8) & 255) / 255,
            blue: Double(argb & 255) / 255,
            opacity: Double((argb >> 24) & 255) / 255
        )
    }
}


[System Notification] Background shell session 'shell-83' (`JAVA_HOME=/home/furkancemalcaliskan/.local/share/JetBrains/Toolbox/apps/android-studio/jbr bash ./gradlew --offline -Pal...`) finished with exit status 0. Full output was saved to `/home/furkancemalcaliskan/.android/studio/agent/conversations/furkancemalcaliskan-cf52a3a1caa57039a8ffbfc9d5cc38/8b9095e3-c3b6-4275-9672-5d68bd4ec60a/session/agent/shell-logs/shell-83.log`. Call `interact_shell` with `sessionId="shell-83"` and `action="status"` if you need to inspect its final output.
