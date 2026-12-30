package com.cozybite

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.imageclassifier.ImageClassifier
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.io.File
import java.io.FileInputStream
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/** Rough values for a typical home serving. Edit to match your own portions. */
data class Food(
    val name: String,
    val unit: String,
    val kcal: Int,
    val group: String,
    val keys: String = "",
    val icon: String = "🍽",
    val carbs: Int = 0,
    val protein: Int = 0,
    val fat: Int = 0
)

val FOODS = listOf(
    // Meals (26) - Biryani precedes Chicken/Paneer curry to break equal-length key ties
    Food("Roti / Chapati", "piece", 110, "Meals", "roti,chapati", "🫓", 20, 3, 2),
    Food("Paratha", "piece", 250, "Meals", "paratha", "🫓", 32, 5, 11),
    Food("Aloo paratha", "piece", 290, "Meals", "aloo paratha", "🫓", 40, 6, 12),
    Food("Naan", "piece", 260, "Meals", "naan", "🫓", 45, 8, 5),
    Food("Puri", "piece", 120, "Meals", "puri,poori", "🫓", 14, 2, 6),
    Food("Cooked rice", "katori", 200, "Meals", "rice", "🍚", 44, 4, 1),
    Food("Pulao", "katori", 250, "Meals", "pulao,pilaf", "🍚", 40, 5, 8),
    Food("Fried rice", "plate", 360, "Meals", "fried rice", "🍛", 52, 8, 13),
    Food("Biryani", "plate", 500, "Meals", "biryani", "🍛", 62, 22, 18),
    Food("Khichdi", "katori", 180, "Meals", "khichdi", "🥣", 28, 6, 4),
    Food("Dal", "katori", 160, "Meals", "dal,lentil", "🍲", 22, 9, 4),
    Food("Chole", "katori", 240, "Meals", "chole,chana masala,chickpea", "🍲", 30, 10, 9),
    Food("Rajma", "katori", 220, "Meals", "rajma,kidney bean", "🍲", 28, 10, 7),
    Food("Sabzi", "katori", 150, "Meals", "sabzi,curry", "🥘", 14, 4, 9),
    Food("Paneer curry", "katori", 300, "Meals", "paneer", "🍲", 10, 14, 22),
    Food("Chicken curry", "katori", 250, "Meals", "chicken", "🍛", 8, 18, 16),
    Food("Butter chicken", "katori", 320, "Meals", "butter chicken,makhani", "🍛", 10, 18, 22),
    Food("Tandoori chicken", "piece", 210, "Meals", "tandoori chicken", "🍗", 3, 28, 9),
    Food("Egg curry", "katori", 220, "Meals", "egg curry", "🍛", 8, 11, 16),
    Food("Fish curry", "katori", 240, "Meals", "fish curry,fish", "🐟", 6, 22, 14),
    Food("Pav bhaji", "plate", 400, "Meals", "pav bhaji", "🥘", 52, 10, 17),
    Food("Pasta", "bowl", 350, "Meals", "pasta,spaghetti,penne,macaroni", "🍝", 52, 11, 10),
    Food("Noodles", "bowl", 340, "Meals", "noodle,chowmein,ramen,maggi", "🍜", 48, 8, 12),
    Food("Pizza", "slice", 280, "Meals", "pizza", "🍕", 33, 12, 11),
    Food("Burger", "piece", 450, "Meals", "burger", "🍔", 42, 20, 22),
    Food("Curd / Dahi", "katori", 95, "Meals", "curd,dahi,yogurt,raita", "🥣", 7, 5, 5),
    // Snacks (25)
    Food("Idli", "piece", 60, "Snacks", "idli", "⚪", 12, 2, 0),
    Food("Dosa", "piece", 170, "Snacks", "dosa", "🥞", 26, 4, 6),
    Food("Masala dosa", "piece", 260, "Snacks", "masala dosa", "🥞", 38, 5, 10),
    Food("Poha", "plate", 270, "Snacks", "poha", "🥣", 45, 5, 7),
    Food("Upma", "katori", 190, "Snacks", "upma", "🥣", 28, 5, 6),
    Food("Dhokla", "piece", 75, "Snacks", "dhokla", "🟨", 12, 3, 2),
    Food("Samosa", "piece", 260, "Snacks", "samosa", "🥟", 28, 4, 15),
    Food("Pakora / Bhajji", "plate", 280, "Snacks", "pakora,bhajji,fritter", "🍤", 24, 5, 18),
    Food("Vada pav", "piece", 300, "Snacks", "vada pav", "🍔", 40, 6, 13),
    Food("Pani puri", "plate", 180, "Snacks", "pani puri,golgappa,puchka", "🥙", 30, 4, 5),
    Food("Paneer tikka", "plate", 280, "Snacks", "paneer tikka", "🍢", 8, 18, 20),
    Food("Momos", "plate", 250, "Snacks", "momo,dumpling", "🥟", 32, 9, 9),
    Food("Sandwich", "piece", 250, "Snacks", "sandwich", "🥪", 30, 8, 10),
    Food("Bread toast", "slice", 90, "Snacks", "toast,bread", "🍞", 15, 3, 2),
    Food("Oats", "bowl", 210, "Snacks", "oat,oatmeal,porridge", "🥣", 34, 7, 5),
    Food("French fries", "serving", 310, "Snacks", "french fries,fries", "🍟", 41, 4, 15),
    Food("Egg", "piece", 75, "Snacks", "egg,omelet,omelette", "🥚", 1, 6, 5),
    Food("Banana", "piece", 105, "Snacks", "banana", "🍌", 27, 1, 0),
    Food("Apple", "piece", 95, "Snacks", "apple", "🍎", 25, 0, 0),
    Food("Mango", "piece", 150, "Snacks", "mango", "🥭", 38, 2, 1),
    Food("Orange", "piece", 65, "Snacks", "orange", "🍊", 16, 1, 0),
    Food("Peanuts / Chana", "handful", 170, "Snacks", "peanut,chana,almond,nut", "🥜", 6, 7, 14),
    Food("Biscuit / Cookie", "piece", 70, "Snacks", "biscuit,cookie", "🍪", 10, 1, 3),
    Food("Gulab jamun", "piece", 150, "Snacks", "gulab jamun", "🍡", 22, 2, 6),
    Food("Salad", "bowl", 80, "Snacks", "salad", "🥗", 10, 3, 3),
    // Drinks (11)
    Food("Tea with milk and sugar", "cup", 90, "Drinks", "tea,chai,milk tea", "🫖", 12, 3, 3),
    Food("Green tea", "cup", 5, "Drinks", "green tea", "🍵", 0, 0, 0),
    Food("Coffee with milk and sugar", "cup", 100, "Drinks", "coffee,latte,cappuccino", "☕", 12, 3, 4),
    Food("Black coffee", "cup", 5, "Drinks", "black coffee,espresso,americano", "☕", 0, 0, 0),
    Food("Lassi", "glass", 210, "Drinks", "lassi", "🥛", 28, 6, 8),
    Food("Buttermilk / Chaas", "glass", 45, "Drinks", "buttermilk,chaas", "🥛", 4, 3, 2),
    Food("Coconut water", "glass", 50, "Drinks", "coconut water", "🥥", 11, 1, 0),
    Food("Fruit juice", "glass", 120, "Drinks", "juice,smoothie", "🧃", 28, 1, 0),
    Food("Protein shake", "glass", 160, "Drinks", "protein shake,whey", "🥤", 6, 25, 3),
    Food("Milk", "glass", 150, "Drinks", "milk", "🥛", 12, 8, 8),
    Food("Soft drink", "can", 140, "Drinks", "cola,soda,soft drink", "🥤", 39, 0, 0)
)

