package com.example.di

import android.content.Context
import com.example.data.local.SampleAudioGenerator
import com.example.data.local.SonoraDatabase
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.MusicRepository
import com.example.playback.PlaybackController

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: SonoraDatabase by lazy { SonoraDatabase.getInstance(appContext) }
    val sampleAudioGenerator: SampleAudioGenerator by lazy { SampleAudioGenerator(appContext) }
    val preferencesRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(appContext) }

    val musicRepository: MusicRepository by lazy {
        MusicRepository(
            context = appContext,
            dao = database.sonoraDao(),
            sampleAudioGenerator = sampleAudioGenerator,
        )
    }

    val playbackController: PlaybackController by lazy {
        PlaybackController(
            context = appContext,
            repository = musicRepository,
            preferences = preferencesRepository,
        )
    }
}
