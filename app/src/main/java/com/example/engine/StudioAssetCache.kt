package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.util.LruCache
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.InstalledFont
import java.io.File
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object StudioAssetCache {

    private var appContext: Context? = null

    private val bitmapCache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    private val processedImageCache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    private val textureCache = mutableMapOf<String, Bitmap>()
    private val fontCache = mutableMapOf<String, Typeface>()

    fun init(context: Context) {
        if (appContext == null) {
            appContext = context.applicationContext
        }
    }

    fun getBitmap(path: String?): Bitmap? {
        if (path.isNullOrBlank()) return null
        bitmapCache.get(path)?.let { if (!it.isRecycled) return it }
        val file = File(path)
        if (!file.exists()) return null
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bmp = runCatching { BitmapFactory.decodeFile(file.absolutePath, opts) }.getOrNull() ?: return null
        bitmapCache.put(path, bmp)
        return bmp
    }

    @JvmOverloads
    fun getProcessedImageBitmap(
        path: String?,
        eraseColorArgb: Long?,
        tolerance: Float,
        edgeFlood: Boolean = true,
        feather: Float = 0.35f
    ): Bitmap? {
        val base = getBitmap(path) ?: return null
        if (eraseColorArgb == null || path.isNullOrBlank()) return base

        val tolKey = (tolerance.coerceIn(0.02f, 0.75f) * 100f).roundToInt()
        val fKey = (feather.coerceIn(0f, 0.9f) * 100f).roundToInt()
        val modeKey = if (edgeFlood) "flood" else "chroma"
        val key = "$path|$eraseColorArgb|$tolKey|$modeKey|$fKey"
        processedImageCache.get(key)?.let { if (!it.isRecycled) return it }

        val w = base.width
        val h = base.height
        val pixels = IntArray(w * h)
        base.getPixels(pixels, 0, w, 0, 0, w, h)
        if (edgeFlood) {
            removeBackgroundEdgeFlood(pixels, w, h, eraseColorArgb, tolerance, feather)
        } else {
            eraseColorFromPixels(pixels, eraseColorArgb, tolerance, feather)
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        processedImageCache.put(key, out)
        return out
    }

    fun autoDetectImageBgColor(path: String?): Long? {
        val base = getBitmap(path) ?: return null
        val w = base.width
        val h = base.height
        if (w <= 0 || h <= 0) return null
        val pixels = IntArray(w * h)
        base.getPixels(pixels, 0, w, 0, 0, w, h)
        return detectBorderDominantColor(pixels, w, h)
    }

    fun detectBorderDominantColor(pixels: IntArray, width: Int, height: Int): Long {
        if (width <= 0 || height <= 0 || pixels.size < width * height) return 0xFFFFFFFFL
        val counts = HashMap<Int, Int>()
        val sumR = HashMap<Int, Long>()
        val sumG = HashMap<Int, Long>()
        val sumB = HashMap<Int, Long>()

        fun record(px: Int) {
            val a = (px ushr 24) and 0xFF
            if (a < 32) return
            val r = (px shr 16) and 0xFF
            val g = (px shr 8) and 0xFF
            val b = px and 0xFF
            val bucket = ((r shr 3) shl 10) or ((g shr 3) shl 5) or (b shr 3)
            counts[bucket] = (counts[bucket] ?: 0) + 1
            sumR[bucket] = (sumR[bucket] ?: 0L) + r
            sumG[bucket] = (sumG[bucket] ?: 0L) + g
            sumB[bucket] = (sumB[bucket] ?: 0L) + b
        }

        val stepX = max(1, width / 120)
        val stepY = max(1, height / 120)
        var x = 0
        while (x < width) {
            record(pixels[x])
            record(pixels[(height - 1) * width + x])
            x += stepX
        }
        var y = 0
        while (y < height) {
            record(pixels[y * width])
            record(pixels[y * width + (width - 1)])
            y += stepY
        }

        val bestBucket = counts.maxByOrNull { it.value }?.key ?: return 0xFFFFFFFFL
        val n = (counts[bestBucket] ?: 1).toLong()
        val r = ((sumR[bestBucket] ?: 255L) / n).toInt().coerceIn(0, 255)
        val g = ((sumG[bestBucket] ?: 255L) / n).toInt().coerceIn(0, 255)
        val b = ((sumB[bestBucket] ?: 255L) / n).toInt().coerceIn(0, 255)
        return 0xFF000000L or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
    }

    @JvmOverloads
    fun removeBackgroundEdgeFlood(
        pixels: IntArray,
        width: Int,
        height: Int,
        targetArgb: Long,
        tolerance: Float,
        feather: Float = 0.35f
    ) {
        if (width <= 0 || height <= 0 || pixels.size < width * height) return
        val tr = ((targetArgb shr 16) and 0xFFL).toInt()
        val tg = ((targetArgb shr 8) and 0xFFL).toInt()
        val tb = (targetArgb and 0xFFL).toInt()
        val maxDist = tolerance.coerceIn(0.02f, 0.75f) * 441.67f
        val featherRatio = feather.coerceIn(0f, 0.9f)
        val solidCutDist = maxDist * (1f - featherRatio * 0.65f)

        val total = width * height
        val visited = BooleanArray(total)
        val queue = IntArray(total)
        var head = 0
        var tail = 0

        fun colorDist(px: Int): Float {
            val r = (px shr 16) and 0xFF
            val g = (px shr 8) and 0xFF
            val b = px and 0xFF
            val dr = (r - tr).toFloat()
            val dg = (g - tg).toFloat()
            val db = (b - tb).toFloat()
            return sqrt(dr * dr + dg * dg + db * db)
        }

        fun tryEnqueue(idx: Int) {
            if (visited[idx]) return
            val px = pixels[idx]
            val a = (px ushr 24) and 0xFF
            if (a == 0 || colorDist(px) <= maxDist) {
                visited[idx] = true
                queue[tail++] = idx
            }
        }

        for (x in 0 until width) {
            tryEnqueue(x)
            tryEnqueue((height - 1) * width + x)
        }
        for (y in 1 until height - 1) {
            tryEnqueue(y * width)
            tryEnqueue(y * width + (width - 1))
        }

        while (head < tail) {
            val idx = queue[head++]
            val x = idx % width
            val y = idx / width
            if (x > 0) tryEnqueue(idx - 1)
            if (x + 1 < width) tryEnqueue(idx + 1)
            if (y > 0) tryEnqueue(idx - width)
            if (y + 1 < height) tryEnqueue(idx + width)
        }

        for (i in 0 until total) {
            if (!visited[i]) continue
            val px = pixels[i]
            val a = (px ushr 24) and 0xFF
            if (a == 0) continue
            val dist = colorDist(px)
            if (dist <= solidCutDist) {
                pixels[i] = px and 0x00FFFFFF
            } else {
                val factor = ((dist - solidCutDist) / max(1f, maxDist - solidCutDist)).coerceIn(0f, 1f)
                val newA = (a * factor).roundToInt().coerceIn(0, 255)
                pixels[i] = (newA shl 24) or (px and 0x00FFFFFF)
            }
        }

        // Gentle 1px anti-halo smoothing along boundary foreground pixels
        if (featherRatio > 0.05f) {
            val haloDist = maxDist * 1.18f
            for (y in 0 until height) {
                val rowOff = y * width
                for (x in 0 until width) {
                    val idx = rowOff + x
                    if (visited[idx]) continue
                    val px = pixels[idx]
                    val a = (px ushr 24) and 0xFF
                    if (a == 0) continue
                    val hasErasedNeighbor =
                        (x > 0 && visited[idx - 1]) ||
                            (x + 1 < width && visited[idx + 1]) ||
                            (y > 0 && visited[idx - width]) ||
                            (y + 1 < height && visited[idx + width])
                    if (hasErasedNeighbor) {
                        val dist = colorDist(px)
                        if (dist <= haloDist) {
                            val factor = ((dist - maxDist * 0.7f) / max(1f, haloDist - maxDist * 0.7f)).coerceIn(0.18f, 1f)
                            val newA = (a * factor).roundToInt().coerceIn(0, 255)
                            pixels[idx] = (newA shl 24) or (px and 0x00FFFFFF)
                        }
                    }
                }
            }
        }
    }

    @JvmOverloads
    fun eraseColorFromPixels(
        pixels: IntArray,
        targetArgb: Long,
        tolerance: Float,
        feather: Float = 0.35f
    ) {
        val tr = ((targetArgb shr 16) and 0xFFL).toInt()
        val tg = ((targetArgb shr 8) and 0xFFL).toInt()
        val tb = (targetArgb and 0xFFL).toInt()
        val maxDist = (tolerance.coerceIn(0.02f, 0.75f) * 441.67f)
        val featherRatio = feather.coerceIn(0f, 0.9f)
        val featherStart = maxDist * (1f - featherRatio * 0.65f)

        for (i in pixels.indices) {
            val px = pixels[i]
            val a = (px ushr 24) and 0xFF
            if (a == 0) continue
            val r = (px shr 16) and 0xFF
            val g = (px shr 8) and 0xFF
            val b = px and 0xFF
            val dr = (r - tr).toFloat()
            val dg = (g - tg).toFloat()
            val db = (b - tb).toFloat()
            val dist = sqrt(dr * dr + dg * dg + db * db)
            if (dist <= featherStart) {
                pixels[i] = px and 0x00FFFFFF
            } else if (dist < maxDist) {
                val factor = ((dist - featherStart) / max(1f, maxDist - featherStart)).coerceIn(0f, 1f)
                val newA = (a * factor).roundToInt().coerceIn(0, 255)
                pixels[i] = (newA shl 24) or (px and 0x00FFFFFF)
            }
        }
    }

    fun getTextureBitmap(textureId: String?): Bitmap? {
        if (textureId.isNullOrBlank()) return null
        if (!textureId.startsWith("preset:")) {
            return getBitmap(textureId)
        }
        textureCache[textureId]?.let { if (!it.isRecycled) return it }
        val bmp = generateProceduralTexture(textureId)
        textureCache[textureId] = bmp
        return bmp
    }

    private fun generateProceduralTexture(presetId: String): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        when (presetId) {
            "preset:gold_foil" -> {
                val p = Paint().apply {
                    shader = LinearGradient(
                        0f, 0f, size.toFloat(), size.toFloat(),
                        intArrayOf(0xFFFFE082.toInt(), 0xFFD97706.toInt(), 0xFFFFF3B0.toInt(), 0xFFB45309.toInt()),
                        floatArrayOf(0f, 0.35f, 0.7f, 1f),
                        Shader.TileMode.MIRROR
                    )
                }
                c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), p)
                val fleck = Paint(Paint.ANTI_ALIAS_FLAG)
                for (i in 0..90) {
                    val x = ((i * 53) % size).toFloat()
                    val y = ((i * 97) % size).toFloat()
                    fleck.color = if (i % 2 == 0) 0x55FFFFFF else 0x3378350F
                    c.drawCircle(x, y, 2.5f + (i % 4), fleck)
                }
            }
            "preset:brushed_metal" -> {
                c.drawColor(0xFF94A3B8.toInt())
                val streak = Paint()
                for (y in 0 until size step 2) {
                    val shade = 140 + ((y * 19) % 75)
                    streak.color = (0xFF shl 24) or (shade shl 16) or ((shade + 6) shl 8) or (shade + 14)
                    streak.strokeWidth = 1.5f
                    c.drawLine(0f, y.toFloat(), size.toFloat(), y.toFloat(), streak)
                }
            }
            "preset:carbon" -> {
                c.drawColor(0xFF0F172A.toInt())
                val tile = 16f
                val light = Paint().apply { color = 0xFF1E293B.toInt() }
                val hi = Paint().apply { color = 0xFF334155.toInt() }
                var y = 0f
                var row = 0
                while (y < size) {
                    var x = 0f
                    var col = 0
                    while (x < size) {
                        val p = if ((row + col) % 2 == 0) light else hi
                        c.drawRect(x + 1f, y + 1f, x + tile - 1f, y + tile / 2f, p)
                        x += tile
                        col++
                    }
                    y += tile / 2f
                    row++
                }
            }
            "preset:marble" -> {
                c.drawColor(0xFFF8FAFC.toInt())
                val vein = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0x5564748B
                    strokeWidth = 2.5f
                }
                for (i in 0 until size step 4) {
                    val y1 = (sin(i * 0.08f) * 26f + i * 0.9f) % size
                    val y2 = (cos(i * 0.06f) * 22f + i * 1.1f) % size
                    c.drawLine(i.toFloat(), y1, (i + 12f), y2, vein)
                }
            }
            "preset:wood" -> {
                c.drawColor(0xFF92400E.toInt())
                val grain = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 3f }
                for (x in 0 until size step 6) {
                    grain.color = if ((x / 6) % 2 == 0) 0xFF78350F.toInt() else 0xFFB45309.toInt()
                    val wave = sin(x * 0.14f) * 8f
                    c.drawLine(x + wave, 0f, x - wave, size.toFloat(), grain)
                }
            }
            else -> {
                // preset:neon_mesh
                val p = Paint().apply {
                    shader = LinearGradient(
                        0f, 0f, size.toFloat(), size.toFloat(),
                        intArrayOf(0xFF7209B7.toInt(), 0xFF4CC9F0.toInt(), 0xFFF72585.toInt()),
                        null,
                        Shader.TileMode.MIRROR
                    )
                }
                c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), p)
                val grid = Paint().apply {
                    color = 0x44FFFFFF
                    strokeWidth = 1.5f
                }
                for (k in 0 until size step 16) {
                    c.drawLine(k.toFloat(), 0f, k.toFloat(), size.toFloat(), grid)
                    c.drawLine(0f, k.toFloat(), size.toFloat(), k.toFloat(), grid)
                }
            }
        }
        return bmp
    }

    private val bundledResFontMap: Map<String, Int> by lazy {
        mapOf(
            // English Google Fonts (40)
            "abeezee" to R.font.abeezee,
            "abril_fatface" to R.font.abril_fatface,
            "alegreya_sans_sc" to R.font.alegreya_sans_sc,
            "alfa_slab_one" to R.font.alfa_slab_one,
            "amaranth" to R.font.amaranth,
            "amaranth_bold" to R.font.amaranth,
            "anton" to R.font.anton,
            "autour_one" to R.font.autour_one,
            "bangers" to R.font.bangers,
            "bebas_neue" to R.font.bebas_neue,
            "black_ops_one" to R.font.black_ops_one,
            "boogaloo" to R.font.boogaloo,
            "caveat" to R.font.caveat,
            "cinzel" to R.font.cinzel,
            "comfortaa" to R.font.comfortaa,
            "dancing_script" to R.font.dancing_script,
            "fira_code" to R.font.fira_code,
            "fredoka" to R.font.fredoka,
            "great_vibes" to R.font.great_vibes,
            "inter" to R.font.inter,
            "mono" to R.font.jetbrains_mono,
            "jetbrains_mono" to R.font.jetbrains_mono,
            "lato" to R.font.lato,
            "lobster" to R.font.lobster,
            "merriweather" to R.font.merriweather,
            "montserrat" to R.font.montserrat,
            "nunito" to R.font.nunito,
            "open_sans" to R.font.open_sans,
            "orbitron" to R.font.orbitron,
            "oswald" to R.font.oswald,
            "pacifico" to R.font.pacifico,
            "permanent_marker" to R.font.permanent_marker,
            "playfair_display" to R.font.playfair_display,
            "jakarta" to R.font.plus_jakarta_sans,
            "plus_jakarta_sans" to R.font.plus_jakarta_sans,
            "poppins" to R.font.poppins,
            "raleway" to R.font.raleway,
            "righteous" to R.font.righteous,
            "roboto" to R.font.roboto,
            "russo_one" to R.font.russo_one,
            "sacramento" to R.font.sacramento,
            "satisfy" to R.font.satisfy,
            "grotesk" to R.font.space_grotesk,
            "space_grotesk" to R.font.space_grotesk,
            // Bangla Google Fonts (9)
            "anek_bangla" to R.font.anek_bangla,
            "atma" to R.font.atma,
            "baloo_da_2" to R.font.baloo_da_2,
            "galada" to R.font.galada,
            "hind_siliguri" to R.font.hind_siliguri,
            "mina" to R.font.mina,
            "noto_sans_bengali" to R.font.noto_sans_bengali,
            "noto_serif_bengali" to R.font.noto_serif_bengali,
            "tiro_bangla" to R.font.tiro_bangla
        )
    }

    fun builtInEnglishFonts(): List<InstalledFont> = listOf(
        // Basic (16)
        InstalledFont(id = "abeezee", displayName = "ABeeZee-Regular", category = "Basic", resFontId = R.font.abeezee),
        InstalledFont(id = "abril_fatface", displayName = "AbrilFatface-Regular", category = "Basic", resFontId = R.font.abril_fatface),
        InstalledFont(id = "alegreya_sans_sc", displayName = "AlegreyaSansSC-Regular", category = "Basic", resFontId = R.font.alegreya_sans_sc),
        InstalledFont(id = "amaranth", displayName = "Amaranth-Regular", category = "Basic", resFontId = R.font.amaranth),
        InstalledFont(id = "autour_one", displayName = "AutourOne-Regular", category = "Basic", resFontId = R.font.autour_one),
        InstalledFont(id = "boogaloo", displayName = "Boogaloo-Regular", category = "Basic", resFontId = R.font.boogaloo),
        InstalledFont(id = "comfortaa", displayName = "Comfortaa-Regular", category = "Basic", resFontId = R.font.comfortaa),
        InstalledFont(id = "fredoka", displayName = "Fredoka-Regular", category = "Basic", resFontId = R.font.fredoka),
        InstalledFont(id = "inter", displayName = "Inter-Regular", category = "Basic", resFontId = R.font.inter),
        InstalledFont(id = "lato", displayName = "Lato-Regular", category = "Basic", resFontId = R.font.lato),
        InstalledFont(id = "montserrat", displayName = "Montserrat-Regular", category = "Basic", resFontId = R.font.montserrat),
        InstalledFont(id = "nunito", displayName = "Nunito-Regular", category = "Basic", resFontId = R.font.nunito),
        InstalledFont(id = "open_sans", displayName = "OpenSans-Regular", category = "Basic", resFontId = R.font.open_sans),
        InstalledFont(id = "poppins", displayName = "Poppins-Regular", category = "Basic", resFontId = R.font.poppins),
        InstalledFont(id = "raleway", displayName = "Raleway-Regular", category = "Basic", resFontId = R.font.raleway),
        InstalledFont(id = "roboto", displayName = "Roboto-Regular", category = "Basic", resFontId = R.font.roboto),

        // Display & Poster (12)
        InstalledFont(id = "alfa_slab_one", displayName = "AlfaSlabOne-Regular", category = "Display & Poster", resFontId = R.font.alfa_slab_one),
        InstalledFont(id = "anton", displayName = "Anton-Regular", category = "Display & Poster", resFontId = R.font.anton),
        InstalledFont(id = "bangers", displayName = "Bangers-Regular", category = "Display & Poster", resFontId = R.font.bangers),
        InstalledFont(id = "bebas_neue", displayName = "BebasNeue-Regular", category = "Display & Poster", resFontId = R.font.bebas_neue),
        InstalledFont(id = "black_ops_one", displayName = "BlackOpsOne-Regular", category = "Display & Poster", resFontId = R.font.black_ops_one),
        InstalledFont(id = "cinzel", displayName = "Cinzel-Regular", category = "Display & Poster", resFontId = R.font.cinzel),
        InstalledFont(id = "merriweather", displayName = "Merriweather-Regular", category = "Display & Poster", resFontId = R.font.merriweather),
        InstalledFont(id = "orbitron", displayName = "Orbitron-Regular", category = "Display & Poster", resFontId = R.font.orbitron),
        InstalledFont(id = "oswald", displayName = "Oswald-Regular", category = "Display & Poster", resFontId = R.font.oswald),
        InstalledFont(id = "playfair_display", displayName = "PlayfairDisplay-Regular", category = "Display & Poster", resFontId = R.font.playfair_display),
        InstalledFont(id = "righteous", displayName = "Righteous-Regular", category = "Display & Poster", resFontId = R.font.righteous),
        InstalledFont(id = "russo_one", displayName = "RussoOne-Regular", category = "Display & Poster", resFontId = R.font.russo_one),

        // Handwriting & Script (8)
        InstalledFont(id = "caveat", displayName = "Caveat-Regular", category = "Handwriting & Script", resFontId = R.font.caveat),
        InstalledFont(id = "dancing_script", displayName = "DancingScript-Regular", category = "Handwriting & Script", resFontId = R.font.dancing_script),
        InstalledFont(id = "great_vibes", displayName = "GreatVibes-Regular", category = "Handwriting & Script", resFontId = R.font.great_vibes),
        InstalledFont(id = "lobster", displayName = "Lobster-Regular", category = "Handwriting & Script", resFontId = R.font.lobster),
        InstalledFont(id = "pacifico", displayName = "Pacifico-Regular", category = "Handwriting & Script", resFontId = R.font.pacifico),
        InstalledFont(id = "permanent_marker", displayName = "PermanentMarker-Regular", category = "Handwriting & Script", resFontId = R.font.permanent_marker),
        InstalledFont(id = "sacramento", displayName = "Sacramento-Regular", category = "Handwriting & Script", resFontId = R.font.sacramento),
        InstalledFont(id = "satisfy", displayName = "Satisfy-Regular", category = "Handwriting & Script", resFontId = R.font.satisfy),

        // Mono & Modern (4)
        InstalledFont(id = "fira_code", displayName = "FiraCode-Regular", category = "Mono & Modern", resFontId = R.font.fira_code),
        InstalledFont(id = "mono", displayName = "JetBrainsMono-Regular", category = "Mono & Modern", resFontId = R.font.jetbrains_mono),
        InstalledFont(id = "jakarta", displayName = "PlusJakartaSans-Regular", category = "Mono & Modern", resFontId = R.font.plus_jakarta_sans),
        InstalledFont(id = "grotesk", displayName = "SpaceGrotesk-Regular", category = "Mono & Modern", resFontId = R.font.space_grotesk)
    )

    private fun assetBanglaFont(slug: String, displayName: String): InstalledFont =
        InstalledFont(
            id = "bn_$slug",
            displayName = displayName,
            category = "Bangla (Classic & Stylish)",
            assetFontPath = "asset:fonts/bangla/$slug.ttf",
            isUserFont = false,
            formatLabel = "TTF"
        )

    fun builtInBanglaFonts(): List<InstalledFont> = listOf(
        // Bangla Google Fonts (9)
        InstalledFont(id = "anek_bangla", displayName = "Anek Bangla", category = "Bangla (Google Fonts)", resFontId = R.font.anek_bangla),
        InstalledFont(id = "atma", displayName = "Atma", category = "Bangla (Google Fonts)", resFontId = R.font.atma),
        InstalledFont(id = "baloo_da_2", displayName = "Baloo Da 2", category = "Bangla (Google Fonts)", resFontId = R.font.baloo_da_2),
        InstalledFont(id = "galada", displayName = "Galada", category = "Bangla (Google Fonts)", resFontId = R.font.galada),
        InstalledFont(id = "hind_siliguri", displayName = "Hind Siliguri", category = "Bangla (Google Fonts)", resFontId = R.font.hind_siliguri),
        InstalledFont(id = "mina", displayName = "Mina", category = "Bangla (Google Fonts)", resFontId = R.font.mina),
        InstalledFont(id = "noto_sans_bengali", displayName = "Noto Sans Bengali", category = "Bangla (Google Fonts)", resFontId = R.font.noto_sans_bengali),
        InstalledFont(id = "noto_serif_bengali", displayName = "Noto Serif Bengali", category = "Bangla (Google Fonts)", resFontId = R.font.noto_serif_bengali),
        InstalledFont(id = "tiro_bangla", displayName = "Tiro Bangla", category = "Bangla (Google Fonts)", resFontId = R.font.tiro_bangla),

        // Bangla Classic & Stylish Unicode Fonts (51)
        assetBanglaFont("adorsholipi", "AdorshoLipi"),
        assetBanglaFont("aikya", "Aikya"),
        assetBanglaFont("ajanta", "Ajanta"),
        assetBanglaFont("akaash", "Akaash"),
        assetBanglaFont("akhand", "Akhand"),
        assetBanglaFont("alankar", "Alankar"),
        assetBanglaFont("amar_bangla", "Amar Bangla"),
        assetBanglaFont("anirban", "Anirban"),
        assetBanglaFont("apona_lohit", "AponaLohit"),
        assetBanglaFont("asavari", "Asavari"),
        assetBanglaFont("ayan_poddo", "Ayan Poddo"),
        assetBanglaFont("bangla", "Bangla"),
        assetBanglaFont("banglar_venice", "Banglar Venice"),
        assetBanglaFont("bankim", "Bankim"),
        assetBanglaFont("basanti", "Basanti"),
        assetBanglaFont("bensen_handwriting", "BenSen Handwriting"),
        assetBanglaFont("bokul", "Bokul"),
        assetBanglaFont("bornomala", "Bornomala"),
        assetBanglaFont("bornopata", "Bornopata"),
        assetBanglaFont("bornoporichay", "Bornoporichay"),
        assetBanglaFont("boshonto", "Boshonto"),
        assetBanglaFont("buriganga", "Buriganga"),
        assetBanglaFont("charu_chandan", "Charu Chandan"),
        assetBanglaFont("charulata", "Charulata"),
        assetBanglaFont("charulipi", "Charulipi"),
        assetBanglaFont("ekush", "Ekush"),
        assetBanglaFont("ekushey_bangla", "Ekushey Bangla"),
        assetBanglaFont("ekushey_durga", "Ekushey Durga"),
        assetBanglaFont("ekushey_lal_sabuj", "Ekushey Lal Sabuj"),
        assetBanglaFont("ekushey_lalsalu", "Ekushey Lalsalu"),
        assetBanglaFont("ekushey_lohit", "Ekushey Lohit"),
        assetBanglaFont("ekushey_mukto", "Ekushey Mukto"),
        assetBanglaFont("ekushey_puja", "Ekushey Puja"),
        assetBanglaFont("ekushey_punarbhaba", "Ekushey Punarbhaba"),
        assetBanglaFont("ekushey_saraswatii", "Ekushey Saraswatii"),
        assetBanglaFont("ekushey_sharifa", "Ekushey Sharifa"),
        assetBanglaFont("ekushey_sumit", "Ekushey Sumit"),
        assetBanglaFont("ekushey_sumon", "Ekushey Sumon"),
        assetBanglaFont("kalpurush", "Kalpurush"),
        assetBanglaFont("likhan", "Likhan"),
        assetBanglaFont("lohit_bengali", "Lohit Bengali"),
        assetBanglaFont("mukti_narrow", "Mukti Narrow"),
        assetBanglaFont("rupali", "Rupali"),
        assetBanglaFont("sagar", "Sagar"),
        assetBanglaFont("shapla", "Shapla"),
        assetBanglaFont("shonar_bangla", "Shonar Bangla"),
        assetBanglaFont("siyam_rupali", "Siyam Rupali"),
        assetBanglaFont("solaiman_lipi", "SolaimanLipi"),
        assetBanglaFont("srijoni", "Srijoni"),
        assetBanglaFont("sundori", "Sundori"),
        assetBanglaFont("un_bangla", "UN Bangla")
    )

    fun builtInFonts(): List<InstalledFont> = builtInEnglishFonts() + builtInBanglaFonts()

    fun listAllFonts(context: Context): List<InstalledFont> {
        init(context)
        val builtIn = builtInFonts()
        val fontDir = File(context.filesDir, "fonts")
        val supportedExts = setOf("ttf", "otf", "ttc", "otc")
        val custom = fontDir.listFiles()
            ?.filter { it.isFile && it.extension.lowercase() in supportedExts }
            ?.sortedBy { it.name.lowercase() }
            ?.map { file ->
                InstalledFont(
                    id = "file:${file.absolutePath}",
                    displayName = file.nameWithoutExtension.replace("_", " "),
                    category = "My Fonts",
                    assetFontPath = file.absolutePath,
                    isUserFont = true,
                    formatLabel = file.extension.uppercase()
                )
            } ?: emptyList()
        return builtIn + custom
    }

    fun resolvePreviewTypeface(font: InstalledFont): Typeface {
        val key = font.assetFontPath ?: font.id
        return resolveTypeface(key, bold = font.boldVariant, italic = false)
    }

    fun resolveTypeface(customFontPath: String?, bold: Boolean, italic: Boolean): Typeface {
        val style = when {
            bold && italic -> Typeface.BOLD_ITALIC
            bold -> Typeface.BOLD
            italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        val effectiveStyle = if (customFontPath == "amaranth_bold" && !bold) {
            if (italic) Typeface.BOLD_ITALIC else Typeface.BOLD
        } else {
            style
        }
        val base = when {
            customFontPath.isNullOrBlank() || customFontPath == "sans" -> Typeface.SANS_SERIF
            customFontPath == "serif" -> Typeface.SERIF
            customFontPath.startsWith("asset:") -> loadAssetFont(customFontPath)
            bundledResFontMap.containsKey(customFontPath) -> {
                val resId = bundledResFontMap[customFontPath]!!
                loadResFont(resId) ?: if (customFontPath == "mono") Typeface.MONOSPACE else null
            }
            customFontPath.startsWith("bn_") -> loadAssetFont("asset:fonts/bangla/${customFontPath.removePrefix("bn_")}.ttf")
            else -> loadFileFont(customFontPath)
        } ?: Typeface.SANS_SERIF
        return Typeface.create(base, effectiveStyle)
    }

    private fun loadResFont(resId: Int): Typeface? {
        val key = "res:$resId"
        fontCache[key]?.let { return it }
        val ctx = appContext ?: return null
        val tf = runCatching { ResourcesCompat.getFont(ctx, resId) }.getOrNull() ?: return null
        fontCache[key] = tf
        return tf
    }

    private fun loadAssetFont(assetKey: String): Typeface? {
        fontCache[assetKey]?.let { return it }
        val ctx = appContext ?: return null
        val assetPath = assetKey.removePrefix("asset:")
        val tf = runCatching { Typeface.createFromAsset(ctx.assets, assetPath) }.getOrNull() ?: return null
        fontCache[assetKey] = tf
        return tf
    }

    private fun loadFileFont(path: String): Typeface? {
        fontCache[path]?.let { return it }
        val file = File(path)
        if (!file.exists()) return null
        val tf = runCatching { Typeface.createFromFile(file) }.getOrNull() ?: return null
        fontCache[path] = tf
        return tf
    }
}
