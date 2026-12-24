package app.puregram

import android.content.Context
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.zip.ZipInputStream

/**
 * Downloads the official GantMan archive, extracts its actual .tflite file,
 * and checks the interpreter tensor contract before marking the classifier ready.
 * OCR models are checked by size here and fully validated when PaddleOCR opens them.
 */
object ModelDownloadManager {
  @Volatile var isDownloading: Boolean = false
    private set
  @Volatile var progress: Int = 0
    private set
  @Volatile var lastError: String = ""
    private set

  private val lock = Any()

  private const val NSFW_URL = "https://github.com/GantMan/nsfw_model/releases/download/1.2.0/mobilenet_v2_140_224.1.zip"
  private const val DET_URL = "https://huggingface.co/vladadu/pp-ocrv5-arabic-mobile-onnx/resolve/main/PP-OCRv5_mobile_det.onnx?download=true"
  private const val REC_URL = "https://huggingface.co/vladadu/pp-ocrv5-arabic-mobile-onnx/resolve/main/arabic_PP-OCRv5_mobile_rec.onnx?download=true"

  private const val NSFW_ARCHIVE_MAX = 125_000_000
  private const val OCR_DET_MAX = 24_000_000
  private const val OCR_REC_MAX = 32_000_000

  fun available(context: Context): Boolean {
    val file = File(context.filesDir, "models/nsfw.tflite")
    return file.isFile && file.length() in 1_000_000..30_000_000
  }

  fun classifierReady(context: Context): Boolean {
    if (!available(context)) return false
    val classifier = TfliteClassifier.load(context) ?: return false
    classifier.close()
    return true
  }

  fun ocrAvailable(context: Context): Boolean {
    val root = File(context.filesDir, "models")
    return File(root, "det/inference.onnx").let { it.isFile && it.length() in 1_000_000..OCR_DET_MAX } &&
      File(root, "rec/inference.onnx").let { it.isFile && it.length() in 1_000_000..OCR_REC_MAX }
  }

  fun ocrReady(context: Context): Boolean =
    ocrAvailable(context) &&
      runCatching { context.assets.open("models/rec/inference.yml").use { it.read() >= 0 } }.getOrDefault(false)

  fun ready(context: Context): Boolean = classifierReady(context) && ocrReady(context)

  fun ensureModels(context: Context): Boolean = synchronized(lock) {
    if (ready(context)) {
      progress = 100
      lastError = ""
      return true
    }
    if (isDownloading) return false
    isDownloading = true
    progress = 0
    lastError = ""
    try {
      val root = File(context.filesDir, "models")
      val det = File(root, "det/inference.onnx")
      val rec = File(root, "rec/inference.onnx")
      val nsfw = File(root, "nsfw.tflite")
      File(det.parent!!).mkdirs()
      File(rec.parent!!).mkdirs()

      if (!classifierReady(context)) {
        if (!downloadNsfw(context, nsfw)) return false
      }
      progress = 38

      if (!det.isFile || det.length() !in 1_000_000..OCR_DET_MAX) {
        if (!downloadVerified(DET_URL, det, OCR_DET_MAX, 38, 66)) {
          lastError = "دانلود مدل تشخیص متن ناموفق بود. اتصال اینترنت یا دسترسی به Hugging Face را بررسی کن."
          return false
        }
      }
      progress = 68

      if (!rec.isFile || rec.length() !in 1_000_000..OCR_REC_MAX) {
        if (!downloadVerified(REC_URL, rec, OCR_REC_MAX, 68, 96)) {
          lastError = "دانلود مدل خواندن متن ناموفق بود. اتصال اینترنت یا دسترسی به Hugging Face را بررسی کن."
          return false
        }
      }

      if (!classifierReady(context)) {
        lastError = "فایل مدل تصویر دانلود شد، اما با ورودی موردنیاز برنامه سازگار نیست."
        return false
      }
      progress = if (ocrAvailable(context)) 100 else 98
      true
    } catch (e: Exception) {
      lastError = "خطای دانلود: " + (e.message ?: e.javaClass.simpleName).take(180)
      false
    } finally {
      isDownloading = false
    }
  }

