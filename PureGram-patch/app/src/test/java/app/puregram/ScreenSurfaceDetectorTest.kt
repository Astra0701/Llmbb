package app.puregram

import org.junit.Assert.assertEquals
import org.junit.Test

class ScreenSurfaceDetectorTest {
  @Test fun instagramReelsDetectedFromViewerId() {
    assertEquals(ScreenSurface.INSTAGRAM_REELS, ScreenSurfaceDetector.detect(
      FilterPreferences.INSTAGRAM_PACKAGE, listOf("com.instagram.android:id/clips_viewer_container"), emptyList(), emptyList()))
  }
  @Test fun reelsTabAloneDoesNotCountAsViewer() {
    assertEquals(ScreenSurface.UNKNOWN, ScreenSurfaceDetector.detect(
      FilterPreferences.INSTAGRAM_PACKAGE, emptyList(), listOf("Reels"), listOf("Reels")))
  }
  @Test fun instagramExploreGridIsRecognized() {
    assertEquals(ScreenSurface.INSTAGRAM_EXPLORE, ScreenSurfaceDetector.detect(
      FilterPreferences.INSTAGRAM_PACKAGE, listOf("explore_grid"), emptyList(), emptyList()))
  }
  @Test fun youtubeShortsPlayerIsRecognized() {
    assertEquals(ScreenSurface.YOUTUBE_SHORTS, ScreenSurfaceDetector.detect(
      FilterPreferences.YOUTUBE_PACKAGE, listOf("shorts_player"), emptyList(), emptyList()))
  }
  @Test fun ordinaryLoginScreenIsExcluded() {
    assertEquals(ScreenSurface.NON_CONTENT, ScreenSurfaceDetector.detect(
      FilterPreferences.INSTAGRAM_PACKAGE, listOf("login_form"), emptyList(), emptyList()))
  }
}
