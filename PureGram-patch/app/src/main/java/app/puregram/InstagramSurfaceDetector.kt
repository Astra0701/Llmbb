package app.puregram

/** Conservative Reels surface detection; unknown layouts fall back to the normal cover. */
object InstagramSurfaceDetector {
  fun isReels(resourceIds: Collection<String>, descriptions: Collection<String>, texts: Collection<String>): Boolean {
    val strongIds = listOf("clips_viewer", "reels_viewer", "reel_viewer", "clips_view_pager")
    if (resourceIds.any { id -> strongIds.any { token -> id.lowercase().contains(token) } }) return true
    val labels = setOf("reels viewer", "reel viewer", "مشاهده ریلز", "نمایش ریلز")
    if (descriptions.any { it.trim().lowercase() in labels }) return true
    return texts.any { it.trim().lowercase() in labels }
  }
}
