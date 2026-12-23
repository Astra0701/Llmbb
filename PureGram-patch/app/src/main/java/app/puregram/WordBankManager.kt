package app.puregram

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Downloads only phrase data. Screen images and OCR text are never uploaded. */
object WordBankManager {
  private const val MANIFEST_URL = "https://raw.githubusercontent.com/Astra0701/Llmbb/main/wordbank/manifest.json"
  private const val ALLOWED_PREFIX = "/Astra0701/Llmbb/main/wordbank/"
  @Volatile private var active: Map<String, List<String>> = emptyMap()

  fun load(context: Context): Map<String, List<String>> {
    val file = File(context.filesDir, "wordbank.json")
    val json = runCatching {
      if (file.isFile && file.length() in 2..512_000) file.readText()
      else context.assets.open("wordbank.json").bufferedReader().use { it.readText() }
    }.getOrNull()
    val parsed = json?.let(::parse).orEmpty()
    active = parsed
    return parsed
  }

  fun phrases(): Map<String, List<String>> = active

  fun update(context: Context): Boolean {
    var connection: HttpURLConnection? = null
    return try {
      val manifestConnection = (URL(MANIFEST_URL).openConnection() as HttpURLConnection).apply {
        connectTimeout = 7000
        readTimeout = 7000
        requestMethod = "GET"
        instanceFollowRedirects = false
      }
      connection = manifestConnection
      if (manifestConnection.responseCode != 200) return false
      val manifestText = manifestConnection.inputStream.bufferedReader().use { it.readText() }
      val manifest = JSONObject(manifestText)
      val version = manifest.optInt("version", -1)
      val filename = manifest.optString("file")
      val expected = manifest.optString("sha256").lowercase()
      if (version < 1 || filename != "wordbank.json" || !expected.matches(Regex("[a-f0-9]{64}"))) return false

      val url = URL("https://raw.githubusercontent.com/Astra0701/Llmbb/main/wordbank/$filename")
      if (url.host != "raw.githubusercontent.com" || !url.path.startsWith(ALLOWED_PREFIX)) return false
      val dataConnection = (url.openConnection() as HttpURLConnection).apply {
        connectTimeout = 7000
        readTimeout = 10000
        requestMethod = "GET"
        instanceFollowRedirects = false
      }
      val bytes = try {
        if (dataConnection.responseCode != 200) return false
        dataConnection.inputStream.use { input ->
          val out = java.io.ByteArrayOutputStream()
          val buffer = ByteArray(8192)
          var total = 0
          while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            total += count
            if (total > 512_000) return false
            out.write(buffer, 0, count)
          }
          out.toByteArray()
        }
      } finally { dataConnection.disconnect() }

      val digest = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
      if (digest != expected) return false
      val text = bytes.toString(Charsets.UTF_8)
      val parsed = parse(text)
      if (parsed.keys.containsAll(listOf("adult","suggestive","violence","graphic","drugs","alcohol","gambling")).not()) return false
      if (parsed.values.any { it.isEmpty() }) return false

      val target = File(context.filesDir, "wordbank.json")
      val temp = File(context.filesDir, "wordbank.json.tmp")
      temp.writeBytes(bytes)
      Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
      active = parsed
      true
    } catch (_: Exception) {
      false
    } finally { connection?.disconnect() }
  }

  private fun parse(text: String): Map<String, List<String>> = runCatching {
    val categories = JSONObject(text).getJSONObject("categories")
    listOf("adult","suggestive","violence","graphic","drugs","alcohol","gambling").associateWith { key ->
      val array = categories.optJSONArray(key) ?: org.json.JSONArray()
      (0 until array.length()).mapNotNull { i -> array.optString(i).takeIf { it.isNotBlank() && it.length <= 100 } }
        .take(5000)
    }
  }.getOrDefault(emptyMap())
}
