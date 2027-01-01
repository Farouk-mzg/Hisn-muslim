package com.hisndhikr.app.ui.theme

import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** A switch that is green when on and red when off. */
@Composable
fun StatusSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = StatusGreen,
            checkedBorderColor = StatusGreen,
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = StatusRed,
            uncheckedBorderColor = StatusRed
        )
    )
}
