package com.example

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

class MainActivity : ComponentActivity() {

    private val viewModel: SonoraViewModel by viewModels {
        val container = (application as SonoraApplication).container
        SonoraViewModel.Factory(
            repository = container.musicRepository,
            playbackController = container.playbackController,
            preferencesRepository = container.preferencesRepository,
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            SonoraTheme {
                SonoraApp(viewModel = viewModel)
            }
        }
    }
}
