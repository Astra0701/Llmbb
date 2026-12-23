package app.puregram
import android.content.Context
import android.graphics.Bitmap
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel

object FilterPolicy {
  val LABELS = listOf("drawings", "hentai", "neutral", "porn", "sexy")
  fun parse(out: FloatArray): Map<String, Float> {
    require(out.size == LABELS.size && out.all { it.isFinite() && it in 0f..1f })
    return LABELS.indices.associate { LABELS[it] to out[it] }
  }
  fun normalize(pixels: IntArray, into: ByteBuffer) {
    into.rewind()
    for (c in pixels) for (shift in intArrayOf(16, 8, 0)) into.putFloat(((c shr shift) and 255) / 255f)
    into.rewind()
  }
  fun shouldBlock(scores: Map<String, Float>, threshold: Float, blockAdult: Boolean, blockSuggestive: Boolean): Boolean {
    val adult = (scores["porn"] ?: 0f) + (scores["hentai"] ?: 0f)
    val suggestive = scores["sexy"] ?: 0f
    return (blockAdult && adult >= threshold) || (blockSuggestive && suggestive >= threshold)
  }
}
interface Classifier : AutoCloseable { fun classify(image: Bitmap): Map<String, Float> }
class TfliteClassifier private constructor(private val tflite: Interpreter) : Classifier {
  private val input = ByteBuffer.allocateDirect(224 * 224 * 3 * 4).order(ByteOrder.nativeOrder())
  private val pixels = IntArray(224 * 224)
  override fun classify(image: Bitmap): Map<String, Float> {
    val small = Bitmap.createScaledBitmap(image, 224, 224, true)
    small.getPixels(pixels, 0, 224, 0, 0, 224, 224)
    if (small !== image) small.recycle()
    FilterPolicy.normalize(pixels, input)
    val out = Array(1) { FloatArray(FilterPolicy.LABELS.size) }
    tflite.run(input, out)
    return FilterPolicy.parse(out[0])
  }
  override fun close() = tflite.close()
  companion object {
    fun load(context: Context): Classifier? = runCatching {
      val file = File(context.filesDir, "models/nsfw.tflite")
      require(file.isFile && file.length() > 1_000_000)
      FileInputStream(file).use { stream ->
        val channel = stream.channel
        val interpreter = Interpreter(
          channel.map(FileChannel.MapMode.READ_ONLY, 0, channel.size()),
          Interpreter.Options().setNumThreads(2)
        )
        require(interpreter.getInputTensor(0).shape().contentEquals(intArrayOf(1, 224, 224, 3)))
        require(interpreter.getInputTensor(0).dataType() == DataType.FLOAT32)
        require(interpreter.getOutputTensor(0).shape().contentEquals(intArrayOf(1, 5)))
        require(interpreter.getOutputTensor(0).dataType() == DataType.FLOAT32)
        TfliteClassifier(interpreter)
      }
    }.getOrNull()
  }
}
