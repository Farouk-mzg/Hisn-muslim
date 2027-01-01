package com.hisndhikr.app.data.yawmiyati

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/**
 * Yawmiyati (يومياتي) daily self-accounting, ported faithfully from the
 * original WebView app: same items, same yes/no answers, same feedback
 * pools of verses/hadith/duas, same statistics formula.
 *
 * Merge changes vs the original:
 *  - lunch + dinner are ONE item (`food`, «فطرت وتعشيت»);
 *  - custom items get a generic feedback card (reusing existing pool texts);
 *  - streaks and masbaha daily totals are added to statistics;
 *  - old yawmiyati backups ({data, custom}) import with the meals mapping.
 */

@Serializable
data class YawmiyatiCustomItem(
    val k: String,
    val name: String,
    val archived: Boolean = false
)

data class YawmiyatiItem(
    val key: String,
    val name: String,
    val isPrayer: Boolean = false,
    val excludedFromScore: Boolean = false,
    val isKey: Boolean = false
)

data class YawmiyatiSection(
    val id: String,
    val title: String,
    val icon: String,
    val items: List<YawmiyatiItem>
)

object YawmiyatiCatalog {
    val prayers = listOf(
        YawmiyatiItem("fajr", "الفجر", isPrayer = true),
        YawmiyatiItem("dhuhr", "الظهر", isPrayer = true),
        YawmiyatiItem("asr", "العصر", isPrayer = true),
        YawmiyatiItem("maghrib", "المغرب", isPrayer = true),
        YawmiyatiItem("isha", "العشاء", isPrayer = true)
    )

    val builtInSections = listOf(
        YawmiyatiSection(
            "worship", "العبادات", "🕌",
            prayers + listOf(
                YawmiyatiItem("wird", "قريت وردك اليوم (حزبين)؟"),
                YawmiyatiItem("adhkar", "قلت أذكارك اليوم؟")
            )
        ),
        YawmiyatiSection(
            "health", "الصحة", "💚",
            listOf(YawmiyatiItem("health", "صحتي بخير"))
        ),
        YawmiyatiSection(
            "nutrition", "التغذية", "🍽️",
            listOf(YawmiyatiItem("food", "فطرت وتعشيت"))
        ),
        YawmiyatiSection(
            "family", "العائلة", "🤲",
            listOf(YawmiyatiItem("parents", "سقسيت على والديا اليوم؟"))
        ),
        YawmiyatiSection(
            "habits", "العادات اليومية", "🌿",
            listOf(
                YawmiyatiItem("teeth", "غسلت سناني"),
                YawmiyatiItem("sport", "مارست الرياضة"),
                YawmiyatiItem("jihad", "مجاهدة النفس اليوم؟", isKey = true),
                YawmiyatiItem("city", "خرجت اليوم إلى المدينة؟", excludedFromScore = true)
            )
        )
    )

    fun sections(customItems: List<YawmiyatiCustomItem>): List<YawmiyatiSection> {
        val active = customItems.filter { !it.archived }
        if (active.isEmpty()) return builtInSections
        return builtInSections + YawmiyatiSection(
            "custom", "إضافاتي", "✨",
            active.map { YawmiyatiItem(it.k, it.name) }
        )
    }

    fun allItems(customItems: List<YawmiyatiCustomItem>): List<YawmiyatiItem> =
        sections(customItems).flatMap { it.items }
}

@Serializable
data class FeedbackEntry(
    val type: String,
    val text: String,
    val src: String = ""
)

enum class FeedbackVariant { OK, WARN, LATE, NEUTRAL }

data class FeedbackCard(
    val variant: FeedbackVariant,
    val entries: List<FeedbackEntry>
)

/** All days: "yyyy-MM-dd" -> (itemKey -> "y"|"n"|"on"|"late", "<prayer>_at" -> "HH:MM"). */
typealias YawmiyatiDays = Map<String, Map<String, String>>

object YawmiyatiLogic {

    private val dateFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun dateKey(date: LocalDate): String = date.format(dateFormatter)

    private fun points(value: String?): Double? = when (value) {
        "y", "on" -> 1.0
        "late" -> 0.5
        "n" -> 0.0
        else -> null
    }

    /** Score % over answered, scored items; null when nothing answered. */
    fun score(day: Map<String, String>, items: List<YawmiyatiItem>): Int? {
        var pts = 0.0
        var total = 0
        for (item in items) {
            if (item.excludedFromScore) continue
            val p = points(day[item.key]) ?: continue
            pts += p
            total++
        }
        return if (total == 0) null else (pts / total * 100).roundToInt()
    }

