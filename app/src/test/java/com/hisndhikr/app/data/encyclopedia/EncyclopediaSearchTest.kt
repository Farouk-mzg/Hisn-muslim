package com.hisndhikr.app.data.encyclopedia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EncyclopediaSearchTest {

    private val chapters = listOf(
        EncyclopediaChapter(
            id = "ch_027",
            title = "أَذْكَارُ الصَّبَاحِ",
            items = listOf(
                EncyclopediaItem(
                    id = "ch_027_05",
                    text = "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ",
                    repeat = 1,
                    source = "مسلم"
                ),
                EncyclopediaItem(
                    id = "ch_027_17",
                    text = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
                    repeat = 100,
                    source = "مسلم"
                )
            )
        ),
        EncyclopediaChapter(
            id = "ch_013",
            title = "دُعَاءُ دُخُولِ الْمَسْجِدِ",
            items = listOf(
                EncyclopediaItem(
                    id = "ch_013_01",
                    text = "اللَّهُمَّ افْتَحْ لِي أَبْوَابَ رَحْمَتِكَ",
                    repeat = 1,
                    source = "مسلم"
                )
            )
        )
    )

    @Test
    fun normalizeStripsDiacriticsAndFoldsHamza() {
        assertEquals("اصبحنا واصبح الملك لله", EncyclopediaSearch.normalize("أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ"))
        assertEquals("الاذكار", EncyclopediaSearch.normalize("الأَذْكَارُ"))
    }

    @Test
    fun normalizeFoldsTaMarbutaAndAlefMaqsura() {
        assertEquals("رحمه", EncyclopediaSearch.normalize("رَحْمَة"))
        assertEquals("علي", EncyclopediaSearch.normalize("عَلَىٰ"))
    }

    @Test
    fun searchMatchesVocalizedTextWithPlainQuery() {
        val hits = EncyclopediaSearch.search(chapters, "سبحان الله")
        assertEquals(1, hits.size)
        assertEquals("ch_027_17", hits.single().item?.id)
    }

    @Test
    fun searchReturnsChapterTitleHitsFirst() {
        val hits = EncyclopediaSearch.search(chapters, "المسجد")
        assertTrue(hits.isNotEmpty())
        assertEquals("ch_013", hits.first().chapter.id)
        assertEquals(null, hits.first().item)
    }

    @Test
    fun emptyQueryReturnsNoHits() {
        assertTrue(EncyclopediaSearch.search(chapters, "  ").isEmpty())
    }

    @Test
    fun searchRespectsLimit() {
        val many = (1..50).map { i ->
            EncyclopediaChapter(
                id = "c$i",
                title = "باب $i",
                items = listOf(EncyclopediaItem(id = "c${i}_1", text = "اللَّهُمَّ إِنِّي أَسْأَلُكَ"))
            )
        }
        assertEquals(10, EncyclopediaSearch.search(many, "اللهم", limit = 10).size)
    }
}
