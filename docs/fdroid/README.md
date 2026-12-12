# F-Droid release verification

Use a clean Linux checkout of the GitHub release tag, Temurin 17.0.21.1+2, Android SDK platform 37 and Build Tools 36.0.0. The Gradle wrapper selects the Gradle version. Build without the `ALKITAB_KEYSTORE_*` and `ALKITAB_KEY_*` signing settings.

```sh
sh ./gradlew --no-daemon :app:assembleRelease
apksigner verify --print-certs Al-Kitab-v1.1.0.apk
apksigcopier compare --unsigned Al-Kitab-v1.1.0.apk \
  app/build/outputs/apk/release/app-release-unsigned.apk
```

Download the signed reference APK from the matching GitHub release. `apksigcopier` copies the public APK signature to a temporary copy of the unsigned build and verifies it with `apksigner`. The signing key stays on the release side.

The [recipe](com.alkitab.android.yml) targets the v1.1.0 baseline. One clean Debian rebuild verified against the published APK after another clean rebuild reported an APK digest mismatch. Verify the release candidate independently before submitting it. For the first F-Droid submission, update the build entry and current version fields to the verified release. Use the release commit hash for `commit` and put the recipe in `metadata/com.alkitab.android.yml` in an fdroiddata fork. Run `fdroid lint com.alkitab.android` and `fdroid build com.alkitab.android:<versionCode>`, then open a merge request and check that its build verifies against the published APK.

See the [F-Droid submission guide](https://f-droid.org/en/docs/Submitting_to_F-Droid_Quick_Start_Guide/) and [reproducible build documentation](https://f-droid.org/en/docs/Reproducible_Builds/).

## Bundled Mushaf atlas

The [Uthmani atlas assets](../../app/src/main/assets/atlas/uthmani/6x/) are the four unmodified entries from the bundle recorded in [the inherited atlas revision](https://github.com/furkancemalcaliskan/alkitab/commit/05b291103ba7e0c4f193b9b2380805e1bd2261c8). The three JSON files and PNG texture are visible to the source scanner and are bundled in the APK for offline reading on first launch. Optional atlas downloads still use the content catalog and ZIP import.
