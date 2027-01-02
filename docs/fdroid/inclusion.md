# Al-Kitab inclusion review

[Merge request !61760](https://gitlab.com/fdroid/fdroiddata/-/merge_requests/61760) is the initial F-Droid submission for Al-Kitab (`com.alkitab.android`). Furkan Cemal Çalışkan maintains Al-Kitab and submitted the merge request as [`furkanc.caliskan`](https://gitlab.com/furkanc.caliskan). The [project README](../../README.md) credits the original project and its contributors. The application source is under [GPL-3.0](../../LICENSE).

The fork adds independent reader themes, named verse pins, and backup and restore for custom fonts, translations, and tafsirs. See the [feature list](../../FEATURES.md) for the available reading and study features.

## Bundled and downloaded resources

- Both platforms package the [same Arabic Quran database](../../shared/assets/db/alkitab.db). Both platforms package the default [Uthmani Mushaf glyph atlas](../../shared/assets/atlas/uthmani/6x/). These resources are available on a fresh offline install. The database lineage goes back to [the inherited Mushaf database import](https://github.com/furkancemalcaliskan/alkitab/commit/ce720b7bfe6fe7a8771fa75f940727e66ea654e5). The [atlas history and packaging notes](README.md#bundled-mushaf-atlas) identify the inherited revision and the four original entries.
- The [Al-Kitab Content catalog](https://github.com/furkancemalcaliskan/alkitab-content) is used at runtime for optional resources, including translations, tafsirs, and fonts. Recitation audio is downloaded from the providers listed in the catalog. Downloaded resources are stored on the device for offline use. The APK builds from the application repository alone.
- The [third-party notices](../third-party.md) identify the UI and reading font licenses. The bundled `uthmanic_hafs.ttf` carries a King Fahd Glorious Quran Printing Complex copyright notice and an embedded license permitting use, copying, and distribution subject to conditions. The license restricts sale and modification of the font software.
- The four bundled atlas files match the inherited archive entries byte for byte. The font and text inputs, generator revision, and redistribution terms for that atlas still need confirmation. The bundled database also contains word data, navigation and Mushaf layouts, localized surah names, search indexes, and related-verse data. Its repository history identifies the imported database but leaves some source datasets and terms unidentified.
- The bundled `quran_common.ttf` names QUL in its font metadata. QUL documents its [Juz name font as `quran-common.ttf`](https://qul.tarteel.ai/resources/font/juz-name-font?tab=licence) and marks its license as unconfirmed. The published TTF checksum differs from the bundled file, so the exact revision and its terms still need confirmation. The inherited `suracon.ttf` identifies its family and version but has no copyright or license entry in its font metadata. Its attribution and terms still need confirmation.

## Build directory for KMP releases

For the first release containing the Android module move, set `subdir: androidApp` on its new F-Droid build entry and verify the generated recipe before submission. The existing build entries use the `app` directory in their tagged source revisions.

## Listing and eligibility

The [English Fastlane listing](../../fastlane/metadata/android/en-US/) contains both descriptions, the icon, five phone screenshots, and the changelog for the planned v1.2.0 version code `231111151`. Verify these files against the release tag and its actual version code before referencing the tag in the merge request.

The Al-Kitab repository was created on 2026-11-30. Its public release history is available as evidence under [Inclusion Policy Quality Control point 6](https://f-droid.org/docs/Inclusion_Policy/#quality-control). On 2026-12-13 the [GitHub Releases API](https://api.github.com/repos/furkancemalcaliskan/alkitab/releases) reported 19 APK downloads across v1.0.0 (2), v1.1.0 (11), and v1.1.1 (6). GitHub counts downloads per asset.

Al-Kitab is submitted by its maintainer, Furkan Cemal Çalışkan, under its own application ID, `com.alkitab.android`. Build and signature results are recorded in the [release verification guide](README.md).
