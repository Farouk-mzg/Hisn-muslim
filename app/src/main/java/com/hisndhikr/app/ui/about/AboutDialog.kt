package com.hisndhikr.app.ui.about

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hisndhikr.app.R

/** Write the owner's name here; the line stays hidden while it is empty. */
private const val OWNER_NAME = ""

@Composable
fun AboutDialog(onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = onClose) { Text("إغلاق") } },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(painterResource(R.drawable.logo), contentDescription = null, modifier = Modifier.size(112.dp))
                Body("تطبيق يذكّرك بالله وأنت تستعمل هاتفك: بطاقة هادئة تظهر فوق التطبيقات وتختفي بلمسة، ومعها مكتبة للأذكار والأدعية. يعمل بلا إنترنت، ولا يقرأ محتوى تطبيقاتك.")
                Body("الأذكار من كتاب «حصن المسلم» للشيخ سعيد بن علي بن وهف القحطاني رحمه الله.")
                Body("بيانات الموسوعة: نصوص وأبواب ومراجع من مشروع Muslim Data (رخصة Apache-2.0)، وأعداد التكرار من مجموعة OpenDua (رخصة CC BY 4.0). التفاصيل في ملف LICENSE-dataset.txt داخل التطبيق.")
                if (OWNER_NAME.isNotBlank()) Body("صاحب التطبيق: $OWNER_NAME")
                Text(
                    "ادعوا لي ولوالديّ، فهذا العمل صدقة جارية عنهم.",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
            }
        }
    )
}

@Composable
private fun Body(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
}
