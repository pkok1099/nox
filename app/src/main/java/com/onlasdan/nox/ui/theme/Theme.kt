package com.onlasdan.nox.ui.theme

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R

/**
 * The nox palette singleton.
 */
public object NoxPalette {
    /**
     * The accent.
     */
    public val Accent: Color = Color(0xFFE4572E)
    /**
     * The accent deep.
     */
    public val AccentDeep: Color = Color(0xFFC2410C)
    /**
     * The accent soft light.
     */
    public val AccentSoftLight: Color = Color(0xFFFDF0EC)
    /**
     * The accent soft dark.
     */
    public val AccentSoftDark: Color = Color(0xFF2A1A14)
    /**
     * The accent soft text dark.
     */
    public val AccentSoftTextDark: Color = Color(0xFFFF8A66)

    // Instrumen Light
    /**
     * The paper.
     */
    public val Paper: Color = Color(0xFFFFFFFF)
    /**
     * The soft.
     */
    public val Soft: Color = Color(0xFFF2F3F4)
    /**
     * The board.
     */
    public val Board: Color = Color(0xFFDDE1E4)
    /**
     * The hair.
     */
    public val Hair: Color = Color(0xFFC9CED2)
    /**
     * The divider light.
     */
    public val DividerLight: Color = Color(0xFFE6E8EA)
    /**
     * The ink.
     */
    public val Ink: Color = Color(0xFF191919)
    /**
     * The muted light.
     */
    public val MutedLight: Color = Color(0xFF54575B)

    // Night Mode (Instrumen Dark)
    /**
     * The night bg.
     */
    public val NightBg: Color = Color(0xFF17191C)
    /**
     * The night surface.
     */
    public val NightSurface: Color = Color(0xFF1E2126)
    /**
     * The night elevated.
     */
    public val NightElevated: Color = Color(0xFF22252A)
    /**
     * The night hair.
     */
    public val NightHair: Color = Color(0xFF2E3238)
    /**
     * The night border.
     */
    public val NightBorder: Color = Color(0xFF33373D)
    /**
     * The night ink.
     */
    public val NightInk: Color = Color(0xFFECE9E2)
    /**
     * The night muted.
     */
    public val NightMuted: Color = Color(0xFF9AA0A6)

    // Kaca Malam Floating Chrome (Dark translucent frosted glass — leans dark over dark content)
    /**
     * The glass.
     */
    public val Glass: Color = Color(0xFF0E1013)
    /**
     * The glass frosted pill.
     */
    public val GlassFrostedPill: Color = Color(0x730B0C0E)
    /**
     * The glass frosted sheet.
     */
    public val GlassFrostedSheet: Color = Color(0x8C0B0C0E)
    /**
     * The glass translucent.
     */
    public val GlassTranslucent: Color = Color(0x800B0C0E)
    /**
     * The glass menu.
     */
    public val GlassMenu: Color = Color(0xFF0E1013)
    /**
     * The glass border.
     */
    public val GlassBorder: Color = Color(0x1FFFFFFF)
    /**
     * The glass soft.
     */
    public val GlassSoft: Color = Color(0x18FFFFFF)
    /**
     * The glass muted text.
     */
    public val GlassMutedText: Color = Color(0xFFB9BDC4)
    /**
     * The glass close text.
     */
    public val GlassCloseText: Color = Color(0xFFC9CDD3)
    /**
     * The badge zero.
     */
    public val BadgeZero: Color = Color(0xFF6B6F73)
}

@Immutable
/**
 * The nox colors.
 */
public data class NoxColors(
    /**
     * Whether it is night.
     */
    val isNight: Boolean,
    /**
     * The background of the nox colors.
     */
    val background: Color,
    /**
     * The surface of the nox colors.
     */
    val surface: Color,
    /**
     * The soft surface of the nox colors.
     */
    val softSurface: Color,
    /**
     * The hairline of the nox colors.
     */
    val hairline: Color,
    /**
     * The divider of the nox colors.
     */
    val divider: Color,
    /**
     * The ink of the nox colors.
     */
    val ink: Color,
    /**
     * The muted of the nox colors.
     */
    val muted: Color,
    /**
     * The accent of the nox colors.
     */
    val accent: Color,
    /**
     * The accent deep of the nox colors.
     */
    val accentDeep: Color,
    /**
     * The accent label of the nox colors.
     */
    val accentLabel: Color,
    /**
     * The accent soft of the nox colors.
     */
    val accentSoft: Color,
    /**
     * The accent text on dark of the nox colors.
     */
    val accentTextOnDark: Color,
    /**
     * The glass of the nox colors.
     */
    val glass: Color,
    /**
     * The glass border of the nox colors.
     */
    val glassBorder: Color,
    /**
     * The glass soft of the nox colors.
     */
    val glassSoft: Color,
    /**
     * The menu surface of the nox colors.
     */
    val menuSurface: Color,
)

