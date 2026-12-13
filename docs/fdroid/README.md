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

The [local recipe](com.alkitab.android.yml) records the v1.1.0 baseline. Once the verified release is public, update the existing F-Droid merge request with the new version, version code, full tag commit and signed APK URL. Run `fdroid lint com.alkitab.android` and `fdroid build com.alkitab.android:<versionCode>` against the updated recipe. Check the final GitLab pipeline, including `fdroid build` and `check apk`, before completing the submission checklist.

See the [F-Droid submission guide](https://f-droid.org/en/docs/Submitting_to_F-Droid_Quick_Start_Guide/) and [reproducible build documentation](https://f-droid.org/en/docs/Reproducible_Builds/).

## M2 preflight

Two independent unsigned Linux builds from commit `7717b1ba06047b106de20800c49cde93e465e5a5` matched byte for byte. The builds used the F-Droid buildserver-trixie image at digest `sha256:dee12d536b891127ee984a699ce6542486f652b740f9f8ed56a9fa5b9c8a2bf2`, Gradle 9.8.2, SDK Platform 37.0 revision 2, and Build Tools 36.0.0. One build used Temurin 17.0.21.1+2 and the other used Debian OpenJDK 21.0.13.1+2.

The SHA-256 was `283db6de5e0d8b95ad62e85fde347fea241fa27c9a3aa3c43c0b9f6783a8c540` for both APKs. This establishes the unsigned baseline for [#141](https://github.com/furkancemalcaliskan/alkitab/issues/141). Verify the exact signed draft APK before publishing v1.2.0.

## Bundled Mushaf atlas

The [Uthmani atlas assets](../../app/src/main/assets/atlas/uthmani/6x/) are the four unmodified entries from the bundle recorded in [the inherited atlas revision](https://github.com/furkancemalcaliskan/alkitab/commit/05b291103ba7e0c4f193b9b2380805e1bd2261c8). The three JSON files and PNG texture are visible to the source scanner and are bundled in the APK for offline reading on first launch. Optional atlas downloads still use the content catalog and ZIP import.
