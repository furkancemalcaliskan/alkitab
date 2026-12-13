# Al-Kitab inclusion review

[Merge request !61760](https://gitlab.com/fdroid/fdroiddata/-/merge_requests/61760) is the initial F-Droid submission for Al-Kitab (`com.alkitab.android`). Furkan Cemal Çalışkan maintains Al-Kitab and submitted the merge request as [`furkanc.caliskan`](https://gitlab.com/furkanc.caliskan). The [project README](../../README.md) credits the original project and its contributors. The application source is under [GPL-3.0](../../LICENSE).

The fork adds independent reader themes, named verse pins, and backup and restore for custom fonts, translations, and tafsirs. See the [feature list](../../FEATURES.md) for the available reading and study features.

## Bundled and downloaded resources

- The Android app source tree contains the [Arabic Quran database](../../app/src/main/assets/db/alkitab.db) and the default Uthmani Mushaf glyph atlas. Both are available on a fresh offline install. The database lineage goes back to [the inherited Mushaf database import](https://github.com/furkancemalcaliskan/alkitab/commit/ce720b7bfe6fe7a8771fa75f940727e66ea654e5). The [atlas history and packaging notes](README.md#bundled-mushaf-atlas) identify the inherited revision and the four original entries.
- The [Al-Kitab Content catalog](https://github.com/furkancemalcaliskan/alkitab-content) is used at runtime for optional resources, including translations, tafsirs, and fonts. Recitation audio is downloaded from the providers listed in the catalog. Downloaded resources are stored on the device for offline use. The APK builds from the application repository alone.
- The [third-party notices](../third-party.md) identify the UI and reading font licenses. The bundled `uthmanic_hafs.ttf` carries a King Fahd Glorious Quran Printing Complex copyright notice and an embedded license permitting use, copying, and distribution subject to conditions. The license restricts sale and modification of the font software.
- The atlas revision establishes where the bundled files came from. The exact source inputs, generation recipe, and redistribution terms for that atlas are still unconfirmed. The source history also does not identify exact input versions and terms for all datasets in the bundled Quran database or for the inherited `quran_common.ttf` and `suracon.ttf` fonts. Keep these items open in the asset review. Review each asset's terms separately from the repository's code license.

## Listing and eligibility

The [English Fastlane listing](../../fastlane/metadata/android/en-US/) contains both descriptions, the icon, five phone screenshots, and the changelog for the planned v1.2.0 version code `231111151`. Verify these files against the release tag and its actual version code before referencing the tag in the merge request.

The Al-Kitab repository was created on 2026-11-30. For [Inclusion Policy Quality Control point 6](https://f-droid.org/docs/Inclusion_Policy/#quality-control), document the period of public active development or supply evidence for a listed exception for F-Droid to review. A decision on this point and any further upstream notification details requested for the fork should be recorded in the merge request before checking off eligibility. Build and signature results are recorded separately in the [release verification guide](README.md).
