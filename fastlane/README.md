# Android release preparation

Install Ruby 3.3, Bundler, a JDK 17-compatible Android build environment, and the Android SDK platform declared in `app/build.gradle.kts`. On Windows, use RubyInstaller with Devkit if Bundler needs to build native gems. Run from the repository root.

```sh
bundle install
bundle exec fastlane lanes
bundle exec fastlane android build_release_bundle
```

The lane uses the Gradle wrapper and writes `app/build/outputs/bundle/release/app-release.aab`. It works without signing credentials for local validation. A signed bundle requires the existing Gradle signing environment variables `ALKITAB_KEYSTORE_FILE`, `ALKITAB_KEYSTORE_PASSWORD`, `ALKITAB_KEY_ALIAS`, and `ALKITAB_KEY_PASSWORD`. Keep credentials outside version control.

Check the bundle with [bundletool](https://developer.android.com/tools/bundletool).

```sh
java -jar bundletool.jar validate --bundle=app/build/outputs/bundle/release/app-release.aab
java -jar bundletool.jar dump manifest --bundle=app/build/outputs/bundle/release/app-release.aab --module=base
```

The manifest should show `com.alkitab.android` and the release version from Gradle.

Store listing metadata lives in [metadata/android](metadata/android). The [GitHub APK workflow](../.github/workflows/release.yml) remains the tag-triggered release path.

## First Google Play upload

1. Create the app with package name `com.alkitab.android` in [Play Console](https://play.google.com/console). In Play App Signing, choose your own existing Al-Kitab app signing key if GitHub and F-Droid installations should receive compatible Play updates. Use a separate upload key for Play submissions. Follow the [Play App Signing instructions](https://developer.android.com/studio/publish/app-signing).
2. Build from the release tag with the upload keystore configured through the signing variables above. Validate the AAB and verify its signature with `jarsigner -verify app/build/outputs/bundle/release/app-release.aab`. Use the same package name, version name and version code as the corresponding release APK.
3. In **Test and release → Testing → Internal testing**, create a release and upload the signed AAB manually. Add testers and follow the [Play release checklist](https://support.google.com/googleplay/android-developer/answer/9859348).
4. For the store listing, start from the existing descriptions. Prepare the Play icon, feature graphic and screenshots in Play Console and complete the dashboard declarations, including Data safety and foreground service usage for recitation playback and downloads, where requested. Check the [closed testing requirements](https://support.google.com/googleplay/android-developer/answer/14151465) for new personal developer accounts before planning production.

## Validate later uploads

After the first manual upload, enable the Google Play Developer API and grant the service account app-level access to Al-Kitab and its testing tracks. Keep the credentials JSON outside the checkout. Set `GOOGLE_APPLICATION_CREDENTIALS` to its absolute path locally.

```sh
bundle exec fastlane android validate_play_internal aab:app/build/outputs/bundle/release/app-release.aab
```

The lane validates a signed bundle using Google's internal testing track without committing the edit or updating the store listing. Use an unused version code for a new bundle. See [Fastlane Supply](https://docs.fastlane.tools/actions/supply/#setup).
