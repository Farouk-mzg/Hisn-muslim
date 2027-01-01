package com.hisndhikr.app

import android.app.Application
import com.hisndhikr.app.core.preferences.UserPreferencesRepository
import com.hisndhikr.app.data.card.CardStateRepository
import com.hisndhikr.app.data.encyclopedia.EncyclopediaRepository
import com.hisndhikr.app.data.repositories.DhikrRepository
import com.hisndhikr.app.data.yawmiyati.YawmiyatiRepository
import com.hisndhikr.app.domain.dhikr.DhikrSelector

class HisnDhikrApp : Application() {

    lateinit var dhikrRepository: DhikrRepository
        private set

    lateinit var preferencesRepository: UserPreferencesRepository
        private set

    lateinit var dhikrSelector: DhikrSelector
        private set

    lateinit var encyclopediaRepository: EncyclopediaRepository
        private set

    lateinit var cardStateRepository: CardStateRepository
        private set

    lateinit var yawmiyatiRepository: YawmiyatiRepository
        private set

    override fun onCreate() {
        super.onCreate()
        dhikrRepository = DhikrRepository(this)
        preferencesRepository = UserPreferencesRepository(this)
        encyclopediaRepository = EncyclopediaRepository(this)
        cardStateRepository = CardStateRepository(this)
        yawmiyatiRepository = YawmiyatiRepository(this)
        dhikrSelector = DhikrSelector(encyclopediaRepository, cardStateRepository)
    }
}
