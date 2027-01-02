import AlKitab
import SwiftUI

struct AppSettingsView: View {
    let labels: AppLabels
    let colors: AppPaletteColors
    let languageTag: String
    @Binding var language: String
    @Binding var themeMode: String
    @Binding var appPalette: String
    @Binding var readerPalette: String

    var body: some View {
        Form {
            languagePicker
            appearancePickers
            ForEach(ResourceCatalog.shared.kinds, id: \.key) { kind in
                NavigationLink(labels.text(kind.titleKey)) {
                    ResourceDownloadsView(kind: kind, labels: labels, languageTag: languageTag)
                }
                .listRowBackground(Color(argb: colors.surfaceArgb))
            }
        }
        .scrollContentBackground(.hidden)
        .background(Color(argb: colors.backgroundArgb).ignoresSafeArea())
    }

    var languagePicker: some View {
        Picker(labels.text("strTitleAppLanguage"), selection: $language) {
            Text(labels.text("strLabelSystemDefault")).tag("default")
            ForEach(AppLanguages.shared.supported, id: \.tag) { choice in
                Text(verbatim: choice.nativeName).tag(choice.tag)
            }
        }
        .listRowBackground(Color(argb: colors.surfaceArgb))
    }

    @ViewBuilder
    var appearancePickers: some View {
        Picker(labels.text("theme_mode"), selection: $themeMode) {
            ForEach(ThemePreferences.shared.modes, id: \.id) { mode in
                Text(labels.text(mode.labelKey)).tag(mode.id)
            }
        }
        .listRowBackground(Color(argb: colors.surfaceArgb))

        Picker(labels.text("theme_colors"), selection: $appPalette) {
            ForEach(ThemePreferences.shared.appPalettes, id: \.id) { palette in
                Text(labels.text(palette.labelKey)).tag(palette.id)
            }
        }
        .listRowBackground(Color(argb: colors.surfaceArgb))

        Picker(labels.text("reader_theme"), selection: $readerPalette) {
            ForEach(ThemePreferences.shared.readerPalettes, id: \.id) { palette in
                Text(labels.text(palette.labelKey)).tag(palette.id)
            }
        }
        .listRowBackground(Color(argb: colors.surfaceArgb))
    }
}
