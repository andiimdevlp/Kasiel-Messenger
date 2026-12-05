package com.kasiel.messenger

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kasiel.messenger.core.designsystem.theme.KasielTheme
import com.kasiel.messenger.navigation.KasielRoot
import com.kasiel.messenger.core.designsystem.theme.ThemeMode
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val mode by viewModel.themeMode.collectAsStateWithLifecycle()
            val session by viewModel.session.collectAsStateWithLifecycle()
            val darkTheme = when (mode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            val view = LocalView.current
            if (!view.isInEditMode) {
                SideEffect {
                    val window = (view.context as Activity).window
                    WindowCompat.getInsetsController(window, view).apply {
                        isAppearanceLightNavigationBars = !darkTheme
                    }
                }
            }

            KasielTheme(darkTheme = darkTheme) {
                KasielRoot(
                    session = session,
                    themeMode = mode,
                    onThemeModeChange = viewModel::setThemeMode,
                    versionName = viewModel.appInfo.versionName,
                    onSignOut = viewModel::signOut,
                )
            }
        }
    }
}
