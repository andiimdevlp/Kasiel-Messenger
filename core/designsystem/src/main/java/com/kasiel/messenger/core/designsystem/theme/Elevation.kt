package com.kasiel.messenger.core.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Sombra de cartão. No tema escuro a sombra preta vira um halo; nesse caso usamos 0dp.
 */
@Composable
fun kasielElevation(): Dp =
    if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) 0.dp else 2.dp