val DEFAULT_FAVS = setOf("Roti / Chapati", "Chicken curry", "Coffee with milk and sugar")

data class Entry(
    val time: Long,
    val date: LocalDate,
    val name: String,
    val qty: Float,
    val kcal: Int,
    val thumb: String = ""
)

data class PortionEstimate(
    val qty: Float,
    val label: String,
    val reason: String,
    val usedDepth: Boolean
)

data class ScanResult(
    val hit: Pair<Food, Pair<String, Float>>?,
    val bestGuess: String?,
    val portion: PortionEstimate,
    val error: String? = null
)

class Store(context: Context) {
    val prefs = context.getSharedPreferences("cozy", Context.MODE_PRIVATE)
    fun load(): List<Entry> = prefs.getString("log", "")!!.lines().filter { it.isNotBlank() }.map {
        val p = it.split("|")
        Entry(p[0].toLong(), LocalDate.parse(p[1]), p[2], p[3].toFloat(), p[4].toInt(), p.getOrNull(5) ?: "")
    }
    fun save(list: List<Entry>) = prefs.edit().putString(
        "log",
        list.joinToString("\n") { "${it.time}|${it.date}|${it.name}|${it.qty}|${it.kcal}|${it.thumb}" }
    ).apply()
    fun loadFavs(): Set<String> = prefs.getStringSet("favs", null)?.toSet() ?: DEFAULT_FAVS
    fun saveFavs(set: Set<String>) = prefs.edit().putStringSet("favs", HashSet(set)).apply()
}

