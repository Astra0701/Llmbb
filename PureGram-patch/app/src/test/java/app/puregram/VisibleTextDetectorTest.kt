package app.puregram

import org.junit.Assert.*
import org.junit.Test

class VisibleTextDetectorTest {
  private val all = setOf("adult", "suggestive", "violence", "graphic", "drugs", "alcohol", "gambling")

  @Test fun recognizesPersianAdultPhrase() {
    assertEquals("adult", VisibleTextDetector.matchedCategory("این صفحه پورن دارد", all))
  }

  @Test fun recognizesEnglishAdultPhrase() {
    assertEquals("adult", VisibleTextDetector.matchedCategory("Watch adult videos", all))
  }

  @Test fun recognizesAllSevenCategoriesInPersianAndEnglish() {
    val samples = listOf(
      "محتوای جنسی" to "suggestive",
      "violent attack" to "violence",
      "تصاویر دلخراش" to "graphic",
      "مواد مخدر" to "drugs",
      "مصرف الکل" to "alcohol",
      "سایت شرط بندی" to "gambling"
    )
    samples.forEach { (text, expected) ->
      assertEquals("Failed for: $text", expected, VisibleTextDetector.matchedCategory(text, all))
    }
  }

  @Test fun respectsDisabledCategories() {
    assertFalse(VisibleTextDetector.shouldBlockText("casino betting site", setOf("adult", "violence")))
    assertTrue(VisibleTextDetector.shouldBlockText("casino betting site", setOf("gambling")))
  }

  @Test fun normalizesPersianCharactersAndSeparators() {
    assertTrue(VisibleTextDetector.shouldBlockText("شرط‌بندی آنلاین", setOf("gambling")))
    assertTrue(VisibleTextDetector.shouldBlockText("مُحْتَوای پورن", setOf("adult")))
  }

  @Test fun ignoresOrdinaryContent() {
    assertFalse(VisibleTextDetector.shouldBlockText("آموزش ورزش و موسیقی", all))
    assertFalse(VisibleTextDetector.shouldBlockText("Fashion and makeup tips", all))
    assertFalse(VisibleTextDetector.shouldBlockText("Swimming and sportswear collection", all))
  }
}
