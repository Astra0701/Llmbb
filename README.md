# PureGram

Android content-filtering prototype. The complete source archive is stored in `.upload/` and extracted by GitHub Actions for the APK build.

## Build

Open the Actions tab and inspect the latest **PureGram Android build** run. The APK is published as the `puregram-apk` workflow artifact when the build succeeds.

The project uses Kotlin, Android AccessibilityService, TensorFlow Lite, and a local HTML/CSS/JavaScript WebView interface. Filtering categories are individually selectable; unsupported categories remain disabled and are clearly labelled.

This is an experimental prototype. It requires Android 11+ for screenshot-based filtering and does not guarantee detection of every item or video frame.