    fun answeredCount(day: Map<String, String>, items: List<YawmiyatiItem>): Int =
        items.count { points(day[it.key]) != null }

    fun progress(day: Map<String, String>, items: List<YawmiyatiItem>): Pair<Int, Int> =
        answeredCount(day, items) to items.size

    /** Pooled score of [items] over the [days] dates ending at [end] inclusive. */
    fun spanScore(
        allDays: YawmiyatiDays,
        items: List<YawmiyatiItem>,
        end: LocalDate,
        days: Int
    ): Int? {
        var pts = 0.0
        var total = 0
        for (offset in 0 until days) {
            val day = allDays[dateKey(end.minusDays(offset.toLong()))] ?: continue
            for (item in items) {
                if (item.excludedFromScore) continue
                val p = points(day[item.key]) ?: continue
                pts += p
                total++
            }
        }
        return if (total == 0) null else (pts / total * 100).roundToInt()
    }

    data class WeekSummary(
        val strengths: List<Pair<YawmiyatiItem, Int>>,
        val weak: List<Pair<YawmiyatiItem, Int>>
    )

    fun weekSummary(
        allDays: YawmiyatiDays,
        items: List<YawmiyatiItem>,
        today: LocalDate
    ): WeekSummary {
        val scored = items.filter { !it.excludedFromScore }
            .mapNotNull { item ->
                spanScore(allDays, listOf(item), today, 7)?.let { item to it }
            }
            .sortedByDescending { it.second }
        return WeekSummary(
            strengths = scored.filter { it.second >= 70 }.take(3),
            weak = scored.filter { it.second < 70 }.sortedBy { it.second }.take(3)
        )
    }

    data class PrayerCounts(val on: Int, val late: Int, val missed: Int)

    fun prayerCounts(
        allDays: YawmiyatiDays,
        prayerKey: String,
        today: LocalDate,
        days: Int = 7
    ): PrayerCounts {
        var on = 0
        var late = 0
        var missed = 0
        for (offset in 0 until days) {
            when (allDays[dateKey(today.minusDays(offset.toLong()))]?.get(prayerKey)) {
                "on" -> on++
                "late" -> late++
                "n" -> missed++
            }
        }
        return PrayerCounts(on, late, missed)
    }

    data class MonthItemStat(
        val item: YawmiyatiItem,
        val pct: Int?,
        val good: Int,
        val answered: Int,
        val late: Int
    )

    fun monthStats(
        allDays: YawmiyatiDays,
        items: List<YawmiyatiItem>,
        month: YearMonth,
        today: LocalDate
    ): List<MonthItemStat> {
        val lastDay = minOf(month.atEndOfMonth(), today)
        if (lastDay.isBefore(month.atDay(1))) {
            return items.map { MonthItemStat(it, null, 0, 0, 0) }
        }
        return items.map { item ->
            var good = 0
            var late = 0
            var answered = 0
            var date = month.atDay(1)
            while (!date.isAfter(lastDay)) {
                when (allDays[dateKey(date)]?.get(item.key)) {
                    "y", "on" -> { good++; answered++ }
                    "late" -> { late++; answered++ }
                    "n" -> answered++
                }
                date = date.plusDays(1)
            }
            val pct = if (answered == 0) null
            else ((good + 0.5 * late) / answered * 100).roundToInt()
            MonthItemStat(item, pct, good, answered, late)
        }
    }

    /**
     * Current streak: consecutive days ending today (or yesterday, if today
     * is not answered yet) with at least one answered scored item and a
     * score of 50% or more. New in the merge; the original had no streaks.
     */
    fun streak(
        allDays: YawmiyatiDays,
        items: List<YawmiyatiItem>,
        today: LocalDate
    ): Int {
        fun qualifies(date: LocalDate): Boolean {
            val day = allDays[dateKey(date)] ?: return false
            val s = score(day, items) ?: return false
            return s >= 50
        }
        var date = if (qualifies(today)) today else today.minusDays(1)
        var count = 0
        while (qualifies(date)) {
            count++
            date = date.minusDays(1)
        }
        return count
    }

    // --- Feedback -------------------------------------------------------

