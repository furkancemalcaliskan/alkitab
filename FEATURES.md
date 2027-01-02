# Al-Kitab features

An offline-first Quran reader for Android 7.0 and later.

## iOS development builds

The native iOS reader uses the bundled Arabic Quran. Browse surahs, juz and hizb ranges, jump to an ayah, and resume from the last reading position. The reader follows the selected palette and supports larger Arabic text, verse copying, and sharing. The 604-page Uthmani Mushaf uses the bundled atlas and links page verses to the verse reader. The verse reader supports bundled Uthmani and IndoPak text and can use an imported TTF or OTF font offline. Settings can download and update translations, tafsirs, and word-by-word packages. Choose installed translations, tafsir, and word meanings in Settings or during setup. Automatic setup reuses available packages for the app language. The reader shows offline translation footnotes and grouped tafsir verses. The app keeps installed resources available if a replacement fails or is cancelled.

## Privacy and offline use

- Read the bundled Arabic Quran without an internet connection or an account.
- Reading progress, bookmarks, and collections are stored on the device.
- Download translations, tafsirs, recitations, and other optional resources for offline use. Confirm before deleting downloaded resources.
- During first-run setup, choose your language and theme and preview the reader palette. Continue from Theme to download and select a translation and tafsir in your app language when both are available. Automatic setup also selects a word-by-word meaning package when one is available for that language. You can also choose your resources manually.

## Translations

- Choose from 23 translations in 20 languages.
- Download and select translations from the same list during onboarding and in Settings.
- Read multiple translations together and preview footnotes and referenced verses without leaving the reader.
- Import a custom translation from a file with Developer mode enabled.

## Recitations

- Choose from 22 Quran recitations and download them for offline playback.
- Adjust recitation playback speed, repeat passages, and follow the current verse with auto-scroll.
- Use Spotlight mode, background playback, and the home-screen recitation player widget.

## Tafsir

- Choose from 6 tafsirs in 6 languages. Download a tafsir before selecting it during onboarding or in Settings.
- Open verse references from the commentary and read passages that share a tafsir. The Quran card shows every verse and its translation for the commentary group.
- Import a custom tafsir from a file with Developer mode enabled.

## Word by word

- Download word meanings in 14 languages. English also includes transliteration.
- Play individual words where word audio is available.

## Reading and navigation

- Switch between Quran, Library, and Settings with the bottom bar. Returning to a tab from another tab opens it at its starting view.
- Read verse by verse, in Mushaf view, or in translation view. Use the reader header to jump to a surah, ayah, juz, hizb, or page.
- Choose the bundled Uthmani Hafs script or download IndoPak and King Fahd Complex scripts for offline reading. Remove downloaded scripts from the Scripts screen.
- [Import a custom Quran font](docs/custom-font/README.md) from a TTF or OTF file with Developer mode enabled.
- Preview and adjust Arabic and translation/tafsir text sizes in Settings. The same settings apply to the tafsir reader. Wider windows offer text sizes up to 300%.

## Search and library

- Search the Arabic Quran or downloaded translations, use matching filters, and revisit previous searches. Voice search is available on devices with a compatible speech recognizer.
- Resume reading, bookmark a verse or verse range, and organize verses and notes in collections.
- Create a named pin in Library and attach it to a verse from the reader when ready. Linked pins show the full surah and verse reference. Long-press a pin to edit or delete it.
- Pinned verses use the selected pin color and icon. In Mushaf, reading-flow and translation views, the colored badge replaces the verse number.
- Tap a verse marker in Mushaf, reading-flow or translation view to play recitation from that verse.
- Export and import bookmarks, verse pins, collections, and settings. Include custom fonts, translations, or tafsirs in a [ZIP backup](backup/README.md). Schedule automatic backups to a file you choose.

## Appearance and sharing

- Choose light, dark, or system appearance. Use the gold and forest-green default palette or select Green and other built-in palettes, including AMOLED. Dynamic color is available on supported Android versions.
- Choose a separate reader palette or let the reader follow the app theme. Preview the choice with the Bismillah.
- Cycle between the standard reader, fullscreen with the compact header, and fullscreen without the header.
- Use the app interface in 23 languages.
- Share verses as text or images. Copied text includes the localized surah and verse reference.
- Preview and create vertical or horizontal Spotlight clips at 360p, 480p, 720p, or 1080p. Choose a range in one surah and optionally follow individual words. Clips run up to 60 seconds with a downloaded QuranicAudio recitation, and the final card shows the surah and verse range.

Content counts reflect the [Al-Kitab Content catalog snapshot](https://github.com/furkancemalcaliskan/alkitab-content/tree/e75ebfb143658929342f63cdb519b8157f96f6de) and can change as the catalog is updated.
