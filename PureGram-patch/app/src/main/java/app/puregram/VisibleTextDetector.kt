package app.puregram

import android.view.accessibility.AccessibilityNodeInfo
import java.util.Locale

/** Conservative OCR/accessibility text matching. This does not classify image pixels. */
object VisibleTextDetector {
  private val phrases = mapOf(
    "adult" to listOf(
      "پورن", "محتوای پورن", "فیلم پورن", "سایت پورن", "ویدئوی پورن", "ویدیو پورن",
      "محتوای بزرگسال", "فیلم بزرگسال", "ویدئوی بزرگسال", "ویدیو بزرگسال",
      "porn", "porn video", "porn videos", "pornographic content", "adult video", "adult videos",
      "explicit sexual content", "xxx video", "nsfw video"
    ),
    "suggestive" to listOf(
      "محتوای جنسی", "صحنه جنسی", "رقص اروتیک", "رقص سکسی",
      "sexual content", "sexualized content", "erotic content", "sensual content"
    ),
    "violence" to listOf(
      "صحنه خشونت", "خشونت شدید", "درگیری مسلحانه", "حمله مسلحانه", "ضرب و شتم",
      "violent attack", "graphic violence", "shooting scene", "violent fight", "war footage"
    ),
    "graphic" to listOf(
      "تصاویر دلخراش", "صحنه دلخراش", "محتوای گرافیکی", "صحنه خونین", "تصاویر خشن",
      "graphic content", "graphic imagery", "gore", "bloody scene", "disturbing footage"
    ),
    "drugs" to listOf(
      "مواد مخدر", "مصرف مواد", "قاچاق مواد", "فروش مواد", "مواد روانگردان",
      "drug use", "illegal drugs", "drug dealing", "narcotics", "cocaine", "heroin", "methamphetamine",
      "سیگار کشیدن", "دخانیات", "تنباکو", "smoking", "tobacco", "vaping", "cigarette"
    ),
    "alcohol" to listOf(
      "نوشیدنی الکلی", "مصرف الکل", "مشروبات الکلی", "فروش مشروبات", "شراب خواری",
      "alcohol consumption", "alcoholic drinks", "drinking alcohol", "beer", "wine", "liquor"
    ),
    "gambling" to listOf(
      "قمار", "شرط بندی", "شرط‌بندی", "سایت شرط بندی", "کازینو", "بازی کازینویی",
      "online gambling", "sports betting", "betting site", "casino", "slot machine", "poker for money"
    )
  )

  private fun normalize(raw: String): String =
    raw.lowercase(Locale.ROOT)
      .replace('ي', 'ی').replace('ك', 'ک')
      .replace('ۀ', 'ه').replace('ة', 'ه')
      .replace(Regex("[\u064B-\u065F\u0670]"), "")
      .replace('\u200c', ' ').replace('\u200f', ' ')
      .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
      .replace(Regex("\\s+"), " ")
      .trim()

  fun matchedCategory(raw: String, enabled: Set<String>): String? {
    if (enabled.isEmpty() || raw.isBlank()) return null
    val normalized = normalize(raw)
    return enabled.firstOrNull { category ->
      phrases[category].orEmpty().any { phrase ->
        val term = normalize(phrase)
        term.isNotEmpty() && (" $normalized ").contains(" $term ")
      }
    }
  }

  fun shouldBlockText(raw: String, enabled: Set<String>): Boolean =
    matchedCategory(raw, enabled) != null

  fun shouldBlock(root: AccessibilityNodeInfo, enabled: Set<String>): Boolean {
    val text = StringBuilder()
    var visited = 0
    fun walk(node: AccessibilityNodeInfo?) {
      if (node == null || visited >= 160 || text.length >= 8000) return
      visited++
      if (!node.isEditable) {
        node.text?.let { text.append(' ').append(it) }
        node.contentDescription?.let { text.append(' ').append(it) }
      }
      for (i in 0 until node.childCount) walk(node.getChild(i))
    }
    walk(root)
    return shouldBlockText(text.toString(), enabled)
  }
}
