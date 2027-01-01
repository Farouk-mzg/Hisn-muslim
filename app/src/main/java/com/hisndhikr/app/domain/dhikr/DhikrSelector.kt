package com.hisndhikr.app.domain.dhikr

import com.hisndhikr.app.core.preferences.UserSettings
import com.hisndhikr.app.data.card.CardDhikr
import com.hisndhikr.app.data.card.CardStateRepository
import com.hisndhikr.app.data.encyclopedia.EncyclopediaItem
import com.hisndhikr.app.data.encyclopedia.EncyclopediaRepository
import com.hisndhikr.app.data.models.CardSize
import com.hisndhikr.app.data.models.Dhikr
import com.hisndhikr.app.data.models.DhikrCategory
import com.hisndhikr.app.domain.card.CardDecision
import com.hisndhikr.app.domain.card.CardScheduler
import com.hisndhikr.app.domain.card.ShuffleBag
import com.hisndhikr.app.domain.card.TimedGroup
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** What the floating card should show, plus how to settle it afterwards. */
data class CardContent(
    val dhikr: Dhikr,
    /** Non-null when this is a timed-group item that tap/timeout settles. */
    val timedGroup: TimedGroup? = null,
    val timedItemId: String? = null,
    val timedDate: String? = null
)

/**
 * Chooses floating-card content from the two pools (short anytime adhkar
 * via shuffle bag; timed morning/evening/sleep groups dripping in during
 * their windows, interleaved with the short ones). Occasion-specific
 * adhkar are never selected.
 *
 * Tap on the card = read/validated. Auto-expire untouched = not read;
 * a timed item returns once later in its window, then is dropped for today.
 */
