package com.example

import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.integrations.TrubbleFirebase
import com.example.ui.TrubbleApp
import com.example.ui.theme.TrubbleTheme
import com.example.viewmodel.TrubbleViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: TrubbleViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashStartMs = SystemClock.elapsedRealtime()
        val splashScreen = installSplashScreen()
        splashScreen.setKeepOnScreenCondition {
            !viewModel.isInitialUiReady.value && (SystemClock.elapsedRealtime() - splashStartMs) < 600L
        }
        TrubbleFirebase.initialize(applicationContext)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        setContent {
            TrubbleTheme {
                TrubbleApp(viewModel = viewModel)
            }
        }
    }

    override fun onStop() {
        viewModel.persistPlaybackStateNow()
        super.onStop()
    }

    override fun onDestroy() {
        viewModel.persistPlaybackStateNow()
        super.onDestroy()
    }
}
