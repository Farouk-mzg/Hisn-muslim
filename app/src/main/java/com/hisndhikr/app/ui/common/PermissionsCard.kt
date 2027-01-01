package com.hisndhikr.app.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.hisndhikr.app.permissions.PermissionHelper
import com.hisndhikr.app.ui.theme.GoldAccent
import com.hisndhikr.app.ui.theme.StatusGreen
import com.hisndhikr.app.ui.theme.StatusRed

/** Snapshot of the permissions, re-read every time the app comes back to the screen. */
data class PermissionState(
    val overlay: Boolean,
    val notifications: Boolean,
    val battery: Boolean
)

@Composable
fun PermissionsCard(state: PermissionState) {
    val context = LocalContext.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                "لكي يبقى التطبيق شغالاً",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            PermissionRow("الظهور فوق التطبيقات", state.overlay) {
                context.startActivity(PermissionHelper.overlayPermissionIntent(context))
            }
            PermissionRow("الإشعارات", state.notifications) {
                PermissionHelper.openNotificationSettings(context)
            }
            PermissionRow("البطارية بلا قيود", state.battery) {
                PermissionHelper.openBatterySettings(context)
            }
            PermissionRow("التشغيل التلقائي (تأكد منه يدوياً)", null) {
                PermissionHelper.openAutoLaunchSettings(context)
            }
        }
    }
}

/** [granted] is null when Android gives no way to check it. */
@Composable
private fun PermissionRow(label: String, granted: Boolean?, onClick: () -> Unit) {
    val dot: Color = when (granted) {
        true -> StatusGreen
        false -> StatusRed
        null -> GoldAccent
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(Modifier.size(12.dp).clip(CircleShape).background(dot))
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(
            when (granted) { true -> "مفعّل"; false -> "فعّله"; null -> "افتح" },
            style = MaterialTheme.typography.labelLarge,
            color = if (granted == false) StatusRed else MaterialTheme.colorScheme.primary
        )
    }
}
