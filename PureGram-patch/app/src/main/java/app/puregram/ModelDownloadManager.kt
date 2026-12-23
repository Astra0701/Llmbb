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
import java.security.MessageDigest
import java.util.zip.ZipInputStream

/** Downloads only public model files; screen captures and OCR text are never uploaded. */
object ModelDownloadManager {
  @Volatile var isDownloading: Boolean = false
    private set
  @Volatile var progress: Int = 0
    private set
  private val lock = Any()

  private const val NSFW_SHA_FULL = "380f98f7685f9d8a386f8cc595b6dfcb972989aae3d1b8b270d3a4a5b96fab40"
  private const val DET_SHA = "c8d9b07063420ce5365c74e42532de48238feeeedcdb7a330b195708bc38a93f"
  private const val REC_SHA = "4e2f4ae42104e1b272463966c56ddafa3c6ad98ce9d8c7ed765ce66666ea13e1"
  private const val NSFW_URL = "https://github.com/GantMan/nsfw_model/releases/download/1.2.0/mobilenet_v2_140_224.1.zip"
  private const val DET_URL = "https://huggingface.co/vladadu/pp-ocrv5-arabic-mobile-onnx/resolve/main/PP-OCRv5_mobile_det.onnx?download=true"
  private const val REC_URL = "https://huggingface.co/vladadu/pp-ocrv5-arabic-mobile-onnx/resolve/main/arabic_PP-OCRv5_mobile_rec.onnx?download=true"

  fun available(context: Context): Boolean {
    val file = File(context.filesDir, "models/nsfw.tflite")
    return file.isFile && file.length() > 1_000_000
  }

  fun classifierReady(context: Context): Boolean =
    valid(File(context.filesDir, "models/nsfw.tflite"), NSFW_SHA_FULL)

  fun ocrAvailable(context: Context): Boolean {
    val root = File(context.filesDir, "models")
    return File(root, "det/inference.onnx").let { it.isFile && it.length() > 1_000_000 } &&
      File(root, "rec/inference.onnx").let { it.isFile && it.length() > 1_000_000 }
  }

  fun ocrReady(context: Context): Boolean {
    val root = File(context.filesDir, "models")
    return valid(File(root, "det/inference.onnx"), DET_SHA) &&
      valid(File(root, "rec/inference.onnx"), REC_SHA)
  }

  fun ready(context: Context): Boolean {
    val root = File(context.filesDir, "models")
    return valid(File(root, "nsfw.tflite"), NSFW_SHA_FULL) &&
      valid(File(root, "det/inference.onnx"), DET_SHA) &&
      valid(File(root, "rec/inference.onnx"), REC_SHA)
  }

  fun ensureModels(context: Context): Boolean = synchronized(lock) {
    if (ready(context)) { progress = 100; return true }
    if (isDownloading) return false
    isDownloading = true
    progress = 0
    try {
      val root = File(context.filesDir, "models")
      val det = File(root, "det/inference.onnx")
      val rec = File(root, "rec/inference.onnx")
      val nsfw = File(root, "nsfw.tflite")
      root.mkdirs()
      File(det.parent!!).mkdirs()
      File(rec.parent!!).mkdirs()
      if (!valid(nsfw, NSFW_SHA_FULL)) {
        if (!downloadNsfw(nsfw)) return false
      }
      progress = 34
      if (!valid(det, DET_SHA) && !downloadVerified(DET_URL, det, DET_SHA, 12_000_000)) return false
      progress = 67
      if (!valid(rec, REC_SHA) && !downloadVerified(REC_URL, rec, REC_SHA, 16_000_000)) return false
      progress = 100
      ready(context)
    } catch (_: Exception) {
      false
    } finally {
      isDownloading = false
    }
  }

  private fun downloadNsfw(target: File): Boolean {
    val zip = File(target.parentFile, "nsfw-model.zip.tmp")
    val extracted = File(target.parentFile, "nsfw.tflite.tmp")
    return try {
      if (!downloadTo(NSFW_URL, zip, 30_000_000)) return false
      ZipInputStream(BufferedInputStream(FileInputStream(zip))).use { input ->
        var entry = input.nextEntry
        var found = false
        while (entry != null) {
          if (!entry.isDirectory && entry.name.endsWith("saved_model.tflite")) {
            FileOutputStream(extracted).use { output ->
              val buffer = ByteArray(8192)
              var total = 0
              while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                total += n
                if (total > 22_000_000) return false
                output.write(buffer, 0, n)
              }
            }
            found = true
            break
          }
          input.closeEntry()
          entry = input.nextEntry
        }
        if (!found) return false
      }
      if (!valid(extracted, NSFW_SHA_FULL)) return false
      replaceAtomically(extracted, target)
      true
    } finally {
      zip.delete()
      extracted.delete()
    }
  }

  private fun downloadVerified(url: String, target: File, expected: String, maxBytes: Int): Boolean {
    val temp = File(target.parentFile, target.name + ".tmp")
    return try {
      if (!downloadTo(url, temp, maxBytes)) return false
      if (!valid(temp, expected)) return false
      replaceAtomically(temp, target)
      true
    } finally { temp.delete() }
  }

  private fun downloadTo(address: String, target: File, maxBytes: Int): Boolean {
    var connection: HttpURLConnection? = null
    return try {
      val activeConnection = (URL(address).openConnection() as HttpURLConnection).apply {
        connectTimeout = 15000
        readTimeout = 30000
        requestMethod = "GET"
        instanceFollowRedirects = true
        setRequestProperty("User-Agent", "PureGram-Android")
      }
      connection = activeConnection
      if (activeConnection.responseCode != 200) return false
      activeConnection.inputStream.use { input ->
        FileOutputStream(target).use { output ->
          val buffer = ByteArray(16 * 1024)
          var total = 0
          while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            total += n
            if (total > maxBytes) return false
            output.write(buffer, 0, n)
          }
          output.fd.sync()
        }
      }
      target.isFile && target.length() > 0
    } catch (_: Exception) {
      false
    } finally { connection?.disconnect() }
  }

  private fun valid(file: File, expected: String): Boolean =
    file.isFile && file.length() in 1..30_000_000 && sha256(file) == expected

  private fun sha256(file: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    FileInputStream(file).use { input ->
      val buffer = ByteArray(16 * 1024)
      while (true) {
        val n = input.read(buffer)
        if (n < 0) break
        digest.update(buffer, 0, n)
      }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
  }

  private fun replaceAtomically(temp: File, target: File) {
    Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
  }
}