  private fun downloadNsfw(context: Context, target: File): Boolean {
    val root = target.parentFile ?: return false
    val zip = File(root, "nsfw-model.zip.tmp")
    val extracted = File(root, "nsfw.tflite.tmp")
    return try {
      if (!downloadTo(NSFW_URL, zip, NSFW_ARCHIVE_MAX, 0, 36)) {
        lastError = "دانلود آرشیو مدل تصویر انجام نشد. این فایل حدود ۱۰۰ مگابایت است؛ اینترنت پایدار لازم است."
        return false
      }

      var found = false
      ZipInputStream(BufferedInputStream(FileInputStream(zip))).use { input ->
        var entry = input.nextEntry
        while (entry != null) {
          if (!entry.isDirectory && entry.name.endsWith(".tflite", ignoreCase = true)) {
            FileOutputStream(extracted).use { output ->
              val buffer = ByteArray(16 * 1024)
              var total = 0L
              while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                total += n
                if (total > 30_000_000L) throw IllegalStateException("TFLite model is larger than expected")
                output.write(buffer, 0, n)
              }
              output.fd.sync()
            }
            if (extracted.length() > 1_000_000L) {
              found = true
              break
            }
            extracted.delete()
          }
          input.closeEntry()
          entry = input.nextEntry
        }
      }
      if (!found) {
        lastError = "داخل آرشیو دانلودشده هیچ فایل TFLite معتبری پیدا نشد."
        return false
      }

      replaceAtomically(extracted, target)
      if (!classifierReady(context)) {
        target.delete()
        lastError = "مدل دانلود شد اما قالب ورودی/خروجی آن با فیلتر PureGram سازگار نیست."
        return false
      }
      true
    } catch (e: Exception) {
      lastError = "استخراج مدل تصویر ناموفق بود: " + (e.message ?: e.javaClass.simpleName).take(150)
      false
    } finally {
      zip.delete()
      extracted.delete()
    }
  }

  private fun downloadVerified(url: String, target: File, maxBytes: Int, from: Int, to: Int): Boolean {
    val temp = File(target.parentFile, target.name + ".tmp")
    return try {
      if (!downloadTo(url, temp, maxBytes, from, to)) return false
      if (temp.length() < 1_000_000L) return false
      replaceAtomically(temp, target)
      true
    } finally {
      temp.delete()
    }
  }

  private fun downloadTo(address: String, target: File, maxBytes: Int, from: Int, to: Int): Boolean {
    var connection: HttpURLConnection? = null
    return try {
      val active = (URL(address).openConnection() as HttpURLConnection).apply {
        connectTimeout = 20_000
        readTimeout = 45_000
        requestMethod = "GET"
        instanceFollowRedirects = true
        setRequestProperty("User-Agent", "PureGram-Android/1.0")
        setRequestProperty("Accept-Encoding", "identity")
      }
      connection = active
      val code = active.responseCode
      if (code !in 200..299) {
        lastError = "سرور مدل پاسخ HTTP $code داد."
        return false
      }
      val announced = active.contentLengthLong
      if (announced > maxBytes) {
        lastError = "حجم فایل مدل از حد مجاز بیشتر است."
        return false
      }
      target.parentFile?.mkdirs()
      active.inputStream.use { input ->
        FileOutputStream(target).use { output ->
          val buffer = ByteArray(32 * 1024)
          var total = 0L
          while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            total += n
            if (total > maxBytes) throw IllegalStateException("download exceeded size limit")
            output.write(buffer, 0, n)
            val denominator = if (announced > 0) announced else maxBytes.toLong()
            val fraction = (total.toDouble() / denominator.toDouble()).coerceIn(0.0, 0.98)
            progress = (from + ((to - from) * fraction)).toInt()
          }
          output.fd.sync()
        }
      }
      target.isFile && target.length() > 0L && (announced <= 0 || target.length() == announced)
    } catch (e: Exception) {
      lastError = "ارتباط با سرور برقرار نشد: " + (e.message ?: e.javaClass.simpleName).take(140)
      false
    } finally {
      connection?.disconnect()
    }
  }

  private fun replaceAtomically(temp: File, target: File) {
    try {
      Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    } catch (_: Exception) {
      if (target.exists()) target.delete()
      if (!temp.renameTo(target)) {
        temp.copyTo(target, overwrite = true)
        temp.delete()
      }
    }
  }
}
