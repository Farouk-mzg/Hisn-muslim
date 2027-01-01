package com.hisndhikr.app.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.hisndhikr.app.R
import com.hisndhikr.app.data.models.DhikrFont

/**
 * Bundled fonts, all under the SIL Open Font License 1.1 (texts in assets/licenses),
 * taken from https://github.com/google/fonts.
 */
object HisnFonts {
    /** Cairo: clear modern Arabic for titles, buttons and UI text. */
    val DisplayUi = FontFamily(
        Font(R.font.cairo_regular, FontWeight.Normal),
        Font(R.font.cairo_semibold, FontWeight.SemiBold),
        Font(R.font.cairo_bold, FontWeight.Bold)
    )

    private val Amiri = FontFamily(
        Font(R.font.amiri_regular, FontWeight.Normal),
        Font(R.font.amiri_bold, FontWeight.Bold)
    )
    private val Naskh = FontFamily(
        Font(R.font.naskh_regular, FontWeight.Normal),
        Font(R.font.naskh_semibold, FontWeight.SemiBold),
        Font(R.font.naskh_bold, FontWeight.Bold)
    )
    private val Tajawal = FontFamily(
        Font(R.font.tajawal_medium, FontWeight.Medium),
        Font(R.font.tajawal_bold, FontWeight.Bold)
    )

    /** Quranic verses always use Amiri Quran, whatever the adhkar font is. */
    val Quranic = FontFamily(Font(R.font.amiri_quran))

    fun dhikr(font: DhikrFont): FontFamily = when (font) {
        DhikrFont.AMIRI -> Amiri
        DhikrFont.NASKH -> Naskh
        DhikrFont.TAJAWAL -> Tajawal
    }
}
