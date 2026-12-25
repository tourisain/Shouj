package com.tourisain.shouj.data

import android.content.Context
import android.text.Html
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import android.util.LruCache

enum class SearchSource { DOUBAN, IMDB, ITUNES, NETEASE, QQ }

data class SearchHit(
    val source: SearchSource,
    val sourceId: String,
    val kind: CoverKind,
    val title: String,
    val creator: String,
    val year: String,
    val imageUrl: String,
    val imageReferer: String?,
    val note: String = "",
    val genre: String = "",
    val rating: String = "",
    val summary: String = ""
)

/**
 * Public, key-free search endpoints:
 * - films: IMDb suggestion for Latin queries, Douban for Chinese queries (both merged);
 * - albums: iTunes Search;
 * - books / manga: iTunes Books plus Douban Books.
 *
 * Cover images are downloaded only after the user chooses a result. No search is
 * made at startup, and the archive itself remains local.
 */
object MediaSearch {

    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Shouj/1.0) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120 Mobile Safari/537.36"
    private const val MAX_IMAGE_BYTES = 12 * 1024 * 1024

    private val thumbnailCache = object : LruCache<String, ImageBitmap>(24 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap): Int =
            (value.width * value.height * 4) / 1024
    }

    suspend fun search(kind: CoverKind, query: String): List<SearchHit> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.isBlank()) return@withContext emptyList()
        when (kind) {
            CoverKind.FILM -> searchFilms(q)
            CoverKind.ALBUM -> searchAlbums(q)
            CoverKind.BOOK -> searchBooks(q)
        }
    }

    suspend fun downloadImage(context: Context, hit: SearchHit): File? = withContext(Dispatchers.IO) {
        val bytes = fetchImageBytes(imageCandidates(hit.imageUrl), hit.imageReferer)
            ?: return@withContext null
        runCatching {
            val file = File.createTempFile("shouj-search-", ".jpg", context.cacheDir)
            file.writeBytes(bytes)
            file
        }.getOrNull()
    }

    suspend fun loadThumbnail(hit: SearchHit, maxDimension: Int = 520): ImageBitmap? =
        withContext(Dispatchers.IO) {
            val key = "${hit.imageUrl}@$maxDimension"
            synchronized(thumbnailCache) { thumbnailCache.get(key) }?.let { return@withContext it }

            val candidates = imageCandidates(thumbnailUrl(hit.imageUrl)) + imageCandidates(hit.imageUrl)
            val bytes = fetchImageBytes(candidates.distinct(), hit.imageReferer)
                ?: return@withContext null
            val bitmap = decodeSampled(bytes, maxDimension) ?: return@withContext null
            val image = bitmap.asImageBitmap()
            synchronized(thumbnailCache) { thumbnailCache.put(key, image) }
            image
        }

    suspend fun enrich(hit: SearchHit): SearchHit = withContext(Dispatchers.IO) {
        try {
            when {
                hit.kind == CoverKind.FILM && hit.source == SearchSource.DOUBAN -> doubanFilmDetail(hit)
                hit.kind == CoverKind.FILM && hit.source == SearchSource.IMDB -> omdbFilmDetail(hit)
                hit.kind == CoverKind.BOOK && hit.source == SearchSource.DOUBAN -> doubanBookDetail(hit)
                else -> hit
            }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            hit
        }
    }

    private fun doubanFilmDetail(hit: SearchHit): SearchHit {
        val id = hit.sourceId
        val body = getText(
            "https://m.douban.com/rexxar/api/v2/movie/$id",
            "https://m.douban.com/movie/subject/$id/"
        )
        val item = JSONObject(body)
        val directors = arrayNames(item.optJSONArray("directors"))
        val genres = arrayStrings(item.optJSONArray("genres"))
        val rating = item.optJSONObject("rating")?.optDouble("value", 0.0) ?: 0.0
        return hit.copy(
            creator = directors.ifBlank { hit.creator },
            genre = genres.ifBlank { hit.genre },
            rating = ratingString(rating).ifBlank { hit.rating },
            summary = cleanText(item.optString("intro")).ifBlank { hit.summary },
            year = item.optString("year").take(4).ifBlank { hit.year }
        )
    }

    private fun doubanBookDetail(hit: SearchHit): SearchHit {
        val id = hit.sourceId
        val body = getText(
            "https://m.douban.com/rexxar/api/v2/book/$id",
            "https://m.douban.com/book/subject/$id/"
        )
        val item = JSONObject(body)
        val authors = arrayStrings(item.optJSONArray("author"))
        val rating = item.optJSONObject("rating")?.optDouble("value", 0.0) ?: 0.0
        return hit.copy(
            creator = authors.ifBlank { hit.creator },
            rating = ratingString(rating).ifBlank { hit.rating },
            summary = cleanText(item.optString("intro")).ifBlank { hit.summary }
        )
    }

    private fun omdbFilmDetail(hit: SearchHit): SearchHit {
        if (!hit.sourceId.startsWith("tt")) return hit
        val body = getText(
            "https://www.omdbapi.com/?apikey=trilogy&i=${hit.sourceId}&plot=short",
            null
        )
        val item = JSONObject(body)
        if (item.optString("Response") != "True") return hit
        return hit.copy(
            creator = item.optString("Director").takeUnless { it == "N/A" }.orEmpty().ifBlank { hit.creator },
            genre = item.optString("Genre").takeUnless { it == "N/A" }.orEmpty().ifBlank { hit.genre },
            rating = item.optString("imdbRating").takeUnless { it == "N/A" }.orEmpty().ifBlank { hit.rating },
            summary = cleanText(item.optString("Plot").takeUnless { it == "N/A" }.orEmpty()).ifBlank { hit.summary },
            year = item.optString("Year").take(4).ifBlank { hit.year }
        )
    }

    // ---------------------------------------------------------------- films

    private fun searchFilms(query: String): List<SearchHit> {
        val cjk = query.any(::isCjk)
        val douban = runCatching { doubanFilms(query, cjk) }.getOrDefault(emptyList())
        val imdb = runCatching { imdbFilms(query) }.getOrDefault(emptyList())
        return (if (cjk) merge(douban, imdb) else merge(imdb, douban)).take(10)
    }

    private fun doubanFilms(query: String, cjkQuery: Boolean): List<SearchHit> {
        val body = getText(
            "https://movie.douban.com/j/subject_suggest?q=${encode(query)}",
            "https://movie.douban.com/"
        )
        val array = JSONArray(body)
        val out = ArrayList<SearchHit>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            if (item.optString("type") != "movie") continue
            val image = doubanLargeImage(item.optString("img"))
            if (image.isBlank()) continue
            val chineseTitle = item.optString("title").trim()
            val englishTitle = item.optString("sub_title").trim()
            val title = if (cjkQuery) chineseTitle.ifBlank { englishTitle } else englishTitle.ifBlank { chineseTitle }
            if (title.isBlank()) continue
            out += SearchHit(
                source = SearchSource.DOUBAN,
                sourceId = item.optString("id"),
                kind = CoverKind.FILM,
                title = title,
                creator = "",
                year = item.optString("year").take(4),
                imageUrl = image,
                imageReferer = "https://movie.douban.com/",
                note = if (cjkQuery) englishTitle else chineseTitle
            )
        }
        return out
    }

    private fun imdbFilms(query: String): List<SearchHit> {
        val path = encode(query).replace("+", "%20")
        val body = getText("https://v3.sg.media-imdb.com/suggestion/x/$path.json", null)
        val array = JSONObject(body).optJSONArray("d") ?: return emptyList()
        val out = ArrayList<SearchHit>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val type = item.optString("q")
            if (type != "feature" && type != "tvMovie" && item.optString("qid") != "movie") continue
            val image = item.optJSONObject("i")?.optString("imageUrl").orEmpty()
            if (image.isBlank()) continue
            val title = item.optString("l").trim()
            if (title.isBlank()) continue
            out += SearchHit(
                source = SearchSource.IMDB,
                sourceId = item.optString("id"),
                kind = CoverKind.FILM,
                title = title,
                creator = "",
                year = item.optString("y").take(4),
                imageUrl = image,
                imageReferer = null,
                note = item.optString("s")
            )
        }
        return out
    }

    // --------------------------------------------------------------- albums

    private suspend fun searchAlbums(query: String): List<SearchHit> = coroutineScope {
        val cjk = query.any(::isCjk)
        val itunes = async {
            runCatching { itunesAlbums(query, "US") }.getOrDefault(emptyList())
        }
        val netease = async {
            runCatching { netEaseAlbums(query) }.getOrDefault(emptyList())
        }
        val qq = async {
            runCatching { qqAlbums(query) }.getOrDefault(emptyList())
        }
        val domestic = merge(netease.await(), qq.await())
        val worldwide = itunes.await()
        if (cjk) {
            merge(domestic, worldwide).take(12)
        } else {
            merge(worldwide, domestic).take(12)
        }
    }

    private fun netEaseAlbums(query: String): List<SearchHit> {
        val body = getText(
            "https://music.163.com/api/search/get/web?csrf_token=&s=${encode(query)}&type=10&offset=0&total=true&limit=16",
            "https://music.163.com/"
        )
        val albums = JSONObject(body)
            .optJSONObject("result")
            ?.optJSONArray("albums")
            ?: return emptyList()
        val out = ArrayList<SearchHit>()
        for (i in 0 until albums.length()) {
            val item = albums.optJSONObject(i) ?: continue
            val title = item.optString("name").trim()
            val artist = item.optJSONObject("artist")?.optString("name").orEmpty().trim()
                .ifBlank { item.optJSONArray("artists")?.optJSONObject(0)?.optString("name").orEmpty() }
            val rawImage = item.optString("picUrl").trim()
            if (title.isBlank() || rawImage.isBlank()) continue
            if (item.optInt("size", 0) == 1) continue
            val image = netEaseLargeImage(rawImage)
            out += SearchHit(
                source = SearchSource.NETEASE,
                sourceId = item.optString("idStr").ifBlank { item.optString("id") },
                kind = CoverKind.ALBUM,
                title = title,
                creator = artist,
                year = yearFromMillis(item.optLong("publishTime", 0L)),
                imageUrl = image,
                imageReferer = "https://music.163.com/",
                note = item.optString("company"),
                genre = item.optString("tags")
            )
        }
        return out
    }

    private fun qqAlbums(query: String): List<SearchHit> {
        val body = getText(
            "https://c.y.qq.com/soso/fcgi-bin/client_search_cp?w=${encode(query)}&format=json&n=16&p=1&t=8",
            "https://y.qq.com/"
        )
        val albums = JSONObject(body)
            .optJSONObject("data")
            ?.optJSONObject("album")
            ?.optJSONArray("list")
            ?: return emptyList()
        val out = ArrayList<SearchHit>()
        for (i in 0 until albums.length()) {
            val item = albums.optJSONObject(i) ?: continue
            val title = item.optString("albumName").trim()
            val artist = item.optString("singerName").trim()
            val rawImage = item.optString("albumPic").trim()
            if (title.isBlank() || rawImage.isBlank()) continue
            if (item.optInt("song_count", 0) == 1) continue
            out += SearchHit(
                source = SearchSource.QQ,
                sourceId = item.optString("albumMID").ifBlank { item.optString("albumID") },
                kind = CoverKind.ALBUM,
                title = title,
                creator = artist,
                year = item.optString("publicTime").take(4),
                imageUrl = qqLargeImage(rawImage),
                imageReferer = "https://y.qq.com/"
            )
        }
        return out
    }

    private fun itunesAlbums(query: String, country: String): List<SearchHit> {
        val body = getText(
            "https://itunes.apple.com/search?term=${encode(query)}&entity=album&limit=16&country=$country",
            null
        )
        val results = JSONObject(body).optJSONArray("results") ?: return emptyList()
        val out = ArrayList<SearchHit>()
        for (i in 0 until results.length()) {
            val item = results.optJSONObject(i) ?: continue
            if (item.optString("wrapperType") != "collection") continue
            if (item.optInt("trackCount", 0) <= 1) continue
            val title = item.optString("collectionName").trim()
            val artist = item.optString("artistName").trim()
            val art = itunesLargeArtwork(item.optString("artworkUrl100"))
            if (title.isBlank() || art.isBlank()) continue
            out += SearchHit(
                source = SearchSource.ITUNES,
                sourceId = item.optString("collectionId"),
                kind = CoverKind.ALBUM,
                title = title,
                creator = artist,
                year = item.optString("releaseDate").take(4),
                imageUrl = art,
                imageReferer = null,
                genre = item.optString("primaryGenreName")
            )
        }
        return out
    }

    // ---------------------------------------------------------------- books

    private fun searchBooks(query: String): List<SearchHit> {
        val cjk = query.any(::isCjk)
        val itunes = runCatching { itunesBooks(query) }.getOrDefault(emptyList())
        val douban = runCatching { doubanBooks(query) }.getOrDefault(emptyList())
        return (if (cjk) merge(douban, itunes) else merge(itunes, douban)).take(10)
    }

    private fun itunesBooks(query: String): List<SearchHit> {
        var hits = itunesEbooks(query, "US")
        if (hits.isEmpty()) hits = itunesEbooks(query, "GB")
        if (hits.isEmpty()) hits = itunesEbooks(query, "JP")
        if (hits.isEmpty()) hits = itunesEbooks(query, "AU")
        return hits
    }

    private fun itunesEbooks(query: String, country: String): List<SearchHit> {
        val body = getText(
            "https://itunes.apple.com/search?term=${encode(query)}&entity=ebook&limit=16&country=$country",
            null
        )
        val results = JSONObject(body).optJSONArray("results") ?: return emptyList()
        val out = ArrayList<SearchHit>()
        for (i in 0 until results.length()) {
            val item = results.optJSONObject(i) ?: continue
            val title = item.optString("trackName").trim()
            val author = item.optString("artistName").trim()
            val art = itunesLargeArtwork(item.optString("artworkUrl100"))
            if (title.isBlank() || art.isBlank()) continue
            val genres = item.optJSONArray("genres")
            val genre = if (genres != null) {
                buildList {
                    for (index in 0 until minOf(genres.length(), 2)) {
                        genres.optString(index).takeIf { it.isNotBlank() }?.let(::add)
                    }
                }.joinToString(" / ")
            } else {
                ""
            }
            val userRating = item.optDouble("averageUserRating", 0.0)
            out += SearchHit(
                source = SearchSource.ITUNES,
                sourceId = item.optString("trackId"),
                kind = CoverKind.BOOK,
                title = title,
                creator = author,
                year = item.optString("releaseDate").take(4),
                imageUrl = art,
                imageReferer = null,
                genre = genre,
                rating = ratingString(userRating),
                summary = cleanText(item.optString("description"))
            )
        }
        return out
    }

    private fun doubanBooks(query: String): List<SearchHit> {
        val body = getText(
            "https://book.douban.com/j/subject_suggest?q=${encode(query)}",
            "https://book.douban.com/"
        )
        val array = JSONArray(body)
        val out = ArrayList<SearchHit>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            if (item.optString("type") != "b") continue
            val image = doubanLargeBookImage(item.optString("pic"))
            if (image.isBlank()) continue
            val title = item.optString("title").trim()
            if (title.isBlank()) continue
            out += SearchHit(
                source = SearchSource.DOUBAN,
                sourceId = item.optString("id"),
                kind = CoverKind.BOOK,
                title = title,
                creator = item.optString("author_name").trim(),
                year = item.optString("year").take(4),
                imageUrl = image,
                imageReferer = "https://book.douban.com/"
            )
        }
        return out
    }

    // -------------------------------------------------------------- plumbing

    private fun arrayNames(array: JSONArray?): String {
        if (array == null) return ""
        return buildList {
            for (index in 0 until array.length()) {
                array.optJSONObject(index)?.optString("name")
                    ?.takeIf { it.isNotBlank() }
                    ?.let(::add)
            }
        }.joinToString(" / ")
    }

    private fun arrayStrings(array: JSONArray?): String {
        if (array == null) return ""
        return buildList {
            for (index in 0 until array.length()) {
                array.optString(index).takeIf { it.isNotBlank() }?.let(::add)
            }
        }.joinToString(" / ")
    }

    private fun ratingString(value: Double): String =
        if (value > 0.0) String.format(Locale.US, "%.1f", value) else ""

    private fun cleanText(value: String): String {
        if (value.isBlank()) return ""
        val text = runCatching {
            Html.fromHtml(value, Html.FROM_HTML_MODE_LEGACY).toString()
        }.getOrDefault(value)
        return text.replace(Regex("\\s+"), " ").trim().take(1400)
    }

    private fun netEaseLargeImage(url: String): String {
        val normalized = url.replaceFirst("http://", "https://")
        return if (normalized.contains("?")) normalized else "$normalized?param=1200y1200"
    }

    private fun qqLargeImage(url: String): String =
        url.replaceFirst("http://", "https://").replace("R180x180", "R800x800")

    private fun yearFromMillis(value: Long): String {
        if (value <= 0L) return ""
        return runCatching {
            SimpleDateFormat("yyyy", Locale.US).format(Date(value))
        }.getOrDefault("")
    }

    private fun merge(primary: List<SearchHit>, secondary: List<SearchHit>): List<SearchHit> {
        val seen = HashSet<String>()
        val out = ArrayList<SearchHit>(primary.size + secondary.size)
        for (hit in primary + secondary) {
            val key = normalize(hit.title) + "|" + hit.year.take(4)
            if (seen.add(key)) out += hit
        }
        return out
    }

    private fun normalize(value: String): String =
        value.lowercase().filter { it.isLetterOrDigit() }

    private fun isCjk(char: Char): Boolean =
        char.code in 0x3400..0x9FFF ||
            char.code in 0xF900..0xFAFF ||
            char.code in 0x3040..0x30FF ||
            char.code in 0xAC00..0xD7AF

    private fun encode(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    private fun doubanLargeImage(url: String): String {
        if (url.isBlank()) return ""
        return url.replaceFirst("http://", "https://")
            .replace("/s_ratio_poster/", "/l_ratio_poster/")
    }

    private fun doubanLargeBookImage(url: String): String {
        if (url.isBlank()) return ""
        return url.replaceFirst("http://", "https://")
            .replace("/view/subject/s/public/", "/view/subject/l/public/")
    }

    private fun itunesLargeArtwork(url: String): String {
        if (url.isBlank()) return ""
        return url.replace("100x100bb", "1200x1200bb")
    }

    private fun thumbnailUrl(url: String): String = when {
        url.contains("1200x1200bb") -> url.replace("1200x1200bb", "400x400bb")
        url.contains("/l_ratio_poster/") -> url.replace("/l_ratio_poster/", "/m_ratio_poster/")
        url.contains("param=1200y1200") -> url.replace("param=1200y1200", "param=500y500")
        url.contains("R800x800") -> url.replace("R800x800", "R500x500")
        else -> url
    }

    private fun imageCandidates(url: String): List<String> {
        val normalized = url.replaceFirst("http://", "https://")
        val values = linkedSetOf(normalized)
        if (normalized.contains("1200x1200bb")) {
            values += normalized.replace("1200x1200bb", "600x600bb")
            values += normalized.replace("1200x1200bb", "100x100bb")
        }
        if (normalized.contains("/l_ratio_poster/")) {
            values += normalized.replace("/l_ratio_poster/", "/s_ratio_poster/")
        }
        if (normalized.contains("/m_ratio_poster/")) {
            values += normalized.replace("/m_ratio_poster/", "/s_ratio_poster/")
        }
        if (normalized.contains("/view/subject/l/public/")) {
            values += normalized.replace("/view/subject/l/public/", "/view/subject/s/public/")
        }
        if (normalized.contains("param=1200y1200")) {
            values += normalized.replace("param=1200y1200", "param=500y500")
            values += normalized.substringBefore("?")
        }
        if (normalized.contains("R800x800")) {
            values += normalized.replace("R800x800", "R500x500")
            values += normalized.replace("R800x800", "R180x180")
        }
        return values.toList()
    }

    private fun getText(url: String, referer: String?): String {
        val connection = openConnection(url, referer)
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw IOException("HTTP $code")
            return connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun fetchImageBytes(candidates: List<String>, referer: String?): ByteArray? {
        for (candidate in candidates) {
            try {
                val connection = openConnection(candidate, referer)
                try {
                    val code = connection.responseCode
                    if (code !in 200..299) continue
                    connection.inputStream.use { input ->
                        val output = ByteArrayOutputStream()
                        val buffer = ByteArray(16 * 1024)
                        var total = 0
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            total += read
                            if (total > MAX_IMAGE_BYTES) break
                            output.write(buffer, 0, read)
                        }
                        if (total in 1..MAX_IMAGE_BYTES) return output.toByteArray()
                    }
                } finally {
                    connection.disconnect()
                }
            } catch (_: Exception) {
                // try the next size / source
            }
        }
        return null
    }

    private fun openConnection(url: String, referer: String?): HttpURLConnection {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.connectTimeout = 10_000
        connection.readTimeout = 15_000
        connection.instanceFollowRedirects = true
        connection.setRequestProperty("User-Agent", USER_AGENT)
        connection.setRequestProperty("Accept", "application/json,image/*,text/plain,*/*")
        connection.setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
        if (referer != null) connection.setRequestProperty("Referer", referer)
        return connection
    }

    private fun decodeSampled(bytes: ByteArray, maxDimension: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (max(bounds.outWidth / sample, bounds.outHeight / sample) > maxDimension) {
            sample *= 2
        }
        return BitmapFactory.decodeByteArray(
            bytes,
            0,
            bytes.size,
            BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
        )
    }
}
