package vn.id.tdngan.mediamtxdashboard.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class MtxSemanticColors(
    val live: Color,
    val liveContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val accentAlt: Color,
    val accentAltContainer: Color,
    val cardBorder: Color,
    val heroScrimStart: Color,
    val heroScrimEnd: Color,
    val rxColor: Color,
    val txColor: Color,
)

private val DarkSemantic = MtxSemanticColors(
    live = BroadcastEmerald,
    liveContainer = BroadcastEmeraldDim,
    warning = BroadcastAmber,
    warningContainer = BroadcastAmberDim,
    danger = TallyRed,
    dangerContainer = TallyRedDim,
    accentAlt = StreamViolet,
    accentAltContainer = StreamVioletDim,
    cardBorder = ConsoleBorder,
    heroScrimStart = Color(0xE6070C14),
    heroScrimEnd = Color(0x660D1520),
    rxColor = SignalCyan,
    txColor = BroadcastEmerald,
)

private val LightSemantic = MtxSemanticColors(
    live = EmeraldInk,
    liveContainer = EmeraldSoft,
    warning = AmberInk,
    warningContainer = AmberSoft,
    danger = RedInk,
    dangerContainer = RedSoft,
    accentAlt = VioletInk,
    accentAltContainer = VioletSoft,
    cardBorder = StudioBorder,
    heroScrimStart = Color(0xE609121F),
    heroScrimEnd = Color(0x880D1520),
    rxColor = CyanInk,
    txColor = EmeraldInk,
)

val LocalMtxColors = staticCompositionLocalOf { DarkSemantic }

object MtxTheme {
    val colors: MtxSemanticColors
        @Composable
        get() = LocalMtxColors.current
}

private val MtxDarkColorScheme = darkColorScheme(
    primary = SignalCyan,
    onPrimary = VoidObsidian,
    primaryContainer = SignalCyanDark,
    onPrimaryContainer = SignalCyanLight,
    secondary = BroadcastEmerald,
    onSecondary = VoidObsidian,
    secondaryContainer = BroadcastEmeraldDim,
    onSecondaryContainer = BroadcastEmerald,
    tertiary = BroadcastAmber,
    onTertiary = VoidObsidian,
    tertiaryContainer = BroadcastAmberDim,
    onTertiaryContainer = BroadcastAmber,
    error = TallyRed,
    onError = VoidObsidian,
    errorContainer = TallyRedDim,
    onErrorContainer = TallyRed,
    background = VoidObsidian,
    onBackground = TextHighDark,
    surface = SlateNight,
    onSurface = TextHighDark,
    surfaceVariant = ConsoleRaised,
    onSurfaceVariant = TextMedDark,
    surfaceContainerLowest = VoidObsidian,
    surfaceContainerLow = SlateNight,
    surfaceContainer = ConsolePanel,
    surfaceContainerHigh = ConsoleRaised,
    surfaceContainerHighest = Color(0xFF21324A),
    outline = ConsoleBorder,
    outlineVariant = Color(0xFF1D2C40),
)

private val MtxLightColorScheme = lightColorScheme(
    primary = CyanInk,
    onPrimary = StudioWhite,
    primaryContainer = CyanSoft,
    onPrimaryContainer = Color(0xFF00384A),
    secondary = EmeraldInk,
    onSecondary = StudioWhite,
    secondaryContainer = EmeraldSoft,
    onSecondaryContainer = Color(0xFF023E21),
    tertiary = AmberInk,
    onTertiary = StudioWhite,
    tertiaryContainer = AmberSoft,
    onTertiaryContainer = Color(0xFF472900),
    error = RedInk,
    onError = StudioWhite,
    errorContainer = RedSoft,
    onErrorContainer = Color(0xFF4E0817),
    background = StudioPaper,
    onBackground = TextHighLight,
    surface = StudioWhite,
    onSurface = TextHighLight,
    surfaceVariant = StudioSubtle,
    onSurfaceVariant = TextMedLight,
    surfaceContainerLowest = StudioWhite,
    surfaceContainerLow = Color(0xFFF7FAFE),
    surfaceContainer = StudioWhite,
    surfaceContainerHigh = StudioSubtle,
    surfaceContainerHighest = Color(0xFFDCE7F3),
    outline = StudioBorder,
    outlineVariant = Color(0xFFDBE5F0),
)

private val MtxShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MtxDashboardTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) MtxDarkColorScheme else MtxLightColorScheme
    val semantic = if (darkTheme) DarkSemantic else LightSemantic

    CompositionLocalProvider(LocalMtxColors provides semantic) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MtxTypography,
            shapes = MtxShapes,
            content = content,
        )
    }
}
