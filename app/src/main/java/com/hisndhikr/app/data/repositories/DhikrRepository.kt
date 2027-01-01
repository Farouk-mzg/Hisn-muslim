package com.hisndhikr.app.data.repositories

import android.content.Context
import com.hisndhikr.app.data.models.Dhikr
import com.hisndhikr.app.data.models.DhikrCategory
import kotlinx.serialization.json.Json
import java.util.Calendar

class DhikrRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var cachedAdhkar: List<Dhikr>? = null

    fun getAllAdhkar(): List<Dhikr> {
        cachedAdhkar?.let { return it }
        val loaded = runCatching {
            val raw = context.assets.open("adhkar_seed.json")
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
            json.decodeFromString<List<Dhikr>>(raw)
        }.getOrElse { emptyList() }
        cachedAdhkar = loaded
        return loaded
    }

    fun getByCategories(categories: Set<DhikrCategory>): List<Dhikr> {
        val all = getAllAdhkar()
        if (categories.isEmpty()) {
            return all.filterNot { it.category.isTimeBound }
        }
        return all.filter { it.category in categories }
    }

    fun search(query: String, category: DhikrCategory? = null): List<Dhikr> {
        val q = query.trim()
        return getAllAdhkar().filter { dhikr ->
            val categoryMatch = category == null || dhikr.category == category
            val queryMatch = q.isEmpty() ||
                dhikr.text.contains(q, ignoreCase = true) ||
                dhikr.category.displayNameAr.contains(q, ignoreCase = true)
            categoryMatch && queryMatch
        }
    }

    fun getDhikrOfTheDay(): Dhikr {
        val generalPool = getAllAdhkar().filterNot { it.category.isTimeBound }
        if (generalPool.isEmpty()) {
            return Dhikr(
                id = "fallback",
                text = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
                source = "صحيح البخاري (6405) وصحيح مسلم (2691)",
                grade = "صحيح",
                category = DhikrCategory.TASBIH,
                sizeHint = com.hisndhikr.app.data.models.CardSize.SMALL
            )
        }
        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        return generalPool[dayOfYear % generalPool.size]
    }
}
