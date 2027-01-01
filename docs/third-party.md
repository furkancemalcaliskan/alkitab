# Third-party resources

Downloadable content and recitations have their own sources and terms. The [Al-Kitab Content catalog](https://github.com/furkancemalcaliskan/alkitab-content) lists those resources and their providers.

Spotlight video sharing uses short clips from downloaded QuranicAudio recordings. The share caption credits Quran Foundation and the reciter. See the [Quran Foundation Developer Terms](https://api-docs.quran.com/legal/developer-terms/).

## Bundled UI and reading fonts

Android UI typography uses a subset of Google Sans v14.000 from [Google Fonts](https://github.com/google/fonts/tree/d4eb04601981780781306966afb88e876652bab4/ofl/googlesans). The [SIL Open Font License 1.1](../androidApp/src/main/assets/google_sans_ofl.txt) ships with the app. The bundled fonts retain Latin, Greek, and Cyrillic coverage, common punctuation, and the original variation axes. Android 7 and characters outside the included scripts use system fonts.

Translation and tafsir body text, word-by-word translations, and transliterations use the unmodified Lora static fonts produced by [the source revision recorded by Google Fonts](https://github.com/cyrealtype/Lora-Cyrillic/tree/403b1a66ca2e79f81d749c5299559e168591a4df/fonts/ttf). Regular, italic, semibold, and semibold italic ship with the [SIL Open Font License 1.1](../androidApp/src/main/assets/lora_ofl.txt). Unsupported glyphs use system fallback, and Arabic and Urdu retain their dedicated reading fonts.

The Google Sans subsets were generated with FontTools 4.61.1. Apply the following options to the upstream upright and italic variable fonts with `fonttools subset`.

```text
--unicodes=U+0020-024F,U+02B0-052F,U+1D00-1FFF,U+2000-206F,U+2070-209F,U+20A0-20CF,U+2100-214F,U+2190-21FF,U+2212,U+2C60-2C7F,U+2DE0-2DFF,U+A640-A69F,U+A720-A7FF,U+AB30-AB6F,U+FEFF,U+FFFD
--layout-features=* --name-IDs=* --name-languages=*
```
