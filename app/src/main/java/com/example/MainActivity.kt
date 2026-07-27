package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.example.ui.DukanApp
import com.example.ui.theme.DukanTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()

        var isKeepSplashScreen = true
        splashScreen.setKeepOnScreenCondition { isKeepSplashScreen }

        lifecycleScope.launch {
            delay(900L)
            isKeepSplashScreen = false
        }

        super.onCreate(savedInstanceState)
        DukanApplication.ensureFirebaseInitialized(applicationContext)
        enableEdgeToEdge()
        setContent {
            DukanTheme {
                DukanApp()
            }
        }
    }
}
