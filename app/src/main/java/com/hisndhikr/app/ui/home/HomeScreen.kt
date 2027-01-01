package com.hisndhikr.app.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.hisndhikr.app.R
import com.hisndhikr.app.core.preferences.UserSettings
import com.hisndhikr.app.core.utilities.TimeUtils
import com.hisndhikr.app.data.models.Dhikr
import com.hisndhikr.app.overlay.ui.FloatingDhikrCard
import com.hisndhikr.app.ui.about.AboutDialog
import com.hisndhikr.app.ui.common.PermissionState
import com.hisndhikr.app.ui.common.PermissionsCard
import com.hisndhikr.app.ui.theme.GoldAccent
import com.hisndhikr.app.ui.theme.NavyDeep
import com.hisndhikr.app.ui.theme.NavyMid
import com.hisndhikr.app.ui.theme.StatusGreen
import com.hisndhikr.app.ui.theme.StatusRed
import com.hisndhikr.app.ui.theme.StatusSwitch
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    settings: UserSettings,
    isServiceRunning: Boolean,
    nextTriggerAtMillis: Long?,
    permissions: PermissionState,
    dhikrOfTheDay: Dhikr,
    totalAdhkarCount: Int,
    onToggleService: () -> Unit,
    onPreviewFloatingOverlay: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showAbout by remember { mutableStateOf(false) }
    LaunchedEffect(isServiceRunning, nextTriggerAtMillis) {
        while (isServiceRunning && nextTriggerAtMillis != null) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }
    if (showAbout) AboutDialog(onClose = { showAbout = false })

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 56.dp, topEnd = 56.dp, bottomStart = 18.dp, bottomEnd = 18.dp))
                .background(Brush.verticalGradient(listOf(NavyDeep, NavyMid)))
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Image(painterResource(R.drawable.logo), contentDescription = null, modifier = Modifier.size(132.dp))
            Text("حصن المسلم", style = MaterialTheme.typography.headlineSmall, color = Color(0xFFFFF8E8))
            Text("من أذكار الكتاب والسنة", style = MaterialTheme.typography.bodySmall, color = GoldAccent)
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.5.dp, if (isServiceRunning) StatusGreen else StatusRed)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    Modifier.size(16.dp).clip(CircleShape)
                        .background(if (isServiceRunning) StatusGreen else StatusRed)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (isServiceRunning) "التذكير يعمل" else "التذكير متوقف",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isServiceRunning) StatusGreen else StatusRed
                    )
                    val detail = when {
                        !permissions.overlay -> "فعّل الظهور فوق التطبيقات أولاً"
                        !isServiceRunning -> "شغّله من الزر"
                        TimeUtils.isWithinQuietHours(
                            settings.quietHoursEnabled, settings.quietStartHour, settings.quietEndHour
                        ) -> "أوقات الهدوء الآن، لن تظهر بطاقات"
                        nextTriggerAtMillis != null -> {
                            val left = ((nextTriggerAtMillis - nowMillis) / 1000L).coerceAtLeast(0L)
                            "البطاقة القادمة بعد ${left / 60}:${(left % 60).toString().padStart(2, '0')}"
                        }
                        else -> "كل ${settings.intervalMinutes} دقيقة"
                    }
                    Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                StatusSwitch(checked = isServiceRunning, onCheckedChange = { onToggleService() })
            }
        }

        PermissionsCard(permissions)

        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            FloatingDhikrCard(
                dhikr = dhikrOfTheDay,
                colorTheme = settings.colorTheme,
                fontSizeSp = settings.cardFontSizeSp,
                widthPercent = settings.cardWidthPercent,
                paddingDp = settings.cardPaddingDp,
                opacityPercent = settings.cardOpacityPercent,
                dhikrFont = settings.dhikrFont,
                cardShape = settings.cardShape,
                onDismiss = {}
            )
        }

        OutlinedButton(onClick = onPreviewFloatingOverlay, modifier = Modifier.fillMaxWidth()) {
            Text("اختبار البطاقة")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onOpenLibrary, modifier = Modifier.weight(1f)) {
                Text("الموسوعة ($totalAdhkarCount)")
            }
            OutlinedButton(onClick = onOpenSettings, modifier = Modifier.weight(1f)) {
                Text("الإعدادات")
            }
        }
        OutlinedButton(onClick = { showAbout = true }, modifier = Modifier.fillMaxWidth()) {
            Text("عن التطبيق")
        }
    }
}
