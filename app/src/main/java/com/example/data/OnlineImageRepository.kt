package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class OnlineImageResult(
    val id: String,
    val title: String,
    val thumbnailUrl: String,
    val fullImageUrl: String,
    val width: Int,
    val height: Int,
    val mime: String
)

object OnlineImageRepository {

    private const val USER_AGENT = "PixelDF/1.0.1 (Android Graphic Studio)"
    private const val MAX_IMAGE_BYTES = 15 * 1024 * 1024

    suspend fun searchOnlineImages(query: String): Result<List<OnlineImageResult>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanQuery = query.trim().ifBlank { "abstract vector background" }
                val encoded = URLEncoder.encode(cleanQuery, "UTF-8")
                val endpoint = "https://commons.wikimedia.org/w/api.php" +
                    "?action=query" +
                    "&generator=search" +
                    "&gsrnamespace=6" +
                    "&gsrsearch=$encoded" +
                    "&gsrlimit=20" +
                    "&prop=imageinfo" +
                    "&iiprop=url|mime|size" +
                    "&iiurlwidth=640" +
                    "&format=json" +
                    "&origin=*"

                val body = fetchString(endpoint)
                val root = JSONObject(body)
                val pages = root.optJSONObject("query")?.optJSONObject("pages")
                    ?: return@runCatching emptyList()

                val results = mutableListOf<OnlineImageResult>()
                val keys = pages.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val page = pages.optJSONObject(key) ?: continue
                    val infoArr = page.optJSONArray("imageinfo") ?: continue
                    if (infoArr.length() == 0) continue
                    val info = infoArr.optJSONObject(0) ?: continue
                    val mime = info.optString("mime", "").lowercase()
                    if (mime !in setOf("image/jpeg", "image/jpg", "image/png", "image/webp")) continue

                    val fullUrl = info.optString("url", "")
                    if (fullUrl.isBlank()) continue
                    val thumbUrl = info.optString("thumburl", fullUrl).ifBlank { fullUrl }
                    val rawTitle = page.optString("title", "Image")
                        .removePrefix("File:")
                        .substringBeforeLast('.')
                        .replace('_', ' ')
                        .ifBlank { "Online Image" }

                    results.add(
                        OnlineImageResult(
                            id = key,
                            title = rawTitle,
                            thumbnailUrl = thumbUrl,
                            fullImageUrl = fullUrl,
                            width = info.optInt("width", 800),
                            height = info.optInt("height", 800),
                            mime = mime
                        )
                    )
                }
                results
            }
        }

    suspend fun downloadImageBytes(urlString: String): Result<ByteArray> =
        withContext(Dispatchers.IO) {
            runCatching {
                val trimmed = urlString.trim()
                require(trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
                    "URL must start with http:// or https://"
                }
                fetchBytesWithRedirects(trimmed, maxRedirects = 4)
            }
        }

    private fun fetchString(urlString: String): String {
        val bytes = fetchBytesWithRedirects(urlString, maxRedirects = 3)
        return bytes.toString(Charsets.UTF_8)
    }

    private fun fetchBytesWithRedirects(urlString: String, maxRedirects: Int): ByteArray {
        var currentUrl = urlString
        var redirects = 0
        while (true) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12_000
                readTimeout = 18_000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json,image/*,*/*")
            }
            try {
                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location")
                        ?: throw IllegalStateException("Redirect missing location")
                    if (redirects >= maxRedirects) {
                        throw IllegalStateException("Too many redirects")
                    }
                    redirects++
                    currentUrl = URL(URL(currentUrl), location).toString()
                    continue
                }
                if (code !in 200..299) {
                    throw IllegalStateException("Server returned HTTP $code")
                }
                val out = ByteArrayOutputStream()
                conn.inputStream.use { input ->
                    val buf = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_IMAGE_BYTES) {
                            throw IllegalStateException("Image exceeds 15 MB limit")
                        }
                        out.write(buf, 0, read)
                    }
                }
                return out.toByteArray()
            } finally {
                conn.disconnect()
            }
        }
    }
}
