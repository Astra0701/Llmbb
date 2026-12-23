# PureGram 0.3

PureGram is an experimental, on-device Android content-filtering prototype. Its interface is built with HTML/CSS/JavaScript in a local WebView; the Android AccessibilityService captures and samples the visible screen and a TensorFlow Lite model classifies image regions.

## Changes in 0.3

- Protection is supported in Instagram and YouTube; there is no app picker.
- Removed the confidence slider. The prototype uses a fixed model threshold.
- Added a full-screen opaque matte cover after an image region is classified as explicit. It stays in place during scrolling and provides a button to return to the Android home screen. Android system navigation remains available.
- Explicit adult and suggestive content are independent options. Suggestive is off by default.
- Other categories are visibly disabled because the bundled model has no corresponding labels.
- Settings are stored locally on the device.

Ordinary clothing, swimwear, sportswear, dancing and makeup are not explicit content by themselves.

## Important limitations

- Filtering requires Android 11 or later; the app's minimum install version is Android 8.
- The app samples only a few screen regions about every 1.5 seconds. It does not inspect every video frame; content may briefly appear or be missed.
- The model is a general NSFW image classifier, not a perfect explicit-content detector. False positives and misses are possible.
- This version does not semantically analyze visible text or website domains.
- Because screenshots are used, other visible parts of Instagram or YouTube may also be processed temporarily in memory. Images are not saved or sent; the app has no INTERNET permission.
- Secure windows, Android versions, or device manufacturers may prevent or restrict screenshot capture.
- The full-screen cover is a deterrent, not a tamper-proof lock. Android system navigation remains available, and users can leave the protected app or disable the accessibility service in Android settings.
- This prototype has not been validated on a physical device.

## Build

Use JDK 17 and Gradle 8.9:

```bash
bash scripts/fetch_model.sh
gradle testDebugUnitTest assembleDebug
```

See [docs/MODEL.md](docs/MODEL.md) for the model source and license.
