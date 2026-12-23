package app.puregram

import android.view.accessibility.AccessibilityNodeInfo
import java.util.Locale

/** Conservative phrase matching over text exposed by the active app's accessibility tree. */
object VisibleTextDetector {
  private val highConfidencePhrases = listOf(
    "پورن", "محتوای پورن", "فیلم پورن", "سایت پورن", "ویدئوی پورن", "ویدیو پورن",
    "محتوای بزرگسال", "فیلم بزرگسال", "ویدئوی بزرگسال", "ویدیو بزرگسال",
    "porn", "porn video", "porn videos", "pornographic content", "adult video", "adult videos",
    "explicit sexual content", "xxx video", "nsfw video"
  )

  fun shouldBlockText(raw: String): Boolean {
    val normalized = raw.lowercase(Locale.ROOT)
      .replace('ي', 'ی').replace('ك', 'ک')
      .replace('\u200c', ' ').replace('\u200f', ' ')
      .replace(Regex("\\s+"), " ")
    return highConfidencePhrases.any { normalized.contains(it) }
  }

  fun shouldBlock(root: AccessibilityNodeInfo): Boolean {
    val text = StringBuilder()
    var visited = 0
    fun walk(node: AccessibilityNodeInfo?) {
      if (node == null || visited >= 120 || text.length >= 6000) return
      visited++
      if (!node.isEditable) {
        node.text?.let { text.append(' ').append(it) }
        node.contentDescription?.let { text.append(' ').append(it) }
      }
      for (i in 0 until node.childCount) walk(node.getChild(i))
    }
    walk(root)
    return shouldBlockText(text.toString())
  }
}
