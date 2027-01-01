package com.hisndhikr.app.data.encyclopedia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EncyclopediaCategoriesTest {

    @Test
    fun everyChapterIsInExactlyOneCategory() {
        val allIds = EncyclopediaCategories.all.flatMap { it.chapterIds }
        val expected = (1..133).map { "ch_%03d".format(it) }
        assertEquals("chapter count preserved", 133, allIds.size)
        assertEquals("no duplicates, none missing", expected.toSet(), allIds.toSet())
        assertEquals("no chapter in two categories", allIds.size, allIds.toSet().size)
    }

    @Test
    fun categoryCountIsManageable() {
        assertTrue(EncyclopediaCategories.all.size in 12..16)
        assertTrue(EncyclopediaCategories.all.all { it.chapterIds.isNotEmpty() })
        assertEquals(
            EncyclopediaCategories.all.size,
            EncyclopediaCategories.all.map { it.id }.toSet().size
        )
    }

    @Test
    fun knownChaptersSitWhereTheUserExpects() {
        fun categoryOf(chapterId: String) =
            EncyclopediaCategories.all.first { chapterId in it.chapterIds }.id

        // دخول المسجد والخروج منه داخل الصلاة والمسجد
        assertEquals("prayer_mosque", categoryOf("ch_013"))
        assertEquals("prayer_mosque", categoryOf("ch_014"))
        // قبل الوضوء وبعده داخل الوضوء
        assertEquals("wudu_purity", categoryOf("ch_008"))
        assertEquals("wudu_purity", categoryOf("ch_009"))
        // اللباس
        assertEquals("clothing", categoryOf("ch_002"))
        // الصباح والمساء والنوم
        assertEquals("morning_evening_sleep", categoryOf(EncyclopediaChapters.MORNING))
        assertEquals("morning_evening_sleep", categoryOf(EncyclopediaChapters.EVENING))
        assertEquals("morning_evening_sleep", categoryOf(EncyclopediaChapters.SLEEP))
    }

    @Test
    fun chaptersOfResolvesInCategoryOrder() {
        val chapters = (1..133).map {
            EncyclopediaChapter(id = "ch_%03d".format(it), title = "باب $it", items = emptyList())
        }
        val wudu = EncyclopediaCategories.byId("wudu_purity")!!
        assertEquals(
            listOf("ch_006", "ch_007", "ch_008", "ch_009"),
            EncyclopediaCategories.chaptersOf(wudu, chapters).map { it.id }
        )
        val total = EncyclopediaCategories.all.sumOf {
            EncyclopediaCategories.chaptersOf(it, chapters).size
        }
        assertEquals(133, total)
    }
}
