package app.puregram

import android.app.Activity
import android.os.Build
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicBoolean

/** The bridge is safe because this WebView only loads bundled local assets. */
class WebViewManager(private val activity: Activity, private val web: WebView) {
  private val prefs = FilterPreferences(activity)
  private val permissions = PermissionManager(activity)
  private val downloadRequested = AtomicBoolean(false)
  private val modelOk: Boolean get() = ModelDownloadManager.available(activity)
  private val ocrModelsOk: Boolean get() =
    ModelDownloadManager.ocrAvailable(activity) &&
    runCatching { activity.assets.open("models/rec/inference.yml").use { true } }.getOrDefault(false)

  fun start() {
    web.settings.apply {
      javaScriptEnabled = true
      domStorageEnabled = true
      allowFileAccess = false
      allowContentAccess = false
      blockNetworkLoads = true
    }
    web.webViewClient = object : WebViewClient() {
      override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = true
    }
    web.addJavascriptInterface(this, "Native")
    web.loadUrl("file:///android_asset/web/index.html")
  }

  @JavascriptInterface
  fun state(): String = JSONObject()
    .put("enabled", prefs.enabled)
    .put("blockAdult", prefs.blockAdult)
    .put("blockSuggestive", prefs.blockSuggestive)
    .put("blockViolence", prefs.blockViolence)
    .put("blockGraphic", prefs.blockGraphic)
    .put("blockDrugs", prefs.blockDrugs)
    .put("blockAlcohol", prefs.blockAlcohol)
    .put("blockGambling", prefs.blockGambling)
    .put("blocked", prefs.blocked)
    .put("access", permissions.accessibilityOn())
    .put("supported", Build.VERSION.SDK_INT >= 30)
    .put("androidVersion", Build.VERSION.RELEASE)
    .put("model", modelOk)
    .put("ocrModels", ocrModelsOk)
    .put("modelDownloading", ModelDownloadManager.isDownloading || downloadRequested.get())
    .put("modelProgress", ModelDownloadManager.progress)
    .put("modelError", ModelDownloadManager.lastError)
    .put("setupComplete", prefs.setupComplete)
    .put("demoAvailable", permissions.accessibilityOn())
    .toString()

  @JavascriptInterface
  fun downloadModels() {
    if (!downloadRequested.compareAndSet(false, true)) return
    Thread {
      try {
        ModelDownloadManager.ensureModels(activity.applicationContext)
      } finally {
        downloadRequested.set(false)
        activity.runOnUiThread { web.evaluateJavascript("render()", null) }
      }
    }.start()
  }

  @JavascriptInterface
  fun completeSetup(): Boolean {
    val ready = Build.VERSION.SDK_INT >= 30 && permissions.accessibilityOn() && modelOk
    if (ready) prefs.setupComplete = true
    return ready
  }

  @JavascriptInterface
  fun setEnabled(on: Boolean) {
    prefs.enabled = on && modelOk && Build.VERSION.SDK_INT >= 30 && permissions.accessibilityOn() && prefs.setupComplete
  }

  @JavascriptInterface
  fun setCategory(name: String, on: Boolean) {
    when (name) {
      "adult" -> prefs.blockAdult = on
      "suggestive" -> prefs.blockSuggestive = on
      "violence" -> prefs.blockViolence = on
      "graphic" -> prefs.blockGraphic = on
      "drugs" -> prefs.blockDrugs = on
      "alcohol" -> prefs.blockAlcohol = on
      "gambling" -> prefs.blockGambling = on
    }
  }

  @JavascriptInterface
  fun showDemo(): Boolean = permissions.accessibilityOn() && FilterAccessibilityService.showDemoOverlay()

  @JavascriptInterface
  fun grant() {
    activity.runOnUiThread { permissions.askAccessibility(activity) }
  }
}
