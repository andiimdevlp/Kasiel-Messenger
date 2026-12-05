package com.kasiel.messenger.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Tokens do design v3.1 — não usar cores soltas nas telas.

// Claro
val Teal700 = Color(0xFF07766F)
val Teal500 = Color(0xFF0A857D)
val Teal100 = Color(0xFFDFF6F2)
val Teal900 = Color(0xFF066B65)
val Ink = Color(0xFF1B2127)
val Slate = Color(0xFF5F6B75)
val Cloud = Color(0xFFF3F7F8)
val Line = Color(0xFFDCE4E6)
val SurfaceAlt = Color(0xFFEEF3F4)
val Success = Color(0xFF0B7A5A)
val ErrorRed = Color(0xFFB3261E)
val ErrorTint = Color(0xFFFBE9E7)

// Escuro
val DarkBackground = Color(0xFF0F1417)
val DarkSurface = Color(0xFF161C20)
val DarkSurfaceVariant = Color(0xFF1E262B)
val DarkOnSurface = Color(0xFFE6EEF0)
val DarkOnSurfaceVariant = Color(0xFF9BB0B2)
val DarkOutline = Color(0xFF2A3439)
val TealBright = Color(0xFF3ADBC7)
val TealDeep = Color(0xFF094B47)
val DarkSuccess = Color(0xFF4FD1A5)
val DarkError = Color(0xFFF2B8B5)
val DarkErrorTint = Color(0xFF3A1D1D)

val KasielLightScheme = androidx.compose.material3.lightColorScheme(
    primary = Teal700,
    onPrimary = Color.White,
    primaryContainer = Teal100,
    onPrimaryContainer = Teal900,
    secondary = Teal500,
    onSecondary = Color.White,
    secondaryContainer = Teal100,
    onSecondaryContainer = Teal900,
    background = Cloud,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = SurfaceAlt,
    onSurfaceVariant = Slate,
    outline = Line,
    outlineVariant = Color(0xFFE9EEF0),
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorTint,
    onErrorContainer = Color(0xFF410E0B),
)

val KasielDarkScheme = androidx.compose.material3.darkColorScheme(
    primary = TealBright,
    onPrimary = Color(0xFF00332F),
    primaryContainer = Color(0xFF123B38),
    onPrimaryContainer = Color(0xFF7FE7DB),
    secondary = TealBright,
    onSecondary = Color(0xFF00332F),
    secondaryContainer = Color(0xFF123B38),
    onSecondaryContainer = Color(0xFF7FE7DB),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = Color(0xFF232D32),
    error = DarkError,
    onError = Color(0xFF601410),
    errorContainer = DarkErrorTint,
    onErrorContainer = Color(0xFFF9DEDC),
)

/**
 * Cores que o Material 3 não tem papel semântico: hero, bolha enviada, "online".
 * Sempre acessar por [KasielTheme.extra] em vez de importar constantes na tela.
 */
@Immutable
data class KasielExtraColors(
    val success: Color,
    val online: Color,
    val timestampOnBubble: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val bubbleStart: Color,
    val bubbleEnd: Color,
    val warningContainer: Color,
    val warningBorder: Color,
    val onWarning: Color,
)

val KasielLightExtras = KasielExtraColors(
    success = Success,
    online = Success,
    timestampOnBubble = Color(0xFFD7F4EF),
    heroStart = Teal500,
    heroEnd = Teal700,
    bubbleStart = Teal500,
    bubbleEnd = Teal700,
    warningContainer = Color(0xFFFFF4D6),
    warningBorder = Color(0xFFE5C77E),
    onWarning = Color(0xFF5C3D00),
)

val KasielDarkExtras = KasielExtraColors(
    success = DarkSuccess,
    online = DarkSuccess,
    timestampOnBubble = Color(0xFFD7F4EF),
    heroStart = Color(0xFF0E6F69),
    heroEnd = TealDeep,
    bubbleStart = Color(0xFF0F7A73),
    bubbleEnd = Color(0xFF0A5752),
    warningContainer = Color(0xFF2A2114),
    warningBorder = Color(0xFF5C4A1F),
    onWarning = Color(0xFFF0D9A8),
)