class DhikrSelector(
    private val encyclopediaRepository: EncyclopediaRepository,
    private val cardStateRepository: CardStateRepository
) {
    private val shuffleBag = ShuffleBag()
    private val dateFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    suspend fun nextCard(settings: UserSettings): CardContent {
        val cardSettings = cardStateRepository.settings()
        var state = cardStateRepository.state()
        val now = LocalTime.now()
        val minuteOfDay = now.hour * 60 + now.minute
        val today = LocalDate.now()
        val todayStr = today.format(dateFormatter)
        val yesterdayStr = today.minusDays(1).format(dateFormatter)

        val windows = cardSettings.windows()
        val groupItems = TimedGroup.entries.associateWith { group ->
            encyclopediaRepository.chapter(group.chapterId)?.items.orEmpty()
        }
        val groupStates = TimedGroup.entries.associateWith { group ->
            val date = windows.getValue(group).groupDate(minuteOfDay, todayStr, yesterdayStr)
            state.timedState(group).forDate(date)
        }

        val decision = CardScheduler.decide(
            minuteOfDay = minuteOfDay,
            windows = windows,
            enabledGroups = cardSettings.enabledTimedGroups(),
            groupItemIds = groupItems.mapValues { (_, items) -> items.map { it.id } },
            groupStates = groupStates,
            shortSinceTimed = state.shortSinceTimed,
            ratioShortPerTimed = cardSettings.ratioShortPerTimed,
            intervalMinutes = settings.intervalMinutes
        )

        return when (decision) {
            is CardDecision.Timed -> {
                val item = groupItems.getValue(decision.group)
                    .first { it.id == decision.itemId }
                val groupDate = groupStates.getValue(decision.group).date
                state = state.copy(shortSinceTimed = 0)
                    .withTimedState(decision.group, groupStates.getValue(decision.group))
                cardStateRepository.saveState(state)
                CardContent(
                    dhikr = item.toDhikr(decision.group),
                    timedGroup = decision.group,
                    timedItemId = item.id,
                    timedDate = groupDate
                )
            }

            CardDecision.Short -> {
                val pool = shortPool(cardSettings.disabledShortIds, cardSettings.customShortAdhkar)
                val draw = shuffleBag.next(pool.map { it.id }, state.bagRemainingIds, state.bagLastId)
                if (draw == null) {
                    // Pool disabled entirely: fall back to a single tasbih.
                    return CardContent(dhikr = fallbackDhikr())
                }
                val chosen = pool.first { it.id == draw.drawnId }
                state = state.copy(
                    bagRemainingIds = draw.remainingIds,
                    bagLastId = draw.drawnId,
                    shortSinceTimed = state.shortSinceTimed + 1
                )
                cardStateRepository.saveState(state)
                CardContent(dhikr = chosen.toDhikr())
            }
        }
    }

    /** Preview card: a short dhikr, without touching any progress state. */
    suspend fun previewCard(): CardContent {
        val cardSettings = cardStateRepository.settings()
        val pool = shortPool(cardSettings.disabledShortIds, cardSettings.customShortAdhkar)
        val chosen = pool.firstOrNull() ?: return CardContent(dhikr = fallbackDhikr())
        return CardContent(dhikr = chosen.toDhikr())
    }

    /** The user tapped the card: a timed item counts as read. */
    suspend fun onCardTapped(content: CardContent) {
        val group = content.timedGroup ?: return
        val itemId = content.timedItemId ?: return
        val date = content.timedDate ?: return
        var state = cardStateRepository.state()
        val groupState = state.timedState(group).forDate(date)
        val updated = groupState.copy(
            doneIds = groupState.doneIds + itemId,
            returnedIds = groupState.returnedIds - itemId
        )
        state = state.withTimedState(group, updated)
        val itemIds = encyclopediaRepository.chapter(group.chapterId)
            ?.items?.map { it.id }.orEmpty()
        if (updated.isComplete(itemIds)) {
            state = state.copy(
                completions = state.completions + (group.name to date)
            )
        }
        cardStateRepository.saveState(state)
    }

    /** The card expired untouched: a timed item returns once, then drops. */
    suspend fun onCardTimedOut(content: CardContent) {
        val group = content.timedGroup ?: return
        val itemId = content.timedItemId ?: return
        val date = content.timedDate ?: return
        var state = cardStateRepository.state()
        val groupState = state.timedState(group).forDate(date)
        val updated = if (itemId in groupState.returnedIds) {
            groupState.copy(
                returnedIds = groupState.returnedIds - itemId,
                droppedIds = groupState.droppedIds + itemId
            )
        } else {
            groupState.copy(returnedIds = groupState.returnedIds + itemId)
        }
        state = state.withTimedState(group, updated)
        cardStateRepository.saveState(state)
    }

    fun shortPool(disabledIds: Set<String>, custom: List<CardDhikr>): List<CardDhikr> =
        (cardStateRepository.builtInShortAdhkar() + custom)
            .filter { it.id !in disabledIds }

    private fun CardDhikr.toDhikr(): Dhikr = Dhikr(
        id = id,
        text = text,
        source = source,
        grade = "",
        category = DhikrCategory.GENERAL,
        sizeHint = sizeHintFor(text)
    )

    private fun EncyclopediaItem.toDhikr(group: TimedGroup): Dhikr = Dhikr(
        id = id,
        text = text,
        source = source,
        grade = "",
        repeatCount = repeat.takeIf { it > 1 },
        category = when (group) {
            TimedGroup.MORNING -> DhikrCategory.MORNING
            TimedGroup.EVENING -> DhikrCategory.EVENING
            TimedGroup.SLEEP -> DhikrCategory.SLEEP_WAKING
        },
        sizeHint = sizeHintFor(text)
    )

    private fun sizeHintFor(text: String): CardSize = when {
        text.length <= 40 -> CardSize.SMALL
        text.length <= 90 -> CardSize.MEDIUM
        else -> CardSize.LARGE
    }

    private fun fallbackDhikr(): Dhikr = Dhikr(
        id = "fallback",
        text = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
        source = "صحيح البخاري (6405) وصحيح مسلم (2691)",
        grade = "صحيح",
        category = DhikrCategory.TASBIH,
        sizeHint = CardSize.SMALL
    )
}
