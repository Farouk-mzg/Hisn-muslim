package com.hisndhikr.app.ui.yawmiyati

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hisndhikr.app.data.card.CardState
import com.hisndhikr.app.data.yawmiyati.FeedbackCard
import com.hisndhikr.app.data.yawmiyati.FeedbackVariant
import com.hisndhikr.app.data.yawmiyati.YawmiyatiCatalog
import com.hisndhikr.app.data.yawmiyati.YawmiyatiData
import com.hisndhikr.app.data.yawmiyati.YawmiyatiItem
import com.hisndhikr.app.data.yawmiyati.YawmiyatiLogic
import com.hisndhikr.app.data.yawmiyati.YawmiyatiRepository
import com.hisndhikr.app.domain.card.TimedGroup
import com.hisndhikr.app.ui.theme.GoldAccent
import com.hisndhikr.app.ui.theme.HisnFonts
import com.hisndhikr.app.ui.theme.StatusSwitch
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Sage = Color(0xFF0F6E56)
private val Amber = Color(0xFFF59E0B)
private val Rose = Color(0xFFE11D48)

/**
 * Yawmiyati section: daily yes/no self-accounting with dua/verse/hadith
 * feedback on every answer, statistics, custom items, backup, reminder.
 */
@Composable
fun YawmiyatiScreen(
    repository: YawmiyatiRepository,
    cardState: CardState,
    onReminderSettingsChanged: () -> Unit
) {
    val data by repository.dataFlow.collectAsStateWithLifecycle(initialValue = YawmiyatiData())
    val pools = remember { repository.feedbackPools() }
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) }

    // Auto-mark today's adhkar when both morning and evening groups were
    // completed on the floating card.
    val todayKey = YawmiyatiLogic.dateKey(LocalDate.now())
    LaunchedEffect(cardState.completions, data.days[todayKey]?.get("adhkar")) {
        val morningDone = cardState.completions[TimedGroup.MORNING.name] == todayKey
        val eveningDone = cardState.completions[TimedGroup.EVENING.name] == todayKey
        if (morningDone && eveningDone && data.days[todayKey]?.get("adhkar") == null) {
            repository.answer(todayKey, "adhkar", "y", LocalTime.now().format(TIME_FORMAT))
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("اليوم", "الإحصائيات", "إعداداتي").forEachIndexed { index, label ->
                FilterChip(
                    selected = tab == index,
                    onClick = { tab = index },
                    label = { Text(label) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        when (tab) {
            0 -> TodayTab(
                data = data,
                pools = pools,
                onAnswer = { dateKey, itemKey, value ->
                    scope.launch {
                        repository.answer(
                            dateKey, itemKey, value,
                            LocalTime.now().format(TIME_FORMAT)
                        )
                    }
                },
                onLateTime = { dateKey, itemKey, time ->
                    scope.launch { repository.setPrayerLateTime(dateKey, itemKey, time) }
                }
            )

            1 -> StatsTab(data = data)

            else -> YawmiyatiSettingsTab(
                data = data,
                repository = repository,
                onReminderSettingsChanged = onReminderSettingsChanged
            )
        }
    }
}

private val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

@Composable
private fun TodayTab(
    data: YawmiyatiData,
    pools: Map<String, List<com.hisndhikr.app.data.yawmiyati.FeedbackEntry>>,
    onAnswer: (String, String, String) -> Unit,
    onLateTime: (String, String, String) -> Unit
) {
    var viewedDate by remember { mutableStateOf(LocalDate.now()) }
    val today = LocalDate.now()
    val dateKey = YawmiyatiLogic.dateKey(viewedDate)
    val day = data.days[dateKey].orEmpty()
    val sections = YawmiyatiCatalog.sections(data.customItems)
    val items = sections.flatMap { it.items }
    var showFinish by remember(dateKey) { mutableStateOf(false) }
    var showDua by remember(dateKey) { mutableStateOf(false) }

    val dateLabel = remember(viewedDate) {
        viewedDate.format(
            DateTimeFormatter.ofPattern("EEEE d MMMM", Locale("ar", "DZ"))
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
        ) {
            // Equal-weight nav buttons with single-line labels: without the
            // weights the center date squeezes one button into a tall oval
            // and its label wraps word by word.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { viewedDate = viewedDate.minusDays(1) },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "→ اليوم اللي قبل",
                        maxLines = 1,
                        softWrap = false,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1.2f)
                ) {
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (viewedDate == today) "اليوم" else "يوم سابق",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                OutlinedButton(
                    onClick = { viewedDate = viewedDate.plusDays(1) },
                    enabled = viewedDate.isBefore(today),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "اليوم اللي بعد ←",
                        maxLines = 1,
                        softWrap = false,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        sections.forEach { section ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "${section.icon} ${section.title}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    section.items.forEach { item ->
                        ItemRow(
                            item = item,
                            value = day[item.key],
                            lateTime = day["${item.key}_at"],
                            onAnswer = { value ->
                                showFinish = false
                                showDua = false
                                onAnswer(dateKey, item.key, value)
                            },
                            onLateTime = { time -> onLateTime(dateKey, item.key, time) }
                        )
                        if (!item.isPrayer) {
                            day[item.key]?.let { value ->
                                YawmiyatiLogic.itemFeedback(pools, item.key, value)?.let { card ->
                                    FeedbackCardView(card)
                                }
                            }
                        }
                    }
                    if (section.id == "worship") {
                        YawmiyatiLogic.prayerFeedback(pools, day, viewedDate).forEach { card ->
                            FeedbackCardView(card)
                        }
                    }
                    if (section.id == "nutrition") {
                        YawmiyatiLogic.healthFoodFeedback(pools, day)?.let { card ->
                            FeedbackCardView(card)
                        }
                    }
                }
            }
        }

        Button(
            onClick = { showFinish = true; showDua = false },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("ختمت يومي", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        OutlinedButton(
            onClick = { showDua = true; showFinish = false },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, GoldAccent)
        ) {
            Text("🤲 دعاء على حساب يومي")
        }

        if (showFinish) {
            val result = YawmiyatiLogic.finishDay(pools, day, items)
            if (!result.complete) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Amber.copy(alpha = 0.15f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "مازال بقاو ${result.unanswered} أسئلة بلا جواب. كملهم باش تختم يومك مليح.",
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                Text(
                    text = result.title.orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                result.card?.let { FeedbackCardView(it) }
            }
        }
        if (showDua) {
            FeedbackCardView(
                FeedbackCard(
                    FeedbackVariant.OK,
                    listOf(YawmiyatiLogic.smartDua(day))
                )
            )
        }

        Box(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun ItemRow(
    item: YawmiyatiItem,
    value: String?,
    lateTime: String?,
    onAnswer: (String) -> Unit,
    onLateTime: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (item.isKey) FontWeight.Bold else FontWeight.Normal
                )
                when {
                    item.isKey -> Text(
                        text = "أهم سؤال في يومك",
                        style = MaterialTheme.typography.labelSmall,
                        color = Sage
                    )

                    item.excludedFromScore -> Text(
                        text = "ما تدخلش في التقييم",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (item.isPrayer) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AnswerButton("في وقتها", value == "on", Sage) { onAnswer("on") }
                    AnswerButton("متأخرة", value == "late", Amber) { onAnswer("late") }
                    AnswerButton("لا", value == "n", Rose) { onAnswer("n") }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AnswerButton("نعم", value == "y", Sage) { onAnswer("y") }
                    AnswerButton("لا", value == "n", Rose) { onAnswer("n") }
                }
            }
        }
        if (item.isPrayer && value == "late") {
            var timeText by remember(item.key, lateTime) { mutableStateOf(lateTime.orEmpty()) }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("وقت الصلاة:", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = timeText,
                    onValueChange = { input ->
                        timeText = input
                        if (Regex("\\d{2}:\\d{2}").matches(input)) onLateTime(input)
                    },
                    placeholder = { Text("HH:MM") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun AnswerButton(
    label: String,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    if (selected) {
        Button(
            onClick = onClick,
            colors = ButtonDefaults.buttonColors(containerColor = activeColor),
            shape = RoundedCornerShape(10.dp)
        ) {
            Text(label)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            shape = RoundedCornerShape(10.dp)
        ) {
            Text(label)
        }
    }
}

@Composable
private fun FeedbackCardView(card: FeedbackCard) {
    val bg = when (card.variant) {
        FeedbackVariant.OK -> Sage.copy(alpha = 0.10f)
        FeedbackVariant.WARN -> Rose.copy(alpha = 0.10f)
        FeedbackVariant.LATE -> Amber.copy(alpha = 0.14f)
        FeedbackVariant.NEUTRAL -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            card.entries.forEach { entry ->
                Text(
                    text = entry.text,
                    fontFamily = if (entry.type == "verse") {
                        HisnFonts.Quranic
                    } else {
                        MaterialTheme.typography.bodyMedium.fontFamily
                    },
                    fontSize = if (entry.type == "verse") 17.sp else 15.sp,
                    lineHeight = if (entry.type == "verse") 30.sp else 24.sp
                )
                if (entry.src.isNotBlank()) {
                    Text(
                        text = "(${entry.src})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun StatsTab(data: YawmiyatiData) {
    val today = LocalDate.now()
    val sections = YawmiyatiCatalog.sections(data.customItems)
    val items = sections.flatMap { it.items }
    var month by remember { mutableStateOf(YearMonth.now()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val streak = YawmiyatiLogic.streak(data.days, items, today)
        val masbahaToday = data.masbahaTotals[YawmiyatiLogic.dateKey(today)] ?: 0
        val masbahaWeek = (0..6).sumOf { offset ->
            data.masbahaTotals[YawmiyatiLogic.dateKey(today.minusDays(offset.toLong()))] ?: 0
        }
        StatsCard(title = "المداومة والمسبحة") {
            Text(
                text = "🔥 سلسلة الأيام: $streak ${if (streak == 1) "يوم" else "أيام"}",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "📿 المسبحة اليوم: $masbahaToday · آخر 7 أيام: $masbahaWeek",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        val summary = YawmiyatiLogic.weekSummary(data.days, items, today)
        StatsCard(title = "ملخص الأسبوع") {
            if (summary.strengths.isEmpty()) {
                Text("مازال ما بانتش نقاط القوة، كمل سجل يومياتك.")
            } else {
                Text(
                    "💪 نقاط القوة: " +
                        summary.strengths.joinToString("، ") { "${it.first.name} (${it.second}%)" }
                )
            }
            if (summary.weak.isEmpty()) {
                Text("ما شاء الله، ما كاين حتى تقصير ظاهر!")
            } else {
                Text(
                    "🎯 تقدر تحسن: " +
                        summary.weak.joinToString("، ") { "${it.first.name} (${it.second}%)" } +
                        ". ابدا بوحدة برك."
                )
            }
        }

        StatsCard(title = "آخر 7 أيام / آخر 30 يوم") {
            sections.forEach { section ->
                val week = YawmiyatiLogic.spanScore(data.days, section.items, today, 7)
                val monthScore = YawmiyatiLogic.spanScore(data.days, section.items, today, 30)
                MeterRow("${section.icon} ${section.title} (7 أيام)", week)
                MeterRow("${section.icon} ${section.title} (30 يوم)", monthScore)
            }
        }

        StatsCard(title = "هذا الأسبوع مقابل اللي قبلو") {
            sections.forEach { section ->
                val current = YawmiyatiLogic.spanScore(data.days, section.items, today, 7)
                val previous = YawmiyatiLogic.spanScore(
                    data.days, section.items, today.minusDays(7), 7
                )
                val label = if (current != null && previous != null) {
                    "${section.icon} ${section.title} (قبل: $previous%)"
                } else {
                    "${section.icon} ${section.title}"
                }
                MeterRow(label, current)
            }
        }

        StatsCard(title = "مقارنة الأيام (آخر 7 أيام)") {
            (0..6).forEach { offset ->
                val date = today.minusDays(offset.toLong())
                val label = date.format(
                    DateTimeFormatter.ofPattern("EEEE d", Locale("ar", "DZ"))
                )
                MeterRow(
                    label,
                    YawmiyatiLogic.score(data.days[YawmiyatiLogic.dateKey(date)].orEmpty(), items)
                )
            }
        }

        StatsCard(title = "الصلوات هذا الأسبوع") {
            YawmiyatiCatalog.prayers.forEach { prayer ->
                val counts = YawmiyatiLogic.prayerCounts(data.days, prayer.key, today)
                Text(
                    text = "${prayer.name}: في وقتها ${counts.on} · متأخرة ${counts.late} · فاتت ${counts.missed}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        StatsCard(
            title = "حصيلة شهر " + month.format(
                DateTimeFormatter.ofPattern("MMMM yyyy", Locale("ar", "DZ"))
            )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(onClick = { month = month.minusMonths(1) }) {
                    Text("→ الشهر اللي قبل")
                }
                OutlinedButton(
                    onClick = { month = month.plusMonths(1) },
                    enabled = month.isBefore(YearMonth.now())
                ) {
                    Text("الشهر اللي بعدو ←")
                }
            }
            YawmiyatiLogic.monthStats(data.days, items, month, today).forEach { stat ->
                val suffix = if (stat.answered > 0) {
                    " (${stat.good} نعم من ${stat.answered}" +
                        (if (stat.late > 0) "، ${stat.late} متأخرة" else "") + ")"
                } else {
                    ""
                }
                MeterRow(stat.item.name + suffix, stat.pct)
            }
        }

        Text(
            text = "ملاحظة: الصلاة المتأخرة تتحسب بنص نقطة، الأسئلة اللي بلا جواب ما تتحسبش، وخانة الخروج للمدينة ما تدخلش في التقييم.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Box(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun StatsCard(title: String, content: @Composable () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

@Composable
private fun MeterRow(label: String, pct: Int?) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = pct?.let { "$it%" } ?: "بلا جواب",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        LinearProgressIndicator(
            progress = { (pct ?: 0) / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = when {
                pct == null -> MaterialTheme.colorScheme.surfaceVariant
                pct >= 70 -> Sage
                pct >= 40 -> Amber
                else -> Rose
            },
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

@Composable
private fun YawmiyatiSettingsTab(
    data: YawmiyatiData,
    repository: YawmiyatiRepository,
    onReminderSettingsChanged: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    var newItemText by remember { mutableStateOf("") }
    var backupText by remember { mutableStateOf("") }
    var backupMessage by remember { mutableStateOf<String?>(null) }
    var confirmImport by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StatsCard(title = "إضافاتي (نعم / لا)") {
            data.customItems.filter { !it.archived }.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(item.name, modifier = Modifier.weight(1f))
                    OutlinedButton(
                        onClick = { scope.launch { repository.archiveCustomItem(item.k) } }
                    ) {
                        Text("نحّي")
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newItemText,
                    onValueChange = { newItemText = it.take(60) },
                    placeholder = { Text("مثلا: قريت كتاب اليوم؟") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        scope.launch { repository.addCustomItem(newItemText) }
                        newItemText = ""
                    }
                ) {
                    Text("زيد")
                }
            }
        }

        StatsCard(title = "إشعار المساء") {
            Text(
                text = "يجيك غير إذا بقاو خانات فارغين.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("مفعّل")
                StatusSwitch(
                    checked = data.reminderEnabled,
                    onCheckedChange = { enabled ->
                        scope.launch {
                            repository.update { it.copy(reminderEnabled = enabled) }
                            onReminderSettingsChanged()
                        }
                    }
                )
            }
            var timeText by remember(data.reminderTime) { mutableStateOf(data.reminderTime) }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("الوقت:")
                OutlinedTextField(
                    value = timeText,
                    onValueChange = { input ->
                        timeText = input
                        if (Regex("\\d{2}:\\d{2}").matches(input)) {
                            scope.launch {
                                repository.update { it.copy(reminderTime = input) }
                                onReminderSettingsChanged()
                            }
                        }
                    },
                    placeholder = { Text("21:00") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        StatsCard(title = "نسخة احتياطية") {
            Text(
                text = "النسخة تخرج كنص تنسخو وتحفظو وين تحب. تقدر ترجع بيها حتى نسخة من تطبيق يومياتي القديم.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = backupText,
                onValueChange = { backupText = it; confirmImport = false },
                placeholder = { Text("الصق النسخة هنا للاسترجاع، ولا خرّج نسخة جديدة") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        backupText = repository.exportBackup(data)
                        clipboardManager.setText(AnnotatedString(backupText))
                        backupMessage = "تخرجت النسخة وتنسخت. احفظها في بلاصة آمنة."
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("خرّج النسخة (وانسخها)")
                }
                OutlinedButton(
                    onClick = {
                        if (!confirmImport) {
                            confirmImport = true
                            backupMessage = "هذا يعوّض المعلومات اللي راهي دروك. اضغط مرة أخرى للتأكيد."
                        } else {
                            val parsed = repository.parseBackup(backupText, data)
                            if (parsed == null) {
                                backupMessage = "النسخة ماشي صحيحة"
                            } else {
                                scope.launch { repository.save(parsed) }
                                backupMessage = "ترجعت النسخة بنجاح، الحمد لله."
                            }
                            confirmImport = false
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (confirmImport) "أكّد الاسترجاع" else "رجّع من النسخة")
                }
            }
            backupMessage?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Box(modifier = Modifier.height(12.dp))
    }
}
