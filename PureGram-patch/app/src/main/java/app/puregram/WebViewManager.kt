package app.puregram

import android.app.Activity
import android.os.Build
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONObject

/** The bridge is safe because this WebView only loads bundled local assets. */
class WebViewManager(private val activity: Activity, private val web: WebView) {
  private val prefs = FilterPreferences(activity)
  private val permissions = PermissionManager(activity)
  private val modelOk by lazy { TfliteClassifier.load(activity)?.also { it.close() } != null }

  fun start() {
    web.settings.apply {
      javaScriptEnabled = true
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
    .put("blocked", prefs.blocked)
    .put("access", permissions.accessibilityOn())
    .put("supported", Build.VERSION.SDK_INT >= 30)
    .put("model", modelOk)
    .put("demoAvailable", permissions.accessibilityOn())
    .toString()

  @JavascriptInterface
  fun setEnabled(on: Boolean) {
    prefs.enabled = on && modelOk && Build.VERSION.SDK_INT >= 30 && permissions.accessibilityOn()
  }

  @JavascriptInterface
  fun setCategory(name: String, on: Boolean) {
    when (name) {
      "adult" -> prefs.blockAdult = on
      "suggestive" -> prefs.blockSuggestive = on
    }
  }

  @JavascriptInterface
  fun showDemo(): Boolean = permissions.accessibilityOn() && FilterAccessibilityService.showDemoOverlay()

  @JavascriptInterface
  fun grant() {
    activity.runOnUiThread { permissions.askAccessibility(activity) }
  }
}
