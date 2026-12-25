package com.tourisain.shouj.data

import android.content.Context
import java.io.File

/**
 * A curated first-run selection: five world-famous film posters, five albums and
 * five book / manga covers. Assets are copied into private storage once, then
 * treated exactly like items the user added themselves.
 *
 * Seeding is idempotent and keyed by stable ids, so an interrupted first run can
 * safely retry. After the first successful seed the marker is set, which means
 * defaults never come back after the user removes them.
 */
object DefaultCollection {

    private const val PREFS = "shouj.preferences"
    private const val SEEDED_KEY = "defaults_seeded_v1"

    private data class Seed(
        val id: String,
        val kind: CoverKind,
        val title: String,
        val creator: String,
        val year: String,
        val asset: String
    )

    private val seeds = listOf(
        Seed("default-film-shawshank", CoverKind.FILM, "The Shawshank Redemption", "Frank Darabont", "1994", "default_film_shawshank.jpg"),
        Seed("default-album-thriller", CoverKind.ALBUM, "Thriller", "Michael Jackson", "1982", "default_album_thriller.jpg"),
        Seed("default-book-little-prince", CoverKind.BOOK, "The Little Prince", "Antoine de Saint-Exupéry", "1943", "default_book_little_prince.jpg"),
        Seed("default-film-godfather", CoverKind.FILM, "The Godfather", "Francis Ford Coppola", "1972", "default_film_godfather.jpg"),
        Seed("default-album-dark-side", CoverKind.ALBUM, "The Dark Side of the Moon", "Pink Floyd", "1973", "default_album_dark_side.jpg"),
        Seed("default-book-gatsby", CoverKind.BOOK, "The Great Gatsby", "F. Scott Fitzgerald", "1925", "default_book_great_gatsby.jpg"),
        Seed("default-film-inception", CoverKind.FILM, "Inception", "Christopher Nolan", "2010", "default_film_inception.jpg"),
        Seed("default-album-abbey-road", CoverKind.ALBUM, "Abbey Road", "The Beatles", "1969", "default_album_abbey_road.jpg"),
        Seed("default-book-harry-potter", CoverKind.BOOK, "Harry Potter and the Philosopher's Stone", "J.K. Rowling", "1997", "default_book_harry_potter.jpg"),
        Seed("default-film-pulp-fiction", CoverKind.FILM, "Pulp Fiction", "Quentin Tarantino", "1994", "default_film_pulp_fiction.jpg"),
        Seed("default-album-nevermind", CoverKind.ALBUM, "Nevermind", "Nirvana", "1991", "default_album_nevermind.jpg"),
        Seed("default-book-one-piece", CoverKind.BOOK, "One Piece, Vol. 1", "Eiichiro Oda", "1997", "default_book_one_piece.jpg"),
        Seed("default-film-spirited-away", CoverKind.FILM, "Spirited Away", "Hayao Miyazaki", "2001", "default_film_spirited_away.jpg"),
        Seed("default-album-kind-of-blue", CoverKind.ALBUM, "Kind of Blue", "Miles Davis", "1959", "default_album_kind_of_blue.jpg"),
        Seed("default-book-berserk", CoverKind.BOOK, "Berserk, Vol. 1", "Kentaro Miura", "1989", "default_book_berserk.jpg")
    )

    fun seedIfNeeded(context: Context, store: CollectionStore, existing: List<Cover>): List<Cover> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(SEEDED_KEY, false)) return existing

        val existingIds = existing.mapTo(HashSet<String>()) { it.id }
        val now = System.currentTimeMillis()
        val added = ArrayList<Cover>(seeds.size)
        var failed = false

        seeds.forEachIndexed { index, seed ->
            if (seed.id in existingIds) return@forEachIndexed
            val target = File(store.coversDirectory, seed.asset)
            if (!target.isFile || target.length() == 0L) {
                val copied = runCatching {
                    context.assets.open("defaults/${seed.asset}").use { input ->
                        target.outputStream().use { output -> input.copyTo(output) }
                    }
                    target.length() > 0L
                }.getOrDefault(false)
                if (!copied) {
                    target.delete()
                    failed = true
                    return@forEachIndexed
                }
            }
            added += Cover(
                id = seed.id,
                kind = seed.kind,
                title = seed.title,
                creator = seed.creator,
                year = seed.year,
                imagePath = target.absolutePath,
                addedAt = now - index * 1_000L
            )
        }

        if (added.isEmpty()) {
            if (!failed) prefs.edit().putBoolean(SEEDED_KEY, true).apply()
            return existing
        }

        val merged = (existing + added).sortedByDescending { it.addedAt }
        val saved = runCatching { store.save(merged) }.isSuccess
        if (saved && !failed) {
            prefs.edit().putBoolean(SEEDED_KEY, true).apply()
        }
        return if (saved) merged else existing
    }
}