fun foodByName(name: String): Food? = FOODS.firstOrNull { it.name == name }
fun fmtQty(q: Float): String = if (q % 1f == 0f) q.toInt().toString() else "$q"
fun fmtNum(n: Int): String = NumberFormat.getIntegerInstance().format(n)
private val timeFmt = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
fun fmtTime(ms: Long): String = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(timeFmt)

fun saveThumb(context: Context, bitmap: Bitmap, time: Long): String = try {
    val dir = File(context.filesDir, "thumbs").apply { mkdirs() }
    val maxSide = maxOf(bitmap.width, bitmap.height)
    val scale = if (maxSide > 240) 240f / maxSide else 1f
    val tw = maxOf(1, (bitmap.width * scale).roundToInt())
    val th = maxOf(1, (bitmap.height * scale).roundToInt())
    val small = Bitmap.createScaledBitmap(bitmap, tw, th, true)
    val out = File(dir, "$time.jpg")
    FileOutputStream(out).use { small.compress(Bitmap.CompressFormat.JPEG, 80, it) }
    if (small !== bitmap) small.recycle()
    out.name
} catch (_: Exception) { "" }

fun loadThumb(context: Context, name: String): Bitmap? {
    if (name.isBlank()) return null
    val f = File(context.filesDir, "thumbs/$name")
    return if (f.exists()) BitmapFactory.decodeFile(f.path) else null
}

fun deleteThumb(context: Context, name: String) {
    if (name.isNotBlank()) File(context.filesDir, "thumbs/$name").delete()
}

fun clearThumbs(context: Context) { File(context.filesDir, "thumbs").deleteRecursively() }

private var cachedLabels: Map<Int, String>? = null
private fun getLabels(context: Context): Map<Int, String> {
    cachedLabels?.let { return it }
    val map = context.assets.open("labels.csv").bufferedReader().useLines { lines ->
        lines.drop(1).filter { it.isNotBlank() && it.contains(",") }
            .associate { it.substringBefore(",").trim().toInt() to it.substringAfter(",").trim().trim('"') }
    }
    cachedLabels = map
    return map
}

private fun loadModelBuffer(context: Context, assetName: String): MappedByteBuffer {
    context.assets.openFd(assetName).use { fd ->
        FileInputStream(fd.fileDescriptor).use { fis ->
            return fis.channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
        }
    }
}

fun recognise(context: Context, bitmap: Bitmap): List<Pair<String, Float>> {
    val names = getLabels(context)
    val options = ImageClassifier.ImageClassifierOptions.builder()
        .setBaseOptions(BaseOptions.builder().setModelAssetPath("food.tflite").build())
        .setMaxResults(3).build()
    val argb = if (bitmap.config == Bitmap.Config.ARGB_8888) bitmap else bitmap.copy(Bitmap.Config.ARGB_8888, false)
    try {
        ImageClassifier.createFromOptions(context, options).use { model ->
            val image = BitmapImageBuilder(argb).build()
            return model.classify(image).classificationResult().classifications()[0].categories()
                .map { (names[it.index()] ?: it.categoryName()) to it.score() }
                .filter { it.first != "__background__" }
        }
    } finally {
        if (argb !== bitmap) argb.recycle()
    }
}

