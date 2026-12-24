package app.puregram

import android.accessibilityservice.AccessibilityService
import android.graphics.Bitmap
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.paddle.ocr.EngineConfig
import com.paddle.ocr.PaddleOCR
import com.paddle.ocr.PaddleOCRConfig
import com.paddle.ocr.util.OpenCVUtils
import kotlinx.coroutines.runBlocking
import java.util.ArrayDeque
import java.util.concurrent.Executors

class FilterAccessibilityService : AccessibilityService() {
  companion object {
    @Volatile private var activeService: FilterAccessibilityService? = null
    fun showDemoOverlay(): Boolean {
      val service = activeService ?: return false
      service.main.post { service.overlay.showDemo() }
      return true
    }
  }

  private val main = Handler(Looper.getMainLooper())
  private val worker = Executors.newSingleThreadExecutor()
  private lateinit var prefs: FilterPreferences
  private lateinit var overlay: OverlayManager
  private var model: Classifier? = null
  @Volatile private var ocrEngine: PaddleOCR? = null
  private var ocrFrameCounter = 0
  private var busy = false
  private var exitPending = false
  @Volatile private var lastFrame = 0

  private val tick = object : Runnable {
    override fun run() {
      scan()
      main.postDelayed(this, 1500)
    }
  }

  override fun onServiceConnected() {
    prefs = FilterPreferences(this)
    overlay = OverlayManager(this)
    activeService = this
    worker.execute {
      WordBankManager.load(this)
      runCatching { ModelDownloadManager.ensureModels(this) }
      val classifierReady = ModelDownloadManager.classifierReady(this)
      if (classifierReady) {
        try { model = TfliteClassifier.load(this) } catch (_: Exception) { model = null }
      } else {
        model = null
      }
      try {
        if (ModelDownloadManager.ocrReady(this) && OpenCVUtils.init(this)) {
          ocrEngine = runBlocking {
            PaddleOCR.create(
              context = this@FilterAccessibilityService,
              config = PaddleOCRConfig(
                detLimitSideLen = 960, detLimitType = "max", detMaxSideLimit = 1280,
                detThresh = 0.30f, detBoxThresh = 0.60f, recScoreThresh = 0.58f, recBatchSize = 1
              ),
              engineConfig = EngineConfig(numThreads = 2),
              detModelAssetPath = java.io.File(filesDir, "models/det/inference.onnx").absolutePath,
              recModelAssetPath = java.io.File(filesDir, "models/rec/inference.onnx").absolutePath,
              recConfigAssetPath = "models/rec/inference.yml"
            )
          }
        }
      } catch (_: Exception) {
        // OCR is optional; image classification remains available.
      }
    }
    worker.execute { runCatching { WordBankManager.update(applicationContext) } }
    main.post(tick)
  }

  private fun activeRoot(): AccessibilityNodeInfo? {
    val root = rootInActiveWindow ?: return null
    if (root.packageName?.toString().orEmpty() !in FilterPreferences.PROTECTED_PACKAGES) return null
    return root
  }

  private fun isInstagramReels(root: AccessibilityNodeInfo): Boolean =
    ScreenSurfaceDetector.detect(root) == ScreenSurface.INSTAGRAM_REELS

  private fun blockCurrentContent(root: AccessibilityNodeInfo) {
    val packageName = root.packageName?.toString().orEmpty()
    val reels = isInstagramReels(root)
    if (packageName == FilterPreferences.INSTAGRAM_PACKAGE && reels) {
      if (exitPending || overlay.showing) return
      exitPending = true
      prefs.blocked = prefs.blocked + 1
      performGlobalAction(GLOBAL_ACTION_HOME)
      main.postDelayed({
        if (::overlay.isInitialized) overlay.showExitBlock {
          exitPending = false
          val launch = packageManager.getLaunchIntentForPackage(FilterPreferences.INSTAGRAM_PACKAGE)
          if (launch != null) {
            launch.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(launch)
          }
        }
      }, 350)
    } else {
      prefs.blocked = prefs.blocked + 1
      overlay.show()
    }
  }

