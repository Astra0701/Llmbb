package app.puregram

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class OverlayManager(private val service: AccessibilityService) {
  private val wm = service.getSystemService(WindowManager::class.java)
  private var view: LinearLayout? = null
  var exitMode: Boolean = false
    private set
  val showing get() = view != null

  fun show() = showCover(false)
  fun showDemo() = showCover(true)

  fun showExitBlock(onReopen: () -> Unit) {
    if (showing) return
    exitMode = true
    val box = LinearLayout(service).apply {
      orientation = LinearLayout.VERTICAL
      gravity = Gravity.CENTER
      setPadding(36, 36, 36, 36)
      setBackgroundColor(Color.rgb(8, 10, 9))
      addView(TextView(service).apply {
        text = "PureGram\n\nاین بخش به‌دلیل تشخیص محتوای نامناسب بسته شد."
        textSize = 21f
        gravity = Gravity.CENTER
        setTextColor(Color.WHITE)
      }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 28 })
      addView(Button(service).apply {
        text = "بازکردن دوباره اینستاگرام"
        isAllCaps = false
        setOnClickListener { hide(); onReopen() }
      }, LinearLayout.LayoutParams(-1, -2))
    }
    addView(box)
  }

  private fun showCover(demo: Boolean) {
    if (showing) return
    exitMode = false
    val box = LinearLayout(service).apply {
      orientation = LinearLayout.VERTICAL
      gravity = Gravity.CENTER
      setPadding(32, 32, 32, 32)
      setBackgroundColor(Color.rgb(8, 10, 9))
      addView(TextView(service).apply {
        text = if (demo) "پیش‌نمایش پوشش PureGram\nاین فقط یک آزمایش نمایشی است"
          else "این محتوا پنهان شد\nمحتوای نامناسب تشخیص داده شد"
        textSize = 21f
        gravity = Gravity.CENTER
        setTextColor(Color.WHITE)
      }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 24 })
      if (demo) {
        addView(Button(service).apply {
          text = "پایان آزمایش"
          isAllCaps = false
          setOnClickListener { hide() }
        }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 10 })
      }
      addView(Button(service).apply {
        text = "بازگشت به صفحه اصلی"
        isAllCaps = false
        setOnClickListener {
          val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          service.startActivity(home)
        }
      }, LinearLayout.LayoutParams(-1, -2))
    }
    addView(box)
  }

  private fun addView(box: LinearLayout) {
    val params = WindowManager.LayoutParams(
      -1, -1, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
      WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
      PixelFormat.OPAQUE
    ).apply { gravity = Gravity.TOP or Gravity.START }
    wm.addView(box, params)
    view = box
  }

  fun hide() {
    view?.let { runCatching { wm.removeView(it) } }
    view = null
    exitMode = false
  }
}
