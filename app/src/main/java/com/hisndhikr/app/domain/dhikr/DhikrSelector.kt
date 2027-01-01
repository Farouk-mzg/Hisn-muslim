package com.hisndhikr.app.domain.dhikr

import com.hisndhikr.app.core.preferences.UserPreferencesRepository
import com.hisndhikr.app.core.preferences.UserSettings
import com.hisndhikr.app.data.models.Dhikr
import com.hisndhikr.app.data.models.SelectionOrder
import com.hisndhikr.app.data.repositories.DhikrRepository
import kotlin.random.Random

class DhikrSelector(
    private val dhikrRepository: DhikrRepository,
    private val preferencesRepository: UserPreferencesRepository
) {
    private var lastShownId: String? = null

    suspend fun selectNext(settings: UserSettings): Dhikr {
        val pool = dhikrRepository.getByCategories(settings.selectedCategories)
            .ifEmpty { dhikrRepository.getAllAdhkar() }

        if (pool.isEmpty()) {
            return dhikrRepository.getDhikrOfTheDay()
        }

        val selected = when (settings.selectionOrder) {
            SelectionOrder.SEQUENTIAL -> {
                val index = settings.lastSequenceIndex % pool.size
                val item = pool[index]
                preferencesRepository.setLastSequenceIndex((index + 1) % pool.size)
                item
            }
            SelectionOrder.RANDOM -> {
                val candidates = if (pool.size > 1 && lastShownId != null) {
                    pool.filterNot { it.id == lastShownId }
                } else {
                    pool
                }
                candidates[Random.nextInt(candidates.size)]
            }
        }
        lastShownId = selected.id
        return selected
    }
}
