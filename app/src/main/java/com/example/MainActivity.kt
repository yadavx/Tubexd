package com.example

import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ThemeMode
import com.example.ui.StreamVaultApp
import com.example.ui.StreamVaultViewModel
import com.example.ui.theme.CoverPalette
import com.example.ui.theme.DefaultCoverPalette
import com.example.ui.theme.StreamVaultTheme
import com.example.ui.theme.extractCoverPalette
import com.example.ui.theme.rememberAnimatedCoverPalette
import com.example.ui.theme.toColorScheme
import com.example.ui.theme.toHdArtworkUrl

class MainActivity : ComponentActivity() {

    private val viewModel: StreamVaultViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val baseDarkTheme = when (prefs.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> systemDark
            }

            val hdArtworkUrl = remember(uiState.activeMedia?.thumbnailUrl) {
                uiState.activeMedia?.thumbnailUrl.toHdArtworkUrl(targetSize = 1080)
            }
            var extractedCoverPalette by remember { mutableStateOf<CoverPalette?>(null) }

            LaunchedEffect(hdArtworkUrl, baseDarkTheme) {
                if (hdArtworkUrl.isNullOrBlank()) {
                    extractedCoverPalette = null
                    return@LaunchedEffect
                }
                extractedCoverPalette = extractCoverPalette(
                    context = this@MainActivity,
                    imageUrl = hdArtworkUrl,
                    isDark = baseDarkTheme
                )
            }

            // Whenever a song cover palette is active, theme the entire app in the chosen Dark/Light/System polarity
            val useCoverPalette = extractedCoverPalette != null || uiState.activeMedia != null
            val fallbackCover = if (baseDarkTheme) {
                com.example.ui.theme.DefaultDarkCoverPalette
            } else {
                DefaultCoverPalette
            }
            val animatedCoverPalette = rememberAnimatedCoverPalette(
                target = extractedCoverPalette ?: fallbackCover
            )

            LaunchedEffect(baseDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (baseDarkTheme) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    },
                    navigationBarStyle = if (baseDarkTheme) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    }
                )
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !baseDarkTheme
                controller.isAppearanceLightNavigationBars = !baseDarkTheme
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    window.isNavigationBarContrastEnforced = false
                    window.isStatusBarContrastEnforced = false
                }
            }

            StreamVaultTheme(
                darkTheme = baseDarkTheme,
                overrideColorScheme = if (useCoverPalette) animatedCoverPalette.toColorScheme(isDark = baseDarkTheme) else null,
                coverPalette = if (useCoverPalette) animatedCoverPalette else null
            ) {
                StreamVaultApp(
                    viewModel = viewModel,
                    isDarkTheme = baseDarkTheme,
                    onFullscreenChanged = { fullscreen -> applyFullscreen(fullscreen) }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onPause() {
        super.onPause()
        // Keep playing audio-only offline MP3s smoothly or pause video in background if desired
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!sharedText.isNullOrBlank()) {
                viewModel.handleSharedText(sharedText)
            }
        }
    }

    private fun applyFullscreen(fullscreen: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (fullscreen) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}