    /**
     * Whole-pool feedback card for a yes/no answer, as in the original.
     * Custom items reuse existing pool texts (gratitude/guidance).
     */
    fun itemFeedback(
        pools: Map<String, List<FeedbackEntry>>,
        itemKey: String,
        value: String
    ): FeedbackCard? {
        if (value != "y" && value != "n") return null
        val poolKey = "feedback.${itemKey}_$value"
        val entries = pools[poolKey] ?: when (value) {
            "y" -> pools["duas.gratitude"]?.takeLast(1)
            else -> pools["duas.guidance"]?.take(1)
        } ?: return null
        val variant = when {
            value == "y" -> FeedbackVariant.OK
            itemKey == "jihad" -> FeedbackVariant.WARN
            else -> FeedbackVariant.NEUTRAL
        }
        return FeedbackCard(variant, entries)
    }

    /** Deterministic daily rotation, same formula as the original pickFrom. */
    fun pickFrom(
        list: List<FeedbackEntry>,
        seedKey: String,
        date: LocalDate,
        count: Int = 2
    ): List<FeedbackEntry> {
        if (list.isEmpty()) return emptyList()
        val dayNum = date.toEpochDay()
        val offset = seedKey.sumOf { it.code }
        return (0 until minOf(count, list.size)).map { i ->
            list[((dayNum + offset + i) % list.size).toInt()]
        }
    }

    /** Grouped prayer feedback cards (on / late / missed), as the original. */
    fun prayerFeedback(
        pools: Map<String, List<FeedbackEntry>>,
        day: Map<String, String>,
        date: LocalDate
    ): List<FeedbackCard> {
        fun names(status: String) = YawmiyatiCatalog.prayers
            .filter { day[it.key] == status }
            .joinToString("، ") { it.name }
        val cards = mutableListOf<FeedbackCard>()
        if (YawmiyatiCatalog.prayers.any { day[it.key] == "on" }) {
            cards += FeedbackCard(
                FeedbackVariant.OK,
                listOf(
                    FeedbackEntry(
                        "tip",
                        "صلوات في وقتها: ${names("on")} — الحمد لله اللي وفقني، ربي يتقبل مني ويثبتني.",
                        "تذكير"
                    )
                ) + pickFrom(pools["feedback.pr_on"].orEmpty(), "pr_on", date) +
                    listOfNotNull(pools["duas.prayer"]?.getOrNull(0))
            )
        }
        if (YawmiyatiCatalog.prayers.any { day[it.key] == "late" }) {
            cards += FeedbackCard(
                FeedbackVariant.LATE,
                listOf(
                    FeedbackEntry(
                        "tip",
                        "صلوات متأخرة: ${names("late")} — ما تلهاش على صلاتك مهما كان شغلك.",
                        "تذكير"
                    )
                ) + pickFrom(pools["feedback.pr_late"].orEmpty(), "pr_late", date) +
                    listOfNotNull(pools["duas.prayer"]?.getOrNull(1))
            )
        }
        if (YawmiyatiCatalog.prayers.any { day[it.key] == "n" }) {
            cards += FeedbackCard(
                FeedbackVariant.WARN,
                listOf(
                    FeedbackEntry(
                        "tip",
                        "صلوات ما صليتهاش: ${names("n")} — انتبه! ما تلهاش على صلاتك، ارجع لربي وتب إليه.",
                        "تذكير"
                    )
                ) + pickFrom(pools["feedback.pr_n"].orEmpty(), "pr_n", date) +
                    listOfNotNull(
                        pools["hope"]?.getOrNull(0),
                        pools["duas.prayer"]?.getOrNull(0)
                    )
            )
        }
        return cards
    }

    /** Combined health + food gratitude card, as the original. */
    fun healthFoodFeedback(
        pools: Map<String, List<FeedbackEntry>>,
        day: Map<String, String>
    ): FeedbackCard? {
        val health = day["health"] ?: return null
        val food = day["food"] ?: return null
        return if (health == "y" && food == "y") {
            FeedbackCard(
                FeedbackVariant.OK,
                listOf(
                    FeedbackEntry(
                        "tip",
                        "الحمد لله الذي بنعمته تتم الصالحات! صحة وطعام وعافية.",
                        "شكر النعمة"
                    )
                ) + pools["duas.gratitude"].orEmpty()
            )
        } else {
            FeedbackCard(
                FeedbackVariant.NEUTRAL,
                listOf(
                    FeedbackEntry("tip", "الحمد لله على كل حال. تهلا في روحك وصحتك.", "تذكير")
                )
            )
        }
    }

