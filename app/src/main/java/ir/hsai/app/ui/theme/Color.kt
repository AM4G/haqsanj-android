package ir.hsai.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

val Ink = Color(0xFF07141E)
val Ink2 = Color(0xFF0A1924)
val Panel = Color(0xFF0D1C28)
val Panel2 = Color(0xFF102330)
val PanelElevated = Color(0xFF152C3B)
val CardBorder = Color(0x1FFFFFFF)
val CardBorderSubtle = Color(0x14FFFFFF)

val Gold = Color(0xFFCE9F58)
val GoldSoft = Color(0xFFE3C384)
val Green = Color(0xFF0F7A62)

val TextMain = Color(0xFFF8F7F4)
val TextMuted = Color(0xFF9AAAB3)

val Danger = Color(0xFFF0A19E)
val DangerSolid = Color(0xFFD9534F)
val DangerBg = Color(0x22D9534F)

val Success = Color(0xFF5AD2B0)
val SuccessBg = Color(0x220F7A62)

val Warning = Color(0xFFE3C384)
val WarningBg = Color(0x22CE9F58)

val HaqSanjDarkColorScheme = darkColorScheme(
    primary = Gold,
    onPrimary = Ink,
    primaryContainer = Panel2,
    onPrimaryContainer = GoldSoft,
    secondary = Green,
    onSecondary = TextMain,
    secondaryContainer = SuccessBg,
    onSecondaryContainer = Success,
    tertiary = GoldSoft,
    onTertiary = Ink,
    tertiaryContainer = WarningBg,
    onTertiaryContainer = Warning,
    background = Ink,
    onBackground = TextMain,
    surface = Panel,
    onSurface = TextMain,
    surfaceVariant = Panel2,
    onSurfaceVariant = TextMuted,
    surfaceContainerLowest = Ink,
    surfaceContainerLow = Ink2,
    surfaceContainer = Panel,
    surfaceContainerHigh = Panel2,
    surfaceContainerHighest = PanelElevated,
    outline = CardBorder,
    outlineVariant = CardBorderSubtle,
    error = Danger,
    onError = Ink,
    errorContainer = DangerBg,
    onErrorContainer = Danger,
    scrim = Color(0x99030A10)
)
