package com.hisndhikr.app.ui.masbaha

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hisndhikr.app.data.yawmiyati.YawmiyatiData
import com.hisndhikr.app.data.yawmiyati.YawmiyatiLogic
import com.hisndhikr.app.data.yawmiyati.YawmiyatiRepository
import com.hisndhikr.app.domain.masbaha.MasbahaLogic
import com.hisndhikr.app.ui.theme.GoldAccent
import com.hisndhikr.app.ui.theme.HisnFonts
import com.hisndhikr.app.ui.theme.NavyDeep
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Masbaha: full-screen tap-anywhere counter. Light vibration per tap,
 * stronger pattern at the goal. Every tap is logged into today's total
 * in yawmiyati statistics; undo subtracts one; session reset keeps the
 * daily total.
 */
@Composable
fun MasbahaScreen(repository: YawmiyatiRepository) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val data by repository.dataFlow.collectAsStateWithLifecycle(initialValue = YawmiyatiData())
    val todayKey = YawmiyatiLogic.dateKey(LocalDate.now())
    val dailyTotal = data.masbahaTotals[todayKey] ?: 0

    var phraseIndex by rememberSaveable { mutableIntStateOf(0) }
    var count by rememberSaveable { mutableIntStateOf(0) }
    var rounds by rememberSaveable { mutableIntStateOf(0) }
    var goal by rememberSaveable { mutableStateOf<Int?>(33) }
    val state = MasbahaLogic.State(count = count, rounds = rounds, goal = goal)

    fun apply(newState: MasbahaLogic.State) {
        count = newState.count
        rounds = newState.rounds
        goal = newState.goal
    }

    fun onTap() {
        val result = MasbahaLogic.tap(state)
        apply(result.state)
        vibrate(context, strong = result.goalReached)
        scope.launch { repository.addMasbahaCount(todayKey, 1) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MasbahaLogic.GOALS.forEach { option ->
                    FilterChip(
                        selected = goal == option,
                        onClick = { apply(MasbahaLogic.withGoal(state, option)) },
                        label = { Text("$option") },
                        modifier = Modifier.weight(1f)
                    )
                }
                FilterChip(
                    selected = goal == null,
                    onClick = { apply(MasbahaLogic.withGoal(state, null)) },
                    label = { Text("حر") },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MasbahaLogic.PHRASES.take(4).forEachIndexed { index, phrase ->
                    FilterChip(
                        selected = phraseIndex == index,
                        onClick = { phraseIndex = index },
                        label = { Text(phrase, fontSize = 12.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MasbahaLogic.PHRASES.drop(4).forEachIndexed { offset, phrase ->
                    val index = offset + 4
                    FilterChip(
                        selected = phraseIndex == index,
                        onClick = { phraseIndex = index },
                        label = { Text(phrase, fontSize = 12.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onTap() },
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                Text(
                    text = MasbahaLogic.PHRASES[phraseIndex],
                    fontFamily = HisnFonts.Quranic,
                    fontSize = 30.sp,
                    lineHeight = 48.sp,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.primary
                )

                Box(contentAlignment = Alignment.Center) {
                    val progress = MasbahaLogic.progress(state)
                    if (progress != null) {
                        CircularProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.size(220.dp),
                            color = GoldAccent,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeWidth = 10.dp
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = NavyDeep,
                        border = BorderStroke(2.dp, GoldAccent),
                        modifier = Modifier
                            .size(190.dp)
                            .clip(CircleShape)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${state.count}",
                                    fontSize = 56.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Text(
                                    text = goal?.let { "من $it" } ?: "عدّ حر",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = GoldAccent
                                )
                            }
                        }
                    }
                }

                if (state.rounds > 0) {
                    Text(
                        text = "الجولات الكاملة: ${state.rounds} · مجموع الجلسة: ${MasbahaLogic.sessionTotal(state)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "📿 مجموع اليوم: $dailyTotal",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "اضغط في أي بلاصة للعدّ",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    if (state.count > 0) {
                        apply(MasbahaLogic.undo(state))
                        scope.launch { repository.addMasbahaCount(todayKey, -1) }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text("↩ نقص واحد")
            }
            OutlinedButton(
                onClick = { apply(MasbahaLogic.reset(state)) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text("صفّر الجلسة")
            }
        }
    }
}

private fun vibrate(context: Context, strong: Boolean) {
    val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }
    if (vibrator?.hasVibrator() != true) return
    if (strong) {
        vibrator.vibrate(
            VibrationEffect.createWaveform(longArrayOf(0, 90, 60, 140), -1)
        )
    } else {
        vibrator.vibrate(
            VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE)
        )
    }
}
