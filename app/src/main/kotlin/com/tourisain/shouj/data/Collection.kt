package com.tourisain.shouj.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

enum class CoverKind(
    val label: String,
    val english: String,
    val creatorLabel: String,
    val aspect: Float
) {
    FILM("电影", "FILM", "导演", 2f / 3f),
    BOOK("书籍", "BOOK", "作者", 2f / 3f),
    ALBUM("音乐", "MUSIC", "音乐人", 1f)
}

enum class CollectionFilter(val label: String, val kind: CoverKind?) {
    ALL("全部", null),
    FILM("电影", CoverKind.FILM),
    BOOK("书籍", CoverKind.BOOK),
    ALBUM("音乐", CoverKind.ALBUM)
}

data class Cover(
    val id: String = UUID.randomUUID().toString(),
    val kind: CoverKind,
    val title: String,
    val creator: String = "",
    val year: String = "",
    val genre: String = "",
    val rating: String = "",
    val summary: String = "",
    val imagePath: String,
    val addedAt: Long = System.currentTimeMillis()
) {
    val displayCreator: String
        get() = creator.trim().ifEmpty { "—" }

    val displayYear: String
        get() = year.trim().ifEmpty { "—" }
}

/**
 * A small, local-only archive. Covers live as files in the app's private storage;
 * the index is a single atomic JSON document. The archive itself is local; the
 * network is used only when the user searches for something new.
 */
class CollectionStore(context: Context) {

    private val appContext = context.applicationContext
    private val indexFile = File(appContext.filesDir, "collection.json")
    private val coversDir = File(appContext.filesDir, "covers").apply { mkdirs() }

    val coversDirectory: File get() = coversDir

    @Synchronized
    fun load(): List<Cover> {
        if (!indexFile.exists()) return emptyList()
        return runCatching {
            val array = JSONArray(indexFile.readText())
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val imagePath = item.optString("imagePath")
                    if (imagePath.isBlank() || !File(imagePath).exists()) continue
                    val kind = runCatching {
                        CoverKind.valueOf(item.optString("kind"))
                    }.getOrDefault(CoverKind.FILM)
                    add(
                        Cover(
                            id = item.optString("id").ifBlank { UUID.randomUUID().toString() },
                            kind = kind,
                            title = item.optString("title").ifBlank { "Untitled" },
                            creator = item.optString("creator"),
                            year = item.optString("year"),
                            genre = item.optString("genre"),
                            rating = item.optString("rating"),
                            summary = item.optString("summary"),
                            imagePath = imagePath,
                            addedAt = item.optLong("addedAt", 0L)
                        )
                    )
                }
            }.sortedByDescending { it.addedAt }
        }.getOrDefault(emptyList())
    }

    @Synchronized
    fun save(covers: List<Cover>) {
        val array = JSONArray()
        covers.forEach { cover ->
            array.put(
                JSONObject()
                    .put("id", cover.id)
                    .put("kind", cover.kind.name)
                    .put("title", cover.title)
                    .put("creator", cover.creator)
                    .put("year", cover.year)
                    .put("genre", cover.genre)
                    .put("rating", cover.rating)
                    .put("summary", cover.summary)
                    .put("imagePath", cover.imagePath)
                    .put("addedAt", cover.addedAt)
            )
        }
        val temp = File(appContext.filesDir, "collection.json.tmp")
        temp.writeText(array.toString())
        if (!temp.renameTo(indexFile)) {
            temp.copyTo(indexFile, overwrite = true)
            temp.delete()
        }
    }

    fun deleteImage(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val file = File(path).canonicalFile
            if (file.parentFile == coversDir.canonicalFile) file.delete()
        }
    }

    fun clearAll() {
        coversDir.listFiles()?.forEach { it.delete() }
        indexFile.delete()
    }
}