/**
 * The light nox colors.
 */
public val LightNoxColors: NoxColors =
    NoxColors(
        isNight = false,
        background = NoxPalette.Paper,
        surface = NoxPalette.Paper,
        softSurface = NoxPalette.Soft,
        hairline = NoxPalette.Hair,
        divider = NoxPalette.DividerLight,
        ink = NoxPalette.Ink,
        muted = NoxPalette.MutedLight,
        accent = NoxPalette.Accent,
        accentDeep = NoxPalette.AccentDeep,
        accentLabel = NoxPalette.AccentDeep,
        accentSoft = NoxPalette.AccentSoftLight,
        accentTextOnDark = NoxPalette.AccentSoftTextDark,
        glass = NoxPalette.GlassTranslucent,
        glassBorder = NoxPalette.GlassBorder,
        glassSoft = NoxPalette.GlassSoft,
        menuSurface = NoxPalette.GlassMenu,
    )

/**
 * The night nox colors.
 */
public val NightNoxColors: NoxColors =
    NoxColors(
        isNight = true,
        background = NoxPalette.NightBg,
        surface = NoxPalette.NightSurface,
        softSurface = NoxPalette.NightElevated,
        hairline = NoxPalette.NightBorder,
        divider = NoxPalette.NightHair,
        ink = NoxPalette.NightInk,
        muted = NoxPalette.NightMuted,
        accent = NoxPalette.Accent,
        accentDeep = NoxPalette.AccentDeep,
        accentLabel = NoxPalette.AccentSoftTextDark,
        accentSoft = NoxPalette.AccentSoftDark,
        accentTextOnDark = NoxPalette.AccentSoftTextDark,
        glass = NoxPalette.GlassTranslucent,
        glassBorder = NoxPalette.GlassBorder,
        glassSoft = NoxPalette.GlassSoft,
        menuSurface = NoxPalette.GlassMenu,
    )

/**
 * The pill glass nox colors.
 */
public val PillGlassNoxColors: NoxColors =
    NoxColors(
        isNight = true,
        background = NoxPalette.Glass,
        surface = NoxPalette.NightElevated,
        softSurface = Color(0x14FFFFFF),
        hairline = Color(0x29FFFFFF),
        divider = Color(0x1AFFFFFF),
        ink = Color.White,
        muted = NoxPalette.GlassMutedText,
        accent = NoxPalette.Accent,
        accentDeep = NoxPalette.AccentDeep,
        accentLabel = NoxPalette.AccentSoftTextDark,
        accentSoft = NoxPalette.AccentSoftDark,
        accentTextOnDark = NoxPalette.AccentSoftTextDark,
        glass = NoxPalette.Glass,
        glassBorder = NoxPalette.GlassBorder,
        glassSoft = NoxPalette.GlassSoft,
        menuSurface = NoxPalette.GlassMenu,
    )

/**
 * The local nox colors.
 */
public val LocalNoxColors: ProvidableCompositionLocal<NoxColors> = staticCompositionLocalOf { LightNoxColors }
/**
 * The local dynamic color active.
 */
public val LocalDynamicColorActive: ProvidableCompositionLocal<Boolean> = staticCompositionLocalOf { false }

/**
 * The plus jakarta sans.
 */
public val PlusJakartaSans: FontFamily =
    FontFamily(
        Font(R.font.plus_jakarta_sans, FontWeight.Normal),
        Font(R.font.plus_jakarta_sans, FontWeight.Medium),
        Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
        Font(R.font.plus_jakarta_sans, FontWeight.Bold),
        Font(R.font.plus_jakarta_sans, FontWeight.ExtraBold),
    )

/**
 * The jet brains mono.
 */
public val JetBrainsMono: FontFamily =
    FontFamily(
        Font(R.font.jetbrains_mono, FontWeight.Normal),
        Font(R.font.jetbrains_mono, FontWeight.Medium),
    )

