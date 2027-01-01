package com.hisndhikr.app.data.models

import kotlinx.serialization.Serializable

@Serializable
data class Dhikr(
    val id: String,
    val text: String,
    val source: String,
    val grade: String,
    val repeatCount: Int? = null,
    val category: DhikrCategory,
    val sizeHint: CardSize = CardSize.MEDIUM,
    val briefNote: String? = null
) {
    val isQuranic: Boolean
        get() = category == DhikrCategory.QURANIC_DUA || grade.contains("قرآن")
}