fun estimatePortion(context: Context, bitmap: Bitmap): PortionEstimate = try {
    val modelBuffer = loadModelBuffer(context, "depth.tflite")
    Interpreter(modelBuffer, Interpreter.Options().apply { setNumThreads(4) }).use { interpreter ->
        val inputTensor = interpreter.getInputTensor(0)
        val inShape = inputTensor.shape()
        val inType = inputTensor.dataType()
        val isNchw = inShape.size == 4 && inShape[1] == 3 && inShape[3] != 3
        val inH = if (isNchw) inShape[2] else inShape[1]
        val inW = if (isNchw) inShape[3] else inShape[2]
        val argb = if (bitmap.config == Bitmap.Config.ARGB_8888) bitmap else bitmap.copy(Bitmap.Config.ARGB_8888, false)
        val scaled = Bitmap.createScaledBitmap(argb, inW, inH, true)
        val pixels = IntArray(inW * inH)
        scaled.getPixels(pixels, 0, inW, 0, 0, inW, inH)
        if (scaled !== argb) scaled.recycle()
        if (argb !== bitmap) argb.recycle()
        val bpc = if (inType == DataType.UINT8) 1 else 4
        val inBuf = ByteBuffer.allocateDirect(inW * inH * 3 * bpc).order(ByteOrder.nativeOrder())
        val mean = floatArrayOf(0.485f, 0.456f, 0.406f)
        val std = floatArrayOf(0.229f, 0.224f, 0.225f)
        if (inType == DataType.UINT8) {
            if (isNchw) {
                for (c in 0..2) {
                    for (p in pixels) {
                        val v = when (c) {
                            0 -> (p shr 16) and 0xFF
                            1 -> (p shr 8) and 0xFF
                            else -> p and 0xFF
                        }
                        inBuf.put(v.toByte())
                    }
                }
            } else {
                for (p in pixels) {
                    inBuf.put(((p shr 16) and 0xFF).toByte())
                    inBuf.put(((p shr 8) and 0xFF).toByte())
                    inBuf.put((p and 0xFF).toByte())
                }
            }
        } else {
            if (isNchw) {
                for (c in 0..2) {
                    for (p in pixels) {
                        val raw = when (c) {
                            0 -> ((p shr 16) and 0xFF) / 255f
                            1 -> ((p shr 8) and 0xFF) / 255f
                            else -> (p and 0xFF) / 255f
                        }
                        inBuf.putFloat((raw - mean[c]) / std[c])
                    }
                }
            } else {
                for (p in pixels) {
                    inBuf.putFloat((((p shr 16) and 0xFF) / 255f - mean[0]) / std[0])
                    inBuf.putFloat((((p shr 8) and 0xFF) / 255f - mean[1]) / std[1])
                    inBuf.putFloat(((p and 0xFF) / 255f - mean[2]) / std[2])
                }
            }
        }
        inBuf.rewind()
        val outTensor = interpreter.getOutputTensor(0)
        val outShape = outTensor.shape()
        val outType = outTensor.dataType()
        val (outH, outW) = when {
            outShape.size == 4 && outShape[3] == 1 -> outShape[1] to outShape[2]
            outShape.size == 4 && outShape[1] == 1 -> outShape[2] to outShape[3]
            outShape.size == 3 -> outShape[1] to outShape[2]
            else -> error("Unexpected shape ${outShape.contentToString()}")
        }
        val count = outH * outW
        val outBuf = ByteBuffer.allocateDirect(if (outType == DataType.UINT8) count else count * 4)
            .order(ByteOrder.nativeOrder())
        interpreter.run(inBuf, outBuf)
        outBuf.rewind()
        val depth = FloatArray(count)
        if (outType == DataType.UINT8) {
            val q = outTensor.quantizationParams()
            val sc = if (q.scale == 0f) 1f else q.scale
            for (i in 0 until count) depth[i] = ((outBuf.get().toInt() and 0xFF) - q.zeroPoint) * sc
        } else {
            for (i in 0 until count) depth[i] = outBuf.float
        }
        scoreDepthMap(depth, outW, outH)
    }
} catch (_: FileNotFoundException) {
    PortionEstimate(1f, "Medium", "Auto-size: 1× default (depth.tflite not found)", false)
} catch (e: Exception) {
    PortionEstimate(1f, "Medium", "Auto-size: 1× fallback (${e.javaClass.simpleName})", false)
}