private val NoxLightColorScheme =
    lightColorScheme(
        primary = NoxPalette.AccentDeep,
        onPrimary = Color.White,
        primaryContainer = NoxPalette.AccentSoftLight,
        onPrimaryContainer = NoxPalette.AccentDeep,
        secondary = NoxPalette.Accent,
        onSecondary = Color.White,
        secondaryContainer = NoxPalette.Soft,
        onSecondaryContainer = NoxPalette.Ink,
        tertiary = NoxPalette.AccentDeep,
        onTertiary = Color.White,
        tertiaryContainer = NoxPalette.AccentSoftLight,
        onTertiaryContainer = NoxPalette.AccentDeep,
        background = NoxPalette.Paper,
        onBackground = NoxPalette.Ink,
        surface = NoxPalette.Paper,
        onSurface = NoxPalette.Ink,
        surfaceVariant = NoxPalette.Soft,
        onSurfaceVariant = NoxPalette.MutedLight,
        surfaceContainerLowest = NoxPalette.Paper,
        surfaceContainerLow = NoxPalette.Paper,
        surfaceContainer = NoxPalette.Soft,
        surfaceContainerHigh = NoxPalette.Soft,
        surfaceContainerHighest = NoxPalette.Board,
        inverseSurface = NoxPalette.NightSurface,
        inverseOnSurface = NoxPalette.NightInk,
        inversePrimary = NoxPalette.AccentSoftTextDark,
        outline = NoxPalette.Hair,
        outlineVariant = NoxPalette.DividerLight,
        scrim = Color.Black,
        error = NoxPalette.AccentDeep,
        onError = Color.White,
        errorContainer = NoxPalette.AccentSoftLight,
        onErrorContainer = NoxPalette.AccentDeep,
    )

/**
 * The nox dark color scheme.
 */
public val NoxDarkColorScheme: ColorScheme =
    darkColorScheme(
        primary = NoxPalette.AccentSoftTextDark,
        onPrimary = Color(0xFF2D0D04),
        primaryContainer = NoxPalette.AccentSoftDark,
        onPrimaryContainer = NoxPalette.AccentSoftTextDark,
        secondary = NoxPalette.Accent,
        onSecondary = Color.White,
        secondaryContainer = NoxPalette.NightElevated,
        onSecondaryContainer = NoxPalette.NightInk,
        tertiary = NoxPalette.AccentSoftTextDark,
        onTertiary = Color(0xFF2D0D04),
        tertiaryContainer = NoxPalette.AccentSoftDark,
        onTertiaryContainer = NoxPalette.AccentSoftTextDark,
        background = NoxPalette.NightBg,
        onBackground = NoxPalette.NightInk,
        surface = NoxPalette.NightSurface,
        onSurface = NoxPalette.NightInk,
        surfaceVariant = NoxPalette.NightElevated,
        onSurfaceVariant = NoxPalette.NightMuted,
        surfaceContainerLowest = NoxPalette.NightBg,
        surfaceContainerLow = NoxPalette.NightBg,
        surfaceContainer = NoxPalette.NightSurface,
        surfaceContainerHigh = NoxPalette.NightElevated,
        surfaceContainerHighest = NoxPalette.NightElevated,
        inverseSurface = NoxPalette.Paper,
        inverseOnSurface = NoxPalette.Ink,
        inversePrimary = NoxPalette.AccentDeep,
        outline = NoxPalette.NightBorder,
        outlineVariant = NoxPalette.NightHair,
        scrim = Color.Black,
        error = NoxPalette.AccentSoftTextDark,
        onError = Color(0xFF2D0D04),
        errorContainer = NoxPalette.AccentSoftDark,
        onErrorContainer = NoxPalette.AccentSoftTextDark,
    )

/**
 * The pill glass color scheme.
 */
public val PillGlassColorScheme: ColorScheme =
    darkColorScheme(
        primary = NoxPalette.AccentSoftTextDark,
        onPrimary = Color(0xFF2D0D04),
        primaryContainer = NoxPalette.AccentSoftDark,
        onPrimaryContainer = NoxPalette.AccentSoftTextDark,
        secondary = NoxPalette.Accent,
        onSecondary = Color.White,
        secondaryContainer = NoxPalette.NightElevated,
        onSecondaryContainer = Color.White,
        tertiary = NoxPalette.AccentSoftTextDark,
        onTertiary = Color(0xFF2D0D04),
        tertiaryContainer = NoxPalette.AccentSoftDark,
        onTertiaryContainer = NoxPalette.AccentSoftTextDark,
        background = NoxPalette.Glass,
        onBackground = Color.White,
        surface = NoxPalette.NightElevated,
        onSurface = Color.White,
        surfaceVariant = NoxPalette.NightElevated,
        onSurfaceVariant = NoxPalette.GlassMutedText,
        surfaceContainerLowest = NoxPalette.GlassMenu,
        surfaceContainerLow = NoxPalette.Glass,
        surfaceContainer = NoxPalette.NightElevated,
        surfaceContainerHigh = NoxPalette.NightElevated,
        surfaceContainerHighest = NoxPalette.NightElevated,
        inverseSurface = NoxPalette.Paper,
        inverseOnSurface = NoxPalette.Ink,
        inversePrimary = NoxPalette.AccentDeep,
        outline = NoxPalette.GlassBorder,
        outlineVariant = Color(0x1AFFFFFF),
        scrim = Color.Black,
        error = NoxPalette.AccentSoftTextDark,
        onError = Color(0xFF2D0D04),
        errorContainer = NoxPalette.AccentSoftDark,
        onErrorContainer = NoxPalette.AccentSoftTextDark,
    )