  private fun scan() {
    if (Build.VERSION.SDK_INT < 30 || busy || exitPending || !prefs.enabled) return
    if (overlay.showing) return
    val root = activeRoot() ?: run { lastFrame = 0; return }
    if (root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)?.isEditable == true) return
    if (VisibleTextDetector.shouldBlock(root, prefs.enabledTextCategories)) {
      blockCurrentContent(root)
      return
    }
    val surface = ScreenSurfaceDetector.detect(root)
    if (surface == ScreenSurface.NON_CONTENT) return
    busy = true
    takeScreenshot(Display.DEFAULT_DISPLAY, worker, object : TakeScreenshotCallback {
      override fun onSuccess(shot: ScreenshotResult) {
        var flagged = false
        try {
          val hardware = shot.hardwareBuffer
          val bitmap = Bitmap.wrapHardwareBuffer(hardware, shot.colorSpace)?.copy(Bitmap.Config.ARGB_8888, false)
          hardware.close()
          if (bitmap != null) {
            try { flagged = inspect(bitmap, surface) } finally { bitmap.recycle() }
          }
        } catch (_: Exception) {
          // Screen content is never logged.
        } finally {
          main.post {
            busy = false
            if (flagged && prefs.enabled) activeRoot()?.let(::blockCurrentContent)
          }
        }
      }
      override fun onFailure(errorCode: Int) { main.post { busy = false } }
    })
  }

  private fun inspect(screen: Bitmap, surface: ScreenSurface): Boolean {
    if (prefs.enabledTextCategories.isNotEmpty() && inspectVisibleImageText(screen)) return true
    val classifier = model ?: return false
    val thumb = Bitmap.createScaledBitmap(screen, 32, 64, true)
    val pixels = IntArray(32 * 64)
    thumb.getPixels(pixels, 0, 32, 0, 0, 32, 64)
    if (thumb !== screen) thumb.recycle()
    val hash = 31 * pixels.contentHashCode() + 31 * prefs.enabledTextCategories.hashCode() + surface.ordinal
    if (hash == lastFrame) return false
    lastFrame = hash

    // Sample overlapping media regions to improve coverage of portrait and landscape video screens.
    val topInset = (screen.height * 0.07f).toInt()
    val bottomInset = (screen.height * 0.13f).toInt()
    val contentTop = topInset.coerceAtMost(screen.height - 1)
    val contentBottom = (screen.height - bottomInset).coerceAtLeast(contentTop + 1)
    val contentHeight = contentBottom - contentTop
    val cropWidth = screen.width
    val cropHeight = minOf(contentHeight, (cropWidth * 1.35f).toInt()).coerceAtLeast(1)
    val maxY = (contentBottom - cropHeight).coerceAtLeast(contentTop)
    val fractions = when (surface) {
      ScreenSurface.INSTAGRAM_REELS, ScreenSurface.YOUTUBE_SHORTS, ScreenSurface.INSTAGRAM_STORY -> listOf(0.08f, 0.30f, 0.52f, 0.70f)
      ScreenSurface.YOUTUBE_WATCH -> listOf(0.12f, 0.42f, 0.70f)
      else -> listOf(0.10f, 0.34f, 0.58f, 0.76f)
    }
    return fractions.any { fraction ->
      val y = (contentTop + (maxY - contentTop) * fraction).toInt().coerceIn(contentTop, maxY)
      val tile = Bitmap.createBitmap(screen, 0, y, cropWidth, cropHeight)
      try {
        FilterPolicy.shouldBlock(classifier.classify(tile), FilterPreferences.MODEL_THRESHOLD, prefs.blockAdult, prefs.blockSuggestive)
      } finally { tile.recycle() }
    }
  }

  private fun inspectVisibleImageText(screen: Bitmap): Boolean {
    val engine = ocrEngine ?: return false
    ocrFrameCounter++
    if (ocrFrameCounter % 3 != 0) return false
    var input = screen
    var scaled: Bitmap? = null
    val maxSide = maxOf(screen.width, screen.height)
    if (maxSide > 1280) {
      val ratio = 1280f / maxSide
      scaled = Bitmap.createScaledBitmap(screen, (screen.width * ratio).toInt().coerceAtLeast(1), (screen.height * ratio).toInt().coerceAtLeast(1), true)
      input = scaled
    }
    return try {
      val extracted = runBlocking {
        engine.recognize(input).results.filter { it.confidence >= 0.58f }.joinToString(" ") { it.text }
      }
      VisibleTextDetector.shouldBlockText(extracted, prefs.enabledTextCategories)
    } catch (_: Exception) { false }
    finally { if (scaled != null && scaled !== screen) scaled.recycle() }
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    if (event == null || !::overlay.isInitialized) return
    val eventPackage = event.packageName?.toString()
    if (overlay.showing) {
      if (overlay.exitMode) return
      if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
        eventPackage.orEmpty() !in FilterPreferences.PROTECTED_PACKAGES && eventPackage != packageName) {
        overlay.hide()
        lastFrame = 0
      }
      return
    }
    if (eventPackage.orEmpty() in FilterPreferences.PROTECTED_PACKAGES) lastFrame = 0
  }

  override fun onInterrupt() {}

  override fun onDestroy() {
    if (activeService === this) activeService = null
    main.removeCallbacks(tick)
    if (::overlay.isInitialized) overlay.hide()
    worker.execute {
      model?.close()
      model = null
      runCatching { runBlocking { ocrEngine?.release() } }
      ocrEngine = null
    }
    worker.shutdown()
    super.onDestroy()
  }
}
