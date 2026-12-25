package com.example.di

import android.content.Context
import com.example.data.local.SampleAudioGenerator
import com.example.data.local.SonoraDatabase
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.MusicRepository
import com.example.data.download.YtDlpDownloadManager
import com.example.playback.PlaybackController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    /** Outlives screens and the ViewModel, so long-running work such as downloads keeps going. */
    val applicationScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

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

    val downloadManager: YtDlpDownloadManager by lazy {
        YtDlpDownloadManager(
            context = appContext,
            repository = musicRepository,
            scope = applicationScope,
        )
    }
}
