package com.hisndhikr.app.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hisndhikr.app.core.preferences.UserSettings
import com.hisndhikr.app.data.models.CardShape
import com.hisndhikr.app.data.models.DhikrFont
import com.hisndhikr.app.ui.theme.HisnFonts
import com.hisndhikr.app.data.models.Dhikr
import com.hisndhikr.app.data.models.DhikrCategory
import com.hisndhikr.app.data.models.OverlayColorTheme
import com.hisndhikr.app.data.models.SelectionOrder
import com.hisndhikr.app.overlay.ui.FloatingDhikrCard
import com.hisndhikr.app.ui.theme.GoldAccent
import com.hisndhikr.app.ui.common.PermissionState
import com.hisndhikr.app.ui.common.PermissionsCard
import com.hisndhikr.app.ui.theme.StatusSwitch
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    savedSettings: UserSettings,
    previewDhikr: Dhikr,
    previewQuranDhikr: Dhikr,
    permissions: PermissionState,
    onSaveSettings: (UserSettings) -> Unit,
    onResetAllDefaults: () -> Unit
) {
    var draft by remember(savedSettings) { mutableStateOf(savedSettings) }
    var showQuranPreview by remember { mutableStateOf(false) }
    val hasChanges = draft != savedSettings

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "إعدادات البطاقة والتذكير",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary
        )

        // Live Preview matching the real floating overlay 1:1
        SettingsCard(title = "معاينة مباشرة للبطاقة العائمة") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !showQuranPreview,
                    onClick = { showQuranPreview = false },
                    label = { Text("ذكر عادي") }
                )
                FilterChip(
                    selected = showQuranPreview,
                    onClick = { showQuranPreview = true },
                    label = { Text("آية قرآنية") }
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.CenterStart // RTL Start = RIGHT edge of screen
            ) {
                FloatingDhikrCard(
                    dhikr = if (showQuranPreview) previewQuranDhikr else previewDhikr,
                    colorTheme = draft.colorTheme,
                    fontSizeSp = draft.cardFontSizeSp,
                    widthPercent = draft.cardWidthPercent,
                    paddingDp = draft.cardPaddingDp,
                    opacityPercent = draft.cardOpacityPercent,
                    dhikrFont = draft.dhikrFont,
                    cardShape = draft.cardShape,
                    onDismiss = {}
                )
            }

            Text(
                text = "عدّل الأبعاد وشاهد النتيجة فوراً، ثم اضغط «حفظ التعديلات» لتطبيقها على البطاقة الحقيقية.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LabeledSlider(
                label = "حجم الخط",
                valueText = "${draft.cardFontSizeSp} sp",
                value = draft.cardFontSizeSp.toFloat(),
                range = 12f..28f,
                onValueChange = { draft = draft.copy(cardFontSizeSp = it.roundToInt()) }
            )
            LabeledSlider(
                label = "أقصى عرض من الشاشة",
                valueText = "${draft.cardWidthPercent}%",
                value = draft.cardWidthPercent.toFloat(),
                range = 50f..100f,
                onValueChange = { draft = draft.copy(cardWidthPercent = it.roundToInt()) }
            )
            LabeledSlider(
                label = "الفراغ فوق وتحت الكتابة",
                valueText = "${draft.cardPaddingDp} dp",
                value = draft.cardPaddingDp.toFloat(),
                range = 0f..14f,
                onValueChange = { draft = draft.copy(cardPaddingDp = it.roundToInt()) }
            )
            LabeledSlider(
                label = "شفافية البطاقة",
                valueText = "${draft.cardOpacityPercent}%",
                value = draft.cardOpacityPercent.toFloat(),
                range = 65f..100f,
                onValueChange = { draft = draft.copy(cardOpacityPercent = it.roundToInt()) }
            )

            Text("شكل البطاقة", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CardShape.entries.forEach { shape ->
                    FilterChip(
                        selected = draft.cardShape == shape,
                        onClick = { draft = draft.copy(cardShape = shape) },
                        label = { Text(shape.displayNameAr) }
                    )
                }
            }

            Text("خط الأذكار", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DhikrFont.entries.forEach { font ->
                    FilterChip(
                        selected = draft.dhikrFont == font,
                        onClick = { draft = draft.copy(dhikrFont = font) },
                        label = { Text(font.displayNameAr, fontFamily = HisnFonts.dhikr(font)) }
                    )
                }
            }

            Text("لون البطاقة", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OverlayColorTheme.entries.forEach { theme ->
                    FilterChip(
                        selected = draft.colorTheme == theme,
                        onClick = { draft = draft.copy(colorTheme = theme) },
                        label = { Text(theme.displayNameAr) }
                    )
                }
            }
        }

        // Timing & Quiet Hours
        SettingsCard(title = "التوقيت وأوقات الهدوء") {
            LabeledSlider(
                label = "الفاصل الزمني بين الأذكار",
                valueText = "${draft.intervalMinutes} دقيقة",
                value = draft.intervalMinutes.toFloat(),
                range = 1f..120f,
                onValueChange = { draft = draft.copy(intervalMinutes = it.roundToInt()) }
            )
            LabeledSlider(
                label = "مدة ظهور البطاقة",
                valueText = "${draft.displayDurationSeconds} ثوانٍ",
                value = draft.displayDurationSeconds.toFloat(),
                range = 3f..30f,
                onValueChange = { draft = draft.copy(displayDurationSeconds = it.roundToInt()) }
            )
            LabeledSlider(
                label = "الارتفاع العمودي على الشاشة",
                valueText = "${draft.verticalPositionPercent}%",
                value = draft.verticalPositionPercent.toFloat(),
                range = 6f..80f,
                onValueChange = { draft = draft.copy(verticalPositionPercent = it.roundToInt()) }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("أوقات الهدوء", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Text(
                        text = "إيقاف البطاقات الدورية من ${draft.quietStartHour}:00 حتى ${draft.quietEndHour}:00",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusSwitch(
                    checked = draft.quietHoursEnabled,
                    onCheckedChange = { draft = draft.copy(quietHoursEnabled = it) }
                )
            }

            if (draft.quietHoursEnabled) {
                LabeledSlider(
                    label = "بداية الهدوء",
                    valueText = "${draft.quietStartHour}:00",
                    value = draft.quietStartHour.toFloat(),
                    range = 0f..23f,
                    onValueChange = { draft = draft.copy(quietStartHour = it.roundToInt()) }
                )
                LabeledSlider(
                    label = "نهاية الهدوء",
                    valueText = "${draft.quietEndHour}:00",
                    value = draft.quietEndHour.toFloat(),
                    range = 0f..23f,
                    onValueChange = { draft = draft.copy(quietEndHour = it.roundToInt()) }
                )
            }
        }

        // Order & Categories
        SettingsCard(title = "اختيار الأذكار والتصنيفات") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectionOrder.entries.forEach { order ->
                    FilterChip(
                        selected = draft.selectionOrder == order,
                        onClick = { draft = draft.copy(selectionOrder = order) },
                        label = { Text(order.displayNameAr) }
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                DhikrCategory.entries.forEach { category ->
                    val selected = category in draft.selectedCategories
                    FilterChip(
                        selected = selected,
                        onClick = {
                            val next = draft.selectedCategories.toMutableSet()
                            if (selected) {
                                if (next.size > 1) next.remove(category)
                            } else {
                                next.add(category)
                            }
                            draft = draft.copy(selectedCategories = next)
                        },
                        label = { Text(category.displayNameAr) }
                    )
                }
            }
        }

        // Save / Reset Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { onSaveSettings(draft) },
                enabled = hasChanges,
                modifier = Modifier.weight(1.3f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (hasChanges) "حفظ التعديلات" else "الإعدادات محفوظة")
            }
            OutlinedButton(
                onClick = onResetAllDefaults,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, GoldAccent)
            ) {
                Text("استعادة الافتراضي")
            }
        }

        PermissionsCard(permissions)
        Spacer(modifier = Modifier.width(1.dp))
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                valueText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = range)
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
