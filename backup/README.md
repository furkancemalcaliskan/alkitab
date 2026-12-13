# Al-Kitab backups

Use **Settings → Export data** to select the data to export or restore. Bookmarks, linked and unlinked pins, collections, and settings use the JSON backup format. The app accepts older plain JSON and gzip-compressed JSON backups. Scheduled backups continue to use gzip-compressed JSON.

Select custom fonts, translations, or tafsirs to export one ZIP. Select any combination of those categories when restoring it. This works offline and includes files you imported yourself. Downloaded catalog resources can be downloaded again through the app.

## ZIP format

An Al-Kitab ZIP backup has two root files.

- `backup.json` is the existing [v2 backup document](schemas/backup-v2.schema.json).
- `manifest.json` has a numeric `version` of `1` and an `entries` array. Each entry has a `category` and an `id`. Fonts have a `fontName`. Translations and tafsirs have a `book` object with `slug`, `book`, `author`, `displayName`, `langCode`, `langName`, and `version`.

Payloads use these paths inside the ZIP.

| Category | Path | Payload |
| --- | --- | --- |
| `custom-fonts` | `custom-fonts/<id>.font` | Original TTF or OTF bytes |
| `custom-translations` | `custom-translations/<id>.json` | [Translation JSON](../docs/custom-translation/README.md) with verse text and footnotes |
| `custom-tafsirs` | `custom-tafsirs/<id>.json` | [Tafsir JSON](../docs/custom-tafsir/README.md) with text and verse groups |

The ZIP supports up to 512 entries and 128 MiB of uncompressed data. Each font is limited to 20 MiB. The manifest is limited to 1 MiB, and each JSON payload is limited to 32 MiB.

The app checks the archive and validates all selected custom files before installing them. A local custom item with the same ID is kept and counted as a conflict. Custom items are installed before reader settings, so settings can refer to the restored font, translations, or tafsir. If a storage or database error interrupts the restore, retry the same backup. Items already installed remain available.
