package com.kasiel.messenger.core.designsystem.component

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * Ajusta os ícones da status bar ao fundo que está atrás dela.
 * Fundo escuro (hero teal, tema escuro) -> ícones claros; fundo claro -> ícones escuros.
 */
@Composable
fun StatusBarIcons(background: Color) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars =
                background.luminance() > 0.5f
        }
    }
}
