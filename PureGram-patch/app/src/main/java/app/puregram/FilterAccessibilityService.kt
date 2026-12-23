package app.puregram

import android.accessibilityservice.AccessibilityService
import android.graphics.Bitmap
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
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
    worker.execute { model = TfliteClassifier.load(this) }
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
    worker.execute { model?.close(); model = null }
    worker.shutdown()
    super.onDestroy()
  }
}
