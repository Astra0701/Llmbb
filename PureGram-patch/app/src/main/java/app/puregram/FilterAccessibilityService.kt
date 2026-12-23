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
      model = TfliteClassifier.load(this)
      try {
        if (OpenCVUtils.init(this)) {
          ocrEngine = runBlocking {
            PaddleOCR.create(
              context = this@FilterAccessibilityService,
              config = PaddleOCRConfig(
                detLimitSideLen = 960,
                detLimitType = "max",
                detMaxSideLimit = 1280,
                detThresh = 0.30f,
                detBoxThresh = 0.60f,
                recScoreThresh = 0.58f,
                recBatchSize = 1
              ),
              engineConfig = EngineConfig(numThreads = 2),
              detModelAssetPath = "models/det/inference.onnx",
              recModelAssetPath = "models/rec/inference.onnx",
              recConfigAssetPath = "models/rec/inference.yml"
            )
          }
        }
      } catch (_: Exception) {
        // OCR stays unavailable if its local models fail to load.
      }
    }
    main.post(tick)
  }

  private fun protectedAppIsActive(): Boolean {
    val root = rootInActiveWindow ?: return false
    return root.packageName?.toString().orEmpty() in FilterPreferences.PROTECTED_PACKAGES
  }

  private fun scan() {
    if (Build.VERSION.SDK_INT < 30 || busy || !prefs.enabled) return
    if (overlay.showing) return
    if (!protectedAppIsActive()) {
      lastFrame = 0
      return
    }
    val root = rootInActiveWindow ?: return
    if (root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)?.isEditable == true) return
    if (prefs.blockAdult && VisibleTextDetector.shouldBlock(root)) {
      overlay.show()
      prefs.blocked = prefs.blocked + 1
      return
    }

    busy = true
    takeScreenshot(Display.DEFAULT_DISPLAY, worker, object : TakeScreenshotCallback {
      override fun onSuccess(shot: ScreenshotResult) {
        var flagged = false
        try {
          val hardware = shot.hardwareBuffer
          val bitmap = Bitmap.wrapHardwareBuffer(hardware, shot.colorSpace)?.copy(Bitmap.Config.ARGB_8888, false)
          hardware.close()
          if (bitmap != null) {
            try { flagged = inspect(bitmap) }
            finally { bitmap.recycle() }
          }
        } catch (_: Exception) {
          // Screen content is never logged.
        } finally {
          main.post {
            busy = false
            if (flagged && prefs.enabled && protectedAppIsActive()) {
              overlay.show()
              prefs.blocked = prefs.blocked + 1
            }
          }
        }
      }

      override fun onFailure(errorCode: Int) {
        main.post { busy = false }
      }
    })
  }

  private fun inspect(screen: Bitmap): Boolean {
    if (prefs.blockAdult && inspectVisibleImageText(screen)) return true
    val classifier = model ?: return false
    val thumb = Bitmap.createScaledBitmap(screen, 32, 64, true)
    val pixels = IntArray(32 * 64)
    thumb.getPixels(pixels, 0, 32, 0, 0, 32, 64)
    if (thumb !== screen) thumb.recycle()
    val hash = 31 * pixels.contentHashCode() +
      (if (prefs.blockAdult) 1 else 0) + (if (prefs.blockSuggestive) 2 else 0)
    if (hash == lastFrame) return false
    lastFrame = hash

    val top = screen.height / 12
    val regionHeight = screen.height - 2 * top
    val side = minOf(screen.width, regionHeight)
    return (0..2).any { index ->
      val y = top + index * (regionHeight - side) / 2
      val tile = Bitmap.createBitmap(screen, (screen.width - side) / 2, y, side, side)
      try {
        FilterPolicy.shouldBlock(
          classifier.classify(tile),
          FilterPreferences.MODEL_THRESHOLD,
          prefs.blockAdult,
          prefs.blockSuggestive
        )
      } finally {
        tile.recycle()
      }
    }
  }

  /**
   * OCR runs on one out of every three captured frames to limit CPU and battery use.
   * The captured frame is processed locally and is never persisted or uploaded.
   */
  private fun inspectVisibleImageText(screen: Bitmap): Boolean {
    val engine = ocrEngine ?: return false
    ocrFrameCounter++
    if (ocrFrameCounter % 3 != 0) return false
    var input = screen
    var scaled: Bitmap? = null
    val maxSide = maxOf(screen.width, screen.height)
    if (maxSide > 1280) {
      val ratio = 1280f / maxSide
      scaled = Bitmap.createScaledBitmap(
        screen,
        (screen.width * ratio).toInt().coerceAtLeast(1),
        (screen.height * ratio).toInt().coerceAtLeast(1),
        true
      )
      input = scaled
    }
    return try {
      val extracted = runBlocking {
        engine.recognize(input).results
          .filter { it.confidence >= 0.58f }
          .joinToString(" ") { it.text }
      }
      VisibleTextDetector.shouldBlockText(extracted)
    } catch (_: Exception) {
      false
    } finally {
      if (scaled != null && scaled !== screen) scaled.recycle()
    }
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    if (event == null || !::overlay.isInitialized) return
    val eventPackage = event.packageName?.toString()
    if (overlay.showing) {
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
