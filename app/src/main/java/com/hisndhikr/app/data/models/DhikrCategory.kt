package com.hisndhikr.app.data.models

import kotlinx.serialization.Serializable

@Serializable
enum class DhikrCategory(val displayNameAr: String, val isTimeBound: Boolean = false) {
    GENERAL("أذكار عامة"),
    TASBIH("التسبيح"),
    TAHMID("التحميد"),
    TAKBIR("التكبير"),
    ISTIGHFAR("الاستغفار والتوبة"),
    HAWQLA("الحوقلة"),
    QURANIC_DUA("الآيات والأدعية القرآنية"),
    PROPHETIC_DUA("الأدعية النبوية"),
    PROTECTION("الحفظ والتحصين"),
    ANXIETY_DISTRESS("الهم والحزن والكرب"),
    ILLNESS_HEALING("المرض والشفاء"),
    MORNING("أذكار الصباح", isTimeBound = true),
    EVENING("أذكار المساء", isTimeBound = true),
    AFTER_PRAYER("أذكار بعد الصلاة", isTimeBound = true),
    SLEEP_WAKING("النوم والاستيقاظ", isTimeBound = true),
    WUDU("الوضوء"),
    BATHROOM("دخول الخلاء والخروج منه"),
    MOSQUE("المسجد"),
    ADHAN("الأذان"),
    PRAYER("أدعية الصلاة"),
    RUKU("الركوع"),
    SUJUD("السجود"),
    HOME("دخول المنزل"),
    LEAVING_HOME("الخروج من المنزل"),
    TRAVEL("السفر"),
    FOOD_DRINK("الطعام والشراب"),
    CLOTHING("اللباس")
}

@Serializable
enum class CardSize(val displayNameAr: String, val widthDp: Int) {
    SMALL("صغير", 156),
    MEDIUM("متوسط", 184),
    LARGE("كبير", 216)
}

enum class OverlayColorTheme(val displayNameAr: String) {
    IVORY("عاجي وذهبي"),
    NAVY("كحلي ملكي")
}

enum class DhikrFont(val displayNameAr: String, val lineHeightFactor: Float) {
    AMIRI("أميري", 1.62f),
    NASKH("نسخ", 1.65f),
    TAJAWAL("تجوال", 1.45f)
}

enum class CardShape(val displayNameAr: String) {
    BANNER("الشريط"),
    MIHRAB("المحراب"),
    ANDALUSI("الأندلسي"),
    FLOWING("الانسيابي")
}

enum class SelectionOrder(val displayNameAr: String) {
    SEQUENTIAL("متسلسل"),
    RANDOM("عشوائي")
}