/**
 * The nox typography.
 */
public val NoxTypography: Typography =
    Typography(
        displayLarge =
            TextStyle(
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 48.sp,
                lineHeight = 52.sp,
                letterSpacing = (-1.5).sp,
            ),
        displayMedium =
            TextStyle(
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 45.sp,
                lineHeight = 52.sp,
                letterSpacing = (-1.0).sp,
            ),
        displaySmall =
            TextStyle(
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 36.sp,
                lineHeight = 44.sp,
                letterSpacing = (-0.8).sp,
            ),
        headlineLarge =
            TextStyle(
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                fontSize = 32.sp,
                lineHeight = 40.sp,
                letterSpacing = (-0.5).sp,
            ),
        headlineMedium =
            TextStyle(
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                lineHeight = 30.sp,
                letterSpacing = (-0.4).sp,
            ),
        headlineSmall =
            TextStyle(
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                lineHeight = 26.sp,
                letterSpacing = (-0.3).sp,
            ),
        titleLarge =
            TextStyle(
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                lineHeight = 24.sp,
                letterSpacing = (-0.2).sp,
            ),
        titleMedium =
            TextStyle(
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                lineHeight = 22.sp,
            ),
        titleSmall =
            TextStyle(
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                letterSpacing = (-0.1).sp,
            ),
        bodyLarge =
            TextStyle(
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
                lineHeight = 22.sp,
            ),
        bodyMedium =
            TextStyle(
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                lineHeight = 20.sp,
            ),
        bodySmall =
            TextStyle(
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                lineHeight = 16.sp,
            ),
        labelLarge =
            TextStyle(
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                lineHeight = 18.sp,
            ),
        labelSmall =
            TextStyle(
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                lineHeight = 16.sp,
            ),
    )

/**
 * The nox shapes.
 */
public val NoxShapes: Shapes =
    Shapes(
        extraSmall = RoundedCornerShape(4.dp),
        small = RoundedCornerShape(4.dp),
        medium = RoundedCornerShape(4.dp),
        large = RoundedCornerShape(4.dp),
        extraLarge = RoundedCornerShape(4.dp),
    )

/**
 * Returns the nox typography for.
 * @param fontChoice the font choice.
 * @param fontScalePercent the font scale percent.
 * @return the typography for.
 */
public fun noxTypographyFor(fontChoice: String, fontScalePercent: Int = 100): Typography {
    val family =
        when (fontChoice) {
            "JetBrains Mono" -> JetBrainsMono
            "System Default" -> FontFamily.Default
            else -> PlusJakartaSans
        }
    val scale = (fontScalePercent.coerceIn(85, 130) / 100f)

    fun TextStyle.scaled(): TextStyle =
        copy(
            fontFamily = family,
            fontSize = fontSize * scale,
            lineHeight = lineHeight * scale,
        )
    return Typography(
        displayLarge = NoxTypography.displayLarge.scaled(),
        displayMedium = NoxTypography.displayMedium.scaled(),
        displaySmall = NoxTypography.displaySmall.scaled(),
        headlineLarge = NoxTypography.headlineLarge.scaled(),
        headlineMedium = NoxTypography.headlineMedium.scaled(),
        headlineSmall = NoxTypography.headlineSmall.scaled(),
        titleLarge = NoxTypography.titleLarge.scaled(),
        titleMedium = NoxTypography.titleMedium.scaled(),
        titleSmall = NoxTypography.titleSmall.scaled(),
        bodyLarge = NoxTypography.bodyLarge.scaled(),
        bodyMedium = NoxTypography.bodyMedium.scaled(),
        bodySmall = NoxTypography.bodySmall.scaled(),
        labelLarge = NoxTypography.labelLarge.scaled(),
        labelSmall = NoxTypography.labelSmall.scaled(),
    )
}

