# PureGram 0.7

## Changes in 0.7

- Instagram Explore and YouTube keep the matte screen-cover behavior after a positive detection.
- When a positive detection occurs on an Instagram Reels viewer surface, PureGram sends Instagram to the background and displays a dedicated full-screen screen with a clear **Open Instagram again** button.
- Reels routing uses conservative Accessibility hierarchy signals (viewer resource IDs or explicit viewer labels). If the Instagram layout does not expose a reliable Reels signal, PureGram falls back to the ordinary cover instead of forcing an exit.
- Added unit tests for Reels surface routing.
- This is not a force-stop: Android does not let an ordinary app force-stop another app without privileged access. PureGram uses the Accessibility Home action and an overlay.



PureGram is an experimental, on-device Android content-filtering prototype. Its interface is built with HTML/CSS/JavaScript in a local WebView; the Android AccessibilityService captures and samples the visible screen and a TensorFlow Lite model classifies image regions.

## Changes in 0.6

- Added a first-launch setup wizard that checks Android compatibility, the bundled image classifier, optional OCR assets, and Accessibility permission.
- Added a clear explanation before opening Android Accessibility settings. The user must enable the service manually; the app never enables sensitive access silently.
- Setup completion is stored locally. If permission is later revoked, protection cannot be enabled until it is restored.
- Core models are packaged in the APK; there is no separate heavy model download during first launch.

## Changes in 0.5

- Integrated the Apache-2.0 PaddleOCR Android SDK with ONNX Runtime and OpenCV.
- Added Persian/Arabic-script and English OCR using PP-OCRv5 mobile ONNX models.
- OCR samples approximately one captured screen frame every 4.5 seconds; image classification continues on its existing 1.5-second cadence.
- OCR output is checked locally against the existing conservative phrase list. This is text extraction plus phrase matching, not semantic understanding.

## Changes retained from 0.4

- Protection is supported in Instagram and YouTube; there is no app picker.
- Added a manual overlay demo that works without Instagram or YouTube and can be dismissed with an explicit end-demo button. The demo validates only the cover UI, not model accuracy.
- Visible accessibility text is checked against a small conservative phrase list.
- Removed the confidence slider. The prototype uses a fixed model threshold.
- Added a full-screen opaque matte cover after an image region is classified as explicit. Android system navigation remains available.
- Explicit adult and suggestive content are independent options. Suggestive is off by default.
- Other categories are visibly disabled because the bundled model has no corresponding labels.
- Settings are stored locally on the device.

Ordinary clothing, swimwear, sportswear, dancing and makeup are not explicit content by themselves.

## Important limitations

- Filtering requires Android 11 or later; the app's minimum install version is Android 8.
- The app samples only a few screen regions about every 1.5 seconds. It does not inspect every video frame; content may briefly appear or be missed.
- The model is a general NSFW image classifier, not a perfect explicit-content detector. False positives and misses are possible.
- OCR extracts text from a sampled screenshot frame using PP-OCRv5. It does not process every video frame; small, moving, low-contrast or between-sample text can be missed.
- OCR output is only checked against a small conservative phrase list. There is no advanced semantic model or website-domain detection.
- Because screenshots are used, other visible parts of Instagram or YouTube may also be processed temporarily in memory. Images are not saved or sent; the app has no INTERNET permission.
- Secure windows, Android versions, or device manufacturers may prevent or restrict screenshot capture.
- The full-screen cover is a deterrent, not a tamper-proof lock. Android system navigation remains available, and users can leave the protected app or disable the accessibility service in Android settings.
- This prototype has not been validated on a physical device.

## Build

Use JDK 17 and Gradle 8.9:

```bash
bash scripts/fetch_model.sh
bash scripts/fetch_ocr_models.sh
gradle testDebugUnitTest assembleDebug
```

See [docs/MODEL.md](docs/MODEL.md) for the image classifier model source and license. PaddleOCR SDK source is retrieved from the official PaddleOCR repository at build time under Apache License 2.0.
