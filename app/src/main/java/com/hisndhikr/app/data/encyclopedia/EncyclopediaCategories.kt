package com.hisndhikr.app.data.encyclopedia

/**
 * Need-based grouping of the 133 encyclopedia chapters so the flat list is
 * not overwhelming: the user picks what he needs (لباس، مسجد، وضوء...) and
 * only then sees its chapters. Every chapter belongs to exactly one
 * category — enforced by EncyclopediaCategoriesTest.
 */
data class EncyclopediaCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: String,
    val chapterIds: List<String>
)

object EncyclopediaCategories {

    private fun ids(vararg numbers: Int): List<String> =
        numbers.map { "ch_%03d".format(it) }

    private fun range(from: Int, to: Int): List<String> =
        (from..to).map { "ch_%03d".format(it) }

    val all: List<EncyclopediaCategory> = listOf(
        EncyclopediaCategory(
            id = "morning_evening_sleep",
            title = "الصباح والمساء والنوم",
            subtitle = "الاستيقاظ، أذكار الصباح والمساء، النوم والرؤيا",
            icon = "🌅",
            chapterIds = ids(1, 27, 28, 29, 30, 31, 32)
        ),
        EncyclopediaCategory(
            id = "prayer_mosque",
            title = "الصلاة والمسجد والأذان",
            subtitle = "الذهاب للمسجد ودخوله والخروج منه، الأذان، أذكار الصلاة والوتر والاستخارة",
            icon = "🕌",
            chapterIds = range(12, 26) + ids(33, 34, 43)
        ),
        EncyclopediaCategory(
            id = "wudu_purity",
            title = "الوضوء والطهارة والخلاء",
            subtitle = "دخول الخلاء والخروج منه، الذكر قبل الوضوء وبعده",
            icon = "💧",
            chapterIds = range(6, 9)
        ),
        EncyclopediaCategory(
            id = "clothing",
            title = "اللباس",
            subtitle = "لبس الثوب والثوب الجديد ووضعه",
            icon = "👕",
            chapterIds = range(2, 5)
        ),
        EncyclopediaCategory(
            id = "home_family",
            title = "المنزل والأهل والزواج والأولاد",
            subtitle = "دخول المنزل والخروج منه، المولود، الزواج والأولاد",
            icon = "🏠",
            chapterIds = ids(10, 11, 48, 49, 80, 81, 82)
        ),
        EncyclopediaCategory(
            id = "food_fasting",
            title = "الطعام والشراب والصيام والضيافة",
            subtitle = "قبل الطعام وبعده، الإفطار، الضيف والصائم",
            icon = "🍽️",
            chapterIds = range(69, 77)
        ),
        EncyclopediaCategory(
            id = "travel",
            title = "السفر والركوب",
            subtitle = "الركوب، دعاء السفر، دخول البلدة، الرجوع من السفر",
            icon = "🧳",
            chapterIds = ids(96, 97, 98, 100, 101, 102, 103, 104, 105, 106)
        ),
        EncyclopediaCategory(
            id = "illness_healing",
            title = "المرض والشفاء والرقية",
            subtitle = "عيادة المريض، الوجع، العين، رؤية المبتلى",
            icon = "🤲",
            chapterIds = ids(50, 51, 52, 84, 125, 126)
        ),
        EncyclopediaCategory(
            id = "worry_fear",
            title = "الهم والحزن والكرب والخوف",
            subtitle = "الكرب، لقاء العدو والسلطان، الوسوسة، الشيطان والفزع",
            icon = "🕊️",
            chapterIds = ids(35, 36, 37, 38, 39, 40, 41, 44, 46, 47, 93, 95, 127, 129)
        ),
        EncyclopediaCategory(
            id = "istighfar_dhikr",
            title = "الاستغفار والتوبة والذكر",
            subtitle = "الاستغفار، الصلاة على النبي ﷺ، فضل التسبيح والتحميد",
            icon = "📿",
            chapterIds = ids(45, 108, 130, 131, 132, 133)
        ),
        EncyclopediaCategory(
            id = "death_funerals",
            title = "الموت والجنائز والقبور",
            subtitle = "المصيبة، تلقين المحتضر، الصلاة على الميت، التعزية وزيارة القبور",
            icon = "🌙",
            chapterIds = range(53, 61)
        ),
        EncyclopediaCategory(
            id = "nature_weather",
            title = "الطبيعة والمطر والريح",
            subtitle = "الريح والرعد، الاستسقاء والمطر، الهلال",
            icon = "🌧️",
            chapterIds = range(62, 68) + ids(111, 112)
        ),
        EncyclopediaCategory(
            id = "people_manners",
            title = "المجلس والسلام والآداب مع الناس",
            subtitle = "السلام، المجلس وكفارته، العطاس، المدح والشكر",
            icon = "🤝",
            chapterIds = ids(78, 79, 85, 86, 87, 88, 90, 94, 107, 109, 110, 113, 114, 115, 123, 124)
        ),
        EncyclopediaCategory(
            id = "money_market",
            title = "المال والمعاملات والسوق",
            subtitle = "قضاء الدين، القرض، دخول السوق",
            icon = "🪙",
            chapterIds = ids(42, 91, 92, 99)
        ),
        EncyclopediaCategory(
            id = "hajj_umrah",
            title = "الحج والعمرة",
            subtitle = "التلبية، الحجر الأسود، الصفا والمروة، عرفة ورمي الجمار",
            icon = "🕋",
            chapterIds = range(116, 122)
        ),
        EncyclopediaCategory(
            id = "miscellaneous",
            title = "أذكار متنوعة ومناسبات",
            subtitle = "الغضب، العصمة من الدجال، الذبح والنحر",
            icon = "✨",
            chapterIds = ids(83, 89, 128)
        )
    )

    fun byId(id: String): EncyclopediaCategory? = all.firstOrNull { it.id == id }

    /** Chapters of [category] in book order, resolved against [chapters]. */
    fun chaptersOf(
        category: EncyclopediaCategory,
        chapters: List<EncyclopediaChapter>
    ): List<EncyclopediaChapter> {
        val byChapterId = chapters.associateBy { it.id }
        return category.chapterIds.mapNotNull { byChapterId[it] }
    }
}