private fun noxColorsFromScheme(scheme: ColorScheme, isNight: Boolean): NoxColors =
    NoxColors(
        isNight = isNight,
        background = scheme.background,
        surface = scheme.surface,
        softSurface = scheme.surfaceContainer,
        hairline = scheme.outline,
        divider = scheme.outlineVariant,
        ink = scheme.onSurface,
        muted = scheme.onSurfaceVariant,
        accent = scheme.primary,
        accentDeep = scheme.primary,
        accentLabel = scheme.primary,
        accentSoft = scheme.primaryContainer,
        accentTextOnDark = if (isNight) { scheme.primary } else { scheme.inversePrimary },
        glass = NoxPalette.GlassTranslucent,
        glassBorder = NoxPalette.GlassBorder,
        glassSoft = NoxPalette.GlassSoft,
        menuSurface = NoxPalette.GlassMenu,
    )

/**
 * Performs the pill glass colors for operation.
 */
public fun pillGlassColorsFor(
    scheme: ColorScheme,
    useDynamic: Boolean,
    isNight: Boolean,
): NoxColors {
    if (!useDynamic) { return PillGlassNoxColors }
    val darkAccent = if (isNight) { scheme.primary } else { scheme.inversePrimary }
    return PillGlassNoxColors.copy(
        accent = darkAccent,
        accentDeep = scheme.primary,
        accentLabel = darkAccent,
        accentSoft = scheme.primaryContainer,
        accentTextOnDark = darkAccent,
    )
}

/**
 * Performs the pill glass color scheme for operation.
 */
public fun pillGlassColorSchemeFor(
    scheme: ColorScheme,
    useDynamic: Boolean,
    isNight: Boolean,
): ColorScheme {
    if (!useDynamic) { return PillGlassColorScheme }
    val darkPrimary = if (isNight) { scheme.primary } else { scheme.inversePrimary }
    return PillGlassColorScheme.copy(
        primary = darkPrimary,
        onPrimary = scheme.onPrimary,
        primaryContainer = scheme.primaryContainer,
        onPrimaryContainer = scheme.onPrimaryContainer,
        secondary = if (isNight) { scheme.secondary } else { darkPrimary },
        onSecondary = scheme.onSecondary,
        tertiary = if (isNight) { scheme.tertiary } else { darkPrimary },
        onTertiary = scheme.onTertiary,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
/**
 * Displays the nox theme.
 */
public fun NoxTheme(
    nightMode: Boolean = androidx.compose.foundation.isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    fontChoice: String = "Plus Jakarta Sans",
    uiFontScalePercent: Int = 100,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val useDynamic = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val colorScheme =
        when {
            useDynamic && nightMode -> dynamicDarkColorScheme(context)
            useDynamic && !nightMode -> dynamicLightColorScheme(context)
            nightMode -> NoxDarkColorScheme
            else -> NoxLightColorScheme
        }
    val noxColors =
        when {
            useDynamic -> noxColorsFromScheme(colorScheme, isNight = nightMode)
            nightMode -> NightNoxColors
            else -> LightNoxColors
        }
    val typography = noxTypographyFor(fontChoice, uiFontScalePercent)

    CompositionLocalProvider(
        LocalNoxColors provides noxColors,
        LocalDynamicColorActive provides useDynamic,
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            typography = typography,
            shapes = NoxShapes,
            content = content,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
/**
 * Displays the nox pill glass theme.
 * @param content the content.
 */
public fun NoxPillGlassTheme(content: @Composable () -> Unit) {
    val dynamicActive = LocalDynamicColorActive.current
    val isNight = LocalNoxColors.current.isNight
    val outerScheme = androidx.compose.material3.MaterialTheme.colorScheme
    val pillColors = pillGlassColorsFor(outerScheme, dynamicActive, isNight)
    val pillScheme = pillGlassColorSchemeFor(outerScheme, dynamicActive, isNight)
    CompositionLocalProvider(LocalNoxColors provides pillColors) {
        MaterialExpressiveTheme(
            colorScheme = pillScheme,
            motionScheme = androidx.compose.material3.MaterialTheme.motionScheme,
            typography = androidx.compose.material3.MaterialTheme.typography,
            shapes = androidx.compose.material3.MaterialTheme.shapes,
            content = content,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
/**
 * Displays the nox standard motion theme.
 * @param content the content.
 */
public fun NoxStandardMotionTheme(content: @Composable () -> Unit) {
    MaterialExpressiveTheme(
        colorScheme = androidx.compose.material3.MaterialTheme.colorScheme,
        motionScheme = MotionScheme.standard(),
        typography = androidx.compose.material3.MaterialTheme.typography,
        shapes = androidx.compose.material3.MaterialTheme.shapes,
        content = content,
    )
}