    /** Offline dua composed from the day's answers (smartDua in the original). */
    fun smartDua(day: Map<String, String>): FeedbackEntry {
        val parts = mutableListOf<String>()
        val prayerValues = YawmiyatiCatalog.prayers.map { day[it.key] }
        when {
            prayerValues.any { it == "n" } ->
                parts += "اغفر لي تقصيري في صلاتي، وأعنّي نقضي ما فاتني"
            prayerValues.any { it == "late" } ->
                parts += "أعنّي نصلي صلاتي في وقتها وما تلهينيش الدنيا"
            prayerValues.all { it == "on" } ->
                parts += "لك الحمد على توفيقك لصلاتي في وقتها، تقبّلها مني وثبّتني"
        }
        when {
            day["wird"] == "n" || day["adhkar"] == "n" ->
                parts += "حبّب إليّ ذكرك وكتابك وما تحرمنيش منهم"
            day["wird"] == "y" -> parts += "اجعل القرآن نوراً لقلبي"
        }
        if (day["health"] == "n") parts += "اشفني وعافني وقوّيني"
        when (day["parents"]) {
            "y" -> parts += "احفظ والديّ وارحمهما وارزقني برّهما"
            "n" -> parts += "ارزقني برّ والديّ وما تخلينيش نغفل عليهم"
        }
        if (day["sport"] == "n") parts += "أبعد عني الكسل وارزقني النشاط"
        when (day["jihad"]) {
            "n" -> parts += "تب عليّ وطهّر قلبي وقوّيني على نفسي"
            "y" -> parts += "ثبّتني على مجاهدة نفسي"
        }
        if (parts.isEmpty()) parts += "بارك لي في يومي ووفقني لما تحب وترضى"
        return FeedbackEntry(
            type = "dua",
            text = "يا رب، " + parts.joinToString("، و") + ". آمين.",
            src = "دعاء على حساب يومك من صياغة التطبيق، ماشي حديث"
        )
    }

    data class FinishDayResult(
        val complete: Boolean,
        val unanswered: Int,
        val title: String?,
        val card: FeedbackCard?
    )

    fun finishDay(
        pools: Map<String, List<FeedbackEntry>>,
        day: Map<String, String>,
        items: List<YawmiyatiItem>
    ): FinishDayResult {
        val unanswered = items.size - answeredCount(day, items)
        if (unanswered > 0) {
            return FinishDayResult(false, unanswered, null, null)
        }
        val perfect = score(day, items) == 100
        val title = if (perfect) {
            "الحمد لله الذي بنعمته تتم الصالحات! يومك مثالي."
        } else {
            "الحمد لله على كل حال، وغدوة فرصة جديدة للأفضل."
        }
        val entries = mutableListOf(smartDua(day))
        entries += pools["duas.prayer"].orEmpty()
        entries += pools["duas.guidance"].orEmpty()
        if (day["health"] == "n") entries += pools["duas.healing"].orEmpty()
        return FinishDayResult(true, 0, title, FeedbackCard(FeedbackVariant.OK, entries))
    }

    // --- Backup ---------------------------------------------------------

    /**
     * Map an old yawmiyati day (lunch/dinner) to the merged shape (food):
     * any "n" -> "n"; else any "y" -> "y"; else unanswered.
     */
    fun mapLegacyDay(day: Map<String, String>): Map<String, String> {
        if ("food" in day || ("lunch" !in day && "dinner" !in day)) return day
        val lunch = day["lunch"]
        val dinner = day["dinner"]
        val food = when {
            lunch == "n" || dinner == "n" -> "n"
            lunch == "y" || dinner == "y" -> "y"
            else -> null
        }
        val mapped = day - "lunch" - "dinner"
        return if (food == null) mapped else mapped + ("food" to food)
    }

    fun sanitizeDays(raw: YawmiyatiDays): YawmiyatiDays {
        val datePattern = Regex("\\d{4}-\\d{2}-\\d{2}")
        val validValues = setOf("y", "n", "on", "late")
        val timePattern = Regex("\\d{2}:\\d{2}")
        return raw.filterKeys { datePattern.matches(it) }
            .mapValues { (_, day) ->
                mapLegacyDay(
                    day.filter { (key, value) ->
                        value in validValues ||
                            (key.endsWith("_at") && timePattern.matches(value))
                    }
                )
            }
            .filterValues { it.isNotEmpty() }
    }
}
