package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.SonoraApp
import com.example.ui.SonoraViewModel
import com.example.ui.theme.SonoraTheme
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue

class MainActivity : ComponentActivity() {

    private val viewModel: SonoraViewModel by viewModels {
        val container = (application as SonoraApplication).container
        SonoraViewModel.Factory(
            repository = container.musicRepository,
            playbackController = container.playbackController,
            preferencesRepository = container.preferencesRepository,
            downloadManager = container.downloadManager,
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()
            SonoraTheme(highContrast = prefs.highContrast) {
                SonoraApp(viewModel = viewModel)
            }
        }
        if (savedInstanceState == null) handleIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        when (intent?.action) {
            Intent.ACTION_SEND -> {
                val shared = intent.getStringExtra(Intent.EXTRA_TEXT)
                val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)
                if (!shared.isNullOrBlank()) viewModel.downloadSharedText(shared, subject)
            }
            ACTION_OPEN_DOWNLOADS -> viewModel.openDownloadsTab()
        }
    }

    companion object {
        const val ACTION_OPEN_DOWNLOADS = "com.example.action.OPEN_DOWNLOADS"
    }
}
