<div align="center">

<img src="repo_assets/alkitab_transparent.png" alt="Al-Kitab icon" width="256" />

# Al-Kitab: Quran & Tafsir

**An open-source, offline-first Quran reader for Android.**

Read, study, and listen to the Quran with translations, tafsir, and recitations available for offline use.

</div>

## Features

- **Quran reading** — Read the Arabic Quran in verse or mushaf view, even without an internet connection.
- **Navigation** — Browse by surah, ayah, juz, hizb, or page.
- **Search & bookmarks** — Search the Quran, resume reading, and organize bookmarks into collections.
- **Translations & tafsir** — Download and manage translations and commentaries in supported languages.
- **Recitations** — Download Quran recitations for offline listening.

Explore the complete [feature list](FEATURES.md).

## Platforms

Al-Kitab currently targets **Android**. An iOS application is planned for future development.

## Content & resources

Downloadable translations, tafsirs, mushaf atlases, word-by-word data, audio timing data, and QPC fonts are maintained in the [Al-Kitab Content](https://github.com/furkancemalcaliskan/alkitab-content) repository.

Recitation audio is provided by the sources listed in the content catalog.

For custom content, see the guides for [translations](docs/custom-translation/README.md) and [tafsirs](docs/custom-tafsir/README.md).

## Support & privacy

[Support](SUPPORT.md) · [Privacy Policy](PRIVACY.md)

## Credits

Al-Kitab is a fork of [QuranApp](https://github.com/AlfaazPlus/QuranApp).

Special thanks to [Faisal Khan](https://github.com/faisalcodes), the AlfaazPlus contributors, and everyone who contributed to the original project.

The original project acknowledges QuranEnc, Tanzil, Quran.com, QuranDB, Tarteel, QuranicAudio, EveryAyah, and Qud.

## License

The application source code is licensed under the [GNU General Public License v3.0](LICENSE).

Third-party content, fonts, and audio recordings may be subject to separate licenses and usage terms. See the [content repository](https://github.com/furkancemalcaliskan/alkitab-content) for additional information.

Android UI typography uses a subset of Google Sans v14.000 from [Google Fonts](https://github.com/google/fonts/tree/d4eb04601981780781306966afb88e876652bab4/ofl/googlesans). The [SIL Open Font License 1.1](app/src/main/assets/google_sans_ofl.txt) ships with the app. The bundled fonts retain Latin, Greek, and Cyrillic coverage, common punctuation, and the original variation axes. Android 7 and characters outside the included scripts use system fonts.

Translation and tafsir body text, word-by-word translations, and transliterations use the unmodified Lora static fonts produced by [the source revision recorded by Google Fonts](https://github.com/cyrealtype/Lora-Cyrillic/tree/403b1a66ca2e79f81d749c5299559e168591a4df/fonts/ttf). Regular, italic, semibold, and semibold italic ship with the [SIL Open Font License 1.1](app/src/main/assets/lora_ofl.txt). Unsupported glyphs use system fallback, and Arabic and Urdu retain their dedicated reading fonts.

The Google Sans subsets were generated with FontTools 4.61.1. Apply the following options to the upstream upright and italic variable fonts with `fonttools subset`.

```text
--unicodes=U+0020-024F,U+02B0-052F,U+1D00-1FFF,U+2000-206F,U+2070-209F,U+20A0-20CF,U+2100-214F,U+2190-21FF,U+2212,U+2C60-2C7F,U+2DE0-2DFF,U+A640-A69F,U+A720-A7FF,U+AB30-AB6F,U+FEFF,U+FFFD
--layout-features=* --name-IDs=* --name-languages=*
```