private fun scoreDepthMap(depth: FloatArray, w: Int, h: Int): PortionEstimate {
    val sample = ArrayList<Float>(depth.size / 16 + 1)
    var idx = 0
    while (idx < depth.size) {
        val v = depth[idx]
        if (v.isFinite()) sample.add(v)
        idx += 16
    }
    if (sample.size < 16) return PortionEstimate(1f, "Medium", "Depth map empty · defaulted to 1×", false)
    sample.sort()
    val p5 = sample[(sample.size * 0.05f).toInt().coerceIn(0, sample.lastIndex)]
    val p95 = sample[(sample.size * 0.95f).toInt().coerceIn(0, sample.lastIndex)]
    val span = p95 - p5
    if (span < 1e-4f) return PortionEstimate(1f, "Medium", "Flat scene · defaulted to 1×", true)
    val norm = FloatArray(depth.size) { i -> ((depth[i] - p5) / span).coerceIn(0f, 1f) }
    fun cornerMedian(x0: Int, x1: Int, y0: Int, y1: Int): Float {
        val vals = ArrayList<Float>()
        for (y in y0 until y1) {
            val row = y * w
            for (x in x0 until x1) vals.add(norm[row + x])
        }
        vals.sort()
        return vals[vals.size / 2]
    }
    val cw = maxOf(2, (w * 0.12f).toInt())
    val ch = maxOf(2, (h * 0.12f).toInt())
    val tl = cornerMedian(0, cw, 0, ch)
    val tr = cornerMedian(w - cw, w, 0, ch)
    val bl = cornerMedian(0, cw, h - ch, h)
    val br = cornerMedian(w - cw, w, h - ch, h)
    var fgCount = 0
    var fgHeightSum = 0f
    var centerSum = 0f
    var centerCount = 0
    for (y in 0 until h) {
        val ty = y.toFloat() / maxOf(1, h - 1)
        val row = y * w
        for (x in 0 until w) {
            val tx = x.toFloat() / maxOf(1, w - 1)
            val top = tl + (tr - tl) * tx
            val bot = bl + (br - bl) * tx
            val plane = top + (bot - top) * ty
            val d = norm[row + x]
            val elev = d - plane
            if (elev > 0.22f) {
                fgCount++
                fgHeightSum += elev
            }
            if (x in (w / 4) until (w * 3 / 4) && y in (h / 4) until (h * 3 / 4)) {
                centerSum += d
                centerCount++
            }
        }
    }
    val fgArea = fgCount.toFloat() / norm.size
    val meanHeight = if (fgCount > 0) fgHeightSum / fgCount else 0f
    val cornerMean = (tl + tr + bl + br) / 4f
    val centerMean = if (centerCount > 0) centerSum / centerCount else cornerMean
    if (fgArea < 0.06f && (centerMean - cornerMean) < 0.08f) {
        return PortionEstimate(1f, "Medium", "Flat/top-down view · rough 1× estimate", true)
    }
    val volumeScore = fgArea * (0.4f + meanHeight * 1.2f)
    val (qty, label) = when {
        volumeScore < 0.22f -> 0.5f to "Small"
        volumeScore < 0.62f -> 1.0f to "Medium"
        volumeScore < 0.80f -> 1.5f to "Large"
        else -> 2.0f to "XL"
    }
    val pct = (fgArea * 100).toInt()
    val s = ((volumeScore * 100).toInt() / 100f)
    return PortionEstimate(qty, label, "Depth est: $label (${fmtQty(qty)}×, ${pct}% raised, s=$s)", true)
}

fun analyzeMeal(context: Context, bitmap: Bitmap): ScanResult {
    val portion = estimatePortion(context, bitmap)
    return try {
        val guesses = recognise(context, bitmap)
        val hit = guesses.filter { it.second >= 0.2f }.firstNotNullOfOrNull { g -> match(g.first)?.let { it to g } }
        ScanResult(hit = hit, bestGuess = guesses.firstOrNull()?.first, portion = portion)
    } catch (e: Exception) {
        ScanResult(hit = null, bestGuess = null, portion = portion, error = e.javaClass.simpleName)
    }
}

fun match(label: String): Food? = FOODS.asSequence()
    .flatMap { food -> food.keys.split(",").asSequence().map { food to it.trim() } }
    .filter { (_, k) -> k.isNotEmpty() && Regex("\\b${Regex.escape(k)}s?\\b", RegexOption.IGNORE_CASE).containsMatchIn(label) }
    .maxByOrNull { (_, k) -> k.length }
    ?.first
