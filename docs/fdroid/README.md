# F-Droid release verification

See the [inclusion review notes](inclusion.md) for the first submission's storefront and asset evidence.

## Build from the release commit

Use a separate, clean Linux checkout for each rebuild. Both builds must use the same source commit, Gradle wrapper and Android SDK packages. The GitHub release workflow uses Temurin 17.0.21.1+2. Record the buildserver image digest and JDK used by F-Droid alongside the results.

Install SDK Platform 37.0 and Build Tools 36.0.0. The SDK package name includes the minor version.

```sh
sdkmanager "platforms;android-37.0" "build-tools;36.0.0"
git rev-parse HEAD
java -version
sh ./gradlew --no-daemon --no-build-cache :app:assembleRelease
sha256sum app/build/outputs/apk/release/app-release-unsigned.apk
```

Keep the `ALKITAB_KEYSTORE_*` and `ALKITAB_KEY_*` settings unset in the rebuild environment. Compare the two unsigned APKs with `cmp`. If they differ, inspect them with `diffoscope` before treating the release as reproducible.

## Verify the draft APK before publishing

After the release workflow creates the draft, use the signed APK and checksum from that draft. Rebuild from a clean checkout of the exact tag and keep the reference APK outside that checkout. For the M2 release, run these commands from the directory containing the downloaded artifacts and replace the example rebuild path.

```sh
sha256sum -c SHA256SUMS.txt
apksigner verify --print-certs Al-Kitab-v1.2.0.apk
apksigcopier compare --unsigned Al-Kitab-v1.2.0.apk /path/to/app-release-unsigned.apk
```

Confirm the signer matches `AllowedAPKSigningKeys` in the F-Droid recipe. Record the tag commit, APK checksum, signer certificate fingerprint and comparison result on the release issue. Signature copying verifies the rebuild against the public signature and keeps the signing key on the release side.

## Verify the F-Droid submission

The [local recipe](com.alkitab.android.yml) records the v1.1.0 baseline. Its tag-based update configuration uses `AutoUpdateMode: Version` and matches stable `vMAJOR.MINOR.PATCH` tags. The signed APK URL uses the version in the build entry.

1. Resolve the public release tag to its full source commit with `git rev-parse 'v1.2.0^{commit}'`. Check the APK's package ID, version, and signer. Verify that the matching tag has the [Fastlane listing and changelog](inclusion.md#listing-and-eligibility).
2. In `metadata/com.alkitab.android.yml` on the `com.alkitab.android` branch of the [fdroiddata fork](https://gitlab.com/furkanc.caliskan/fdroiddata), replace the existing build entry with the verified release. Set `versionName`, `versionCode`, `commit`, `CurrentVersion`, and `CurrentVersionCode` from that release.
3. Run these commands in the fdroiddata checkout. Replace `231111151` if the released APK uses a different version code.

```sh
fdroid readmeta
fdroid rewritemeta com.alkitab.android
fdroid lint --format com.alkitab.android
fdroid checkupdates --allow-dirty com.alkitab.android
fdroid build --test --verbose com.alkitab.android:231111151
```

4. Update [MR !61760](https://gitlab.com/fdroid/fdroiddata/-/merge_requests/61760) from the `furkanc.caliskan` account with the release link and checklist evidence. Remove the empty RFP placeholder if there is no related RFP. Explain that the content catalog is a runtime data source, and document the measured size and ABI savings of the release APK when reviewing the universal APK.
5. Verify that the F-Droid pipeline for the latest MR commit passes, including `fdroid build` and `check apk`. Review the Reports tab and account for every checklist item, including the evidence and outstanding questions in the [inclusion notes](inclusion.md).

See the [F-Droid submission guide](https://f-droid.org/en/docs/Submitting_to_F-Droid_Quick_Start_Guide/) and [reproducible build documentation](https://f-droid.org/en/docs/Reproducible_Builds/).

## F-Droid metadata preflight

The local recipe matches the formatter output and passed `readmeta` and `lint --format` with the fdroiddata category configuration. On a scratch copy, `checkupdates --auto` discovered v1.1.1, read version code `231111150`, and generated the build entry with its full commit hash.

A separate test recipe built commit `1eeaac8f9fbf2dec94f3d81d6a3ff5514878959e` with `fdroid build --test` in the buildserver-trixie image. The resulting unsigned APK passed `fdroid scanner --exit-code`. It was 29.2 MB, with approximately 3.6 to 3.8 MB of ZIP-compressed libraries for the other ABIs in a single-ABI comparison. Repeat the size check and verify the public signed APK in the final submission pipeline.

## M2 preflight

Two independent unsigned Linux builds from commit `7717b1ba06047b106de20800c49cde93e465e5a5` matched byte for byte. The builds used the F-Droid buildserver-trixie image at digest `sha256:dee12d536b891127ee984a699ce6542486f652b740f9f8ed56a9fa5b9c8a2bf2`, Gradle 9.8.2, SDK Platform 37.0 revision 2, and Build Tools 36.0.0. One build used Temurin 17.0.21.1+2 and the other used Debian OpenJDK 21.0.13.1+2.

The SHA-256 was `283db6de5e0d8b95ad62e85fde347fea241fa27c9a3aa3c43c0b9f6783a8c540` for both APKs. This establishes the unsigned baseline for [#141](https://github.com/furkancemalcaliskan/alkitab/issues/141). Verify the exact signed draft APK before publishing v1.2.0.

## Bundled Mushaf atlas

The [Uthmani atlas assets](../../app/src/main/assets/atlas/uthmani/6x/) are the four unmodified entries from the bundle recorded in [the inherited atlas revision](https://github.com/furkancemalcaliskan/alkitab/commit/05b291103ba7e0c4f193b9b2380805e1bd2261c8). The three JSON files and PNG texture are visible to the source scanner and are bundled in the APK for offline reading on first launch. Optional atlas downloads still use the content catalog and ZIP import.
