package app.puregram

import org.junit.Assert.*
import org.junit.Test

class VisibleTextDetectorTest {
  @Test fun recognizesPersianAdultPhrase() {
    assertTrue(VisibleTextDetector.shouldBlockText("این صفحه پورن دارد"))
  }

  @Test fun recognizesEnglishAdultPhrase() {
    assertTrue(VisibleTextDetector.shouldBlockText("Watch adult videos"))
  }

  @Test fun ignoresOrdinaryContent() {
    assertFalse(VisibleTextDetector.shouldBlockText("آموزش ورزش و موسیقی"))
    assertFalse(VisibleTextDetector.shouldBlockText("Fashion and makeup tips"))
  }
}
