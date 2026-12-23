package app.puregram

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InstagramSurfaceDetectorTest {
  @Test fun reelsViewerResourceIdIsRecognized() {
    assertTrue(InstagramSurfaceDetector.isReels(listOf("com.instagram.android:id/clips_viewer_container"), emptyList(), emptyList()))
  }
  @Test fun reelsViewerAccessibilityLabelIsRecognized() {
    assertTrue(InstagramSurfaceDetector.isReels(emptyList(), listOf("Reels viewer"), emptyList()))
  }
  @Test fun ordinaryExploreDoesNotTriggerExitMode() {
    assertFalse(InstagramSurfaceDetector.isReels(listOf("com.instagram.android:id/explore_grid"), listOf("Explore"), emptyList()))
  }
  @Test fun genericReelsTabLabelIsNotEnoughToTriggerExitMode() {
    assertFalse(InstagramSurfaceDetector.isReels(emptyList(), listOf("Reels"), listOf("Reels")))
  }
}
