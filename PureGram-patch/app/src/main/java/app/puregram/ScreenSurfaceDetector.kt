package app.puregram

import android.view.accessibility.AccessibilityNodeInfo
import java.util.ArrayDeque
import java.util.Locale

enum class ScreenSurface {
  INSTAGRAM_REELS, INSTAGRAM_STORY, INSTAGRAM_FEED, INSTAGRAM_EXPLORE,
  YOUTUBE_SHORTS, YOUTUBE_WATCH, YOUTUBE_FEED, NON_CONTENT, UNKNOWN
}

object ScreenSurfaceDetector {
  fun detect(root: AccessibilityNodeInfo): ScreenSurface {
    val pkg = root.packageName?.toString().orEmpty()
    val ids = ArrayList<String>()
    val descriptions = ArrayList<String>()
    val texts = ArrayList<String>()
    val queue = ArrayDeque<AccessibilityNodeInfo>()
    queue.add(root)
    var visited = 0
    while (queue.isNotEmpty() && visited < 500) {
      val node = queue.removeFirst()
      visited++
      node.viewIdResourceName?.let { ids.add(norm(it)) }
      node.contentDescription?.toString()?.let { descriptions.add(norm(it)) }
      node.text?.toString()?.let { texts.add(norm(it)) }
      for (i in 0 until node.childCount) node.getChild(i)?.let(queue::addLast)
    }
    return detect(pkg, ids, descriptions, texts)
  }

  internal fun detect(pkg: String, ids: Collection<String>, descriptions: Collection<String>, texts: Collection<String>): ScreenSurface {
    val labels = ids + descriptions
    fun hasId(vararg tokens: String) = ids.any { id -> tokens.any { token -> id.contains(token) } }
    fun hasLabel(vararg tokens: String) = labels.any { value -> tokens.any { value == it || value.contains(it) } }
    val words = texts.toSet() + descriptions.toSet()

    if (pkg == FilterPreferences.INSTAGRAM_PACKAGE) {
      if (hasId("clips_viewer", "reels_viewer", "reel_viewer", "clips_view_pager") ||
        hasLabel("reels viewer", "reel viewer", "مشاهده ریلز", "نمایش ریلز")) return ScreenSurface.INSTAGRAM_REELS
      if (hasId("story_viewer", "stories_viewer", "story_container", "story_tray") ||
        hasLabel("story viewer", "stories viewer", "مشاهده استوری")) return ScreenSurface.INSTAGRAM_STORY
      if (hasId("explore_grid", "search_grid", "explore_container")) return ScreenSurface.INSTAGRAM_EXPLORE
      if (hasId("feed_timeline", "feed_container", "row_feed_photo", "media_set") ||
        words.any { it == "home feed" || it == "صفحه اصلی" }) return ScreenSurface.INSTAGRAM_FEED
      if (hasId("login", "reg_container", "direct_inbox", "comment_thread", "settings")) return ScreenSurface.NON_CONTENT
    }
    if (pkg == FilterPreferences.YOUTUBE_PACKAGE) {
      if (hasId("shorts_player", "reel_player_page", "shorts_video", "shorts_container") ||
        (words.contains("shorts") && (words.contains("like") || words.contains("comments") || words.contains("اشتراک‌گذاری")))) return ScreenSurface.YOUTUBE_SHORTS
      if (hasId("watch_player", "player_view", "watch_while", "video_player")) return ScreenSurface.YOUTUBE_WATCH
      if (hasId("feed_fragment", "browse_fragment", "home_feed", "recycler_view")) return ScreenSurface.YOUTUBE_FEED
      if (hasId("account", "settings", "sign_in", "login", "comments")) return ScreenSurface.NON_CONTENT
    }
    return ScreenSurface.UNKNOWN
  }

  private fun norm(value: String): String = value.lowercase(Locale.ROOT)
    .replace('ي', 'ی').replace('ك', 'ک').replace('\u200c', ' ')
    .replace(Regex("\\s+"), " ").trim()
}
