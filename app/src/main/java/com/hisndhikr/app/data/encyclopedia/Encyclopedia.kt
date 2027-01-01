package com.hisndhikr.app.data.encyclopedia

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Full Hisn al-Muslim encyclopedia dataset (133 chapters, 287 items).
 *
 * Arabic text, chapter titles and per-item references come from the
 * my-prayers/muslim-data-flutter prepopulated database (Apache-2.0);
 * repeat-count metadata comes from the OpenDua dataset (CC BY 4.0).
 * See assets/licenses/LICENSE-dataset.txt for the full attribution.
 */
@Serializable
data class EncyclopediaData(
    val source: String = "",
    val license: String = "",
    val chapters: List<EncyclopediaChapter> = emptyList()
)

@Serializable
data class EncyclopediaChapter(
    val id: String,
    val title: String,
    val items: List<EncyclopediaItem>
)

@Serializable
data class EncyclopediaItem(
    val id: String,
    val text: String,
    val repeat: Int = 1,
    val source: String = "",
    val repeatNote: String? = null
)

/** Well-known chapter ids used by the timed floating-card groups. */
object EncyclopediaChapters {
    const val MORNING = "ch_027"
    const val EVENING = "ch_028"
    const val SLEEP = "ch_029"
    const val AFTER_PRAYER = "ch_025"
}

class EncyclopediaRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var cached: EncyclopediaData? = null

    fun load(): EncyclopediaData {
        cached?.let { return it }
        val loaded = runCatching {
            val raw = context.assets.open("hisn_encyclopedia.json")
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
            json.decodeFromString<EncyclopediaData>(raw)
        }.getOrElse { EncyclopediaData() }
        cached = loaded
        return loaded
    }

    fun chapter(id: String): EncyclopediaChapter? =
        load().chapters.firstOrNull { it.id == id }

    fun search(query: String): List<EncyclopediaSearchHit> =
        EncyclopediaSearch.search(load().chapters, query)
}

data class EncyclopediaSearchHit(
    val chapter: EncyclopediaChapter,
    val item: EncyclopediaItem?
)

/**
 * Arabic-insensitive search: diacritics, tatweel and hamza/ya/ta-marbuta
 * variants are folded away so a plain query matches vocalized text.
 */
object EncyclopediaSearch {

    private val diacritics = Regex("[\\u064B-\\u065F\\u0670\\u0640]")

    fun normalize(text: String): String {
        val stripped = diacritics.replace(text, "")
        return buildString(stripped.length) {
            for (ch in stripped) {
                append(
                    when (ch) {
                        'أ', 'إ', 'آ', 'ٱ' -> 'ا'
                        'ؤ' -> 'و'
                        'ئ', 'ى' -> 'ي'
                        'ة' -> 'ه'
                        else -> ch
                    }
                )
            }
        }.trim()
    }

    /**
     * Chapter-title matches come first (item = null, meaning "open chapter"),
     * then individual item matches. Empty query returns no hits.
     */
    fun search(
        chapters: List<EncyclopediaChapter>,
        query: String,
        limit: Int = 100
    ): List<EncyclopediaSearchHit> {
        val q = normalize(query)
        if (q.isEmpty()) return emptyList()
        val hits = mutableListOf<EncyclopediaSearchHit>()
        for (chapter in chapters) {
            if (normalize(chapter.title).contains(q)) {
                hits += EncyclopediaSearchHit(chapter, null)
            }
        }
        for (chapter in chapters) {
            for (item in chapter.items) {
                if (normalize(item.text).contains(q)) {
                    hits += EncyclopediaSearchHit(chapter, item)
                    if (hits.size >= limit) return hits
                }
            }
        }
        return hits.take(limit)
    }
}
