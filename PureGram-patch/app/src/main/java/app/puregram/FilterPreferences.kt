package app.puregram

import android.content.Context

class FilterPreferences(context: Context) {
  private val p = context.getSharedPreferences("filter", Context.MODE_PRIVATE)

  var enabled: Boolean
    get() = p.getBoolean("enabled", false)
    set(v) { p.edit().putBoolean("enabled", v).apply() }

  var blockAdult: Boolean
    get() = p.getBoolean("block_adult", true)
    set(v) { p.edit().putBoolean("block_adult", v).apply() }

  var blockSuggestive: Boolean
    get() = p.getBoolean("block_suggestive", false)
    set(v) { p.edit().putBoolean("block_suggestive", v).apply() }

  var blocked: Int
    get() = p.getInt("blocked", 0)
    set(v) { p.edit().putInt("blocked", v).apply() }

  var setupComplete: Boolean
    get() = p.getBoolean("setup_complete", false)
    set(v) { p.edit().putBoolean("setup_complete", v).apply() }

  companion object {
    const val INSTAGRAM_PACKAGE = "com.instagram.android"
    const val YOUTUBE_PACKAGE = "com.google.android.youtube"
    val PROTECTED_PACKAGES = setOf(INSTAGRAM_PACKAGE, YOUTUBE_PACKAGE)
    const val MODEL_THRESHOLD = 0.82f
  }
}
