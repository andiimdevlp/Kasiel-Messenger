package com.kasiel.messenger.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalKasielExtras = staticCompositionLocalOf { KasielLightExtras }

@Composable
fun KasielTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) KasielDarkScheme else KasielLightScheme
    val extras = if (darkTheme) KasielDarkExtras else KasielLightExtras

    CompositionLocalProvider(LocalKasielExtras provides extras) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KasielTypography,
            shapes = KasielShapes,
            content = content,
        )
    }
}

object KasielTheme {
    val extra: KasielExtraColors
        @Composable
        @ReadOnlyComposable
        get() = LocalKasielExtras.current
}
