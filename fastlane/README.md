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

Store listing metadata lives in [metadata/android](metadata/android). This lane builds locally. The [GitHub APK workflow](../.github/workflows/release.yml) remains the tag-triggered release path.
