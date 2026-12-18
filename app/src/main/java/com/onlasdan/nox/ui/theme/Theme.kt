package com.onlasdan.nox.ui.theme

import android.content.Context
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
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

private const val OUTLINE_VARIANT_ARGB: Long = 0x1AFFFFFF
private const val ON_ERROR_ARGB: Long = 0xFF2D0D04
private const val DISPLAY_LARGE_LETTER_SPACING_SP = -1.5
private const val DISPLAY_SMALL_LETTER_SPACING_SP = -0.8
private const val HEADLINE_LARGE_LETTER_SPACING_SP = -0.5
private const val HEADLINE_MEDIUM_LETTER_SPACING_SP = -0.4
private const val HEADLINE_SMALL_LETTER_SPACING_SP = -0.3
private const val TITLE_LARGE_LETTER_SPACING_SP = -0.2
private const val TITLE_SMALL_LETTER_SPACING_SP = -0.1
private const val DEFAULT_FONT_SCALE_PERCENT = 100
private const val MIN_FONT_SCALE_PERCENT = 85
private const val MAX_FONT_SCALE_PERCENT = 130
private const val PERCENT_MAX_FLOAT = 100f
private const val DEFAULT_UI_FONT_SCALE_PERCENT = 100

/**
 * The nox palette singleton.
 */
public object NoxPalette {
    private const val ACCENT_ARGB: Long = 0xFFE4572E

    /**
     * The accent.
     */
    public val Accent: Color = Color(ACCENT_ARGB)
    private const val ACCENT_DEEP_ARGB: Long = 0xFFC2410C

    /**
     * The accent deep.
     */
    public val AccentDeep: Color = Color(ACCENT_DEEP_ARGB)
    private const val ACCENT_SOFT_LIGHT_ARGB: Long = 0xFFFDF0EC

    /**
     * The accent soft light.
     */
    public val AccentSoftLight: Color = Color(ACCENT_SOFT_LIGHT_ARGB)
    private const val ACCENT_SOFT_DARK_ARGB: Long = 0xFF2A1A14

    /**
     * The accent soft dark.
     */
    public val AccentSoftDark: Color = Color(ACCENT_SOFT_DARK_ARGB)
    private const val ACCENT_SOFT_TEXT_DARK_ARGB: Long = 0xFFFF8A66

    /**
     * The accent soft text dark.
     */
    public val AccentSoftTextDark: Color = Color(ACCENT_SOFT_TEXT_DARK_ARGB)

    // Instrumen Light
    private const val PAPER_ARGB: Long = 0xFFFFFFFF

    /**
     * The paper.
     */
    public val Paper: Color = Color(PAPER_ARGB)
    private const val SOFT_ARGB: Long = 0xFFF2F3F4

    /**
     * The soft.
     */
    public val Soft: Color = Color(SOFT_ARGB)
    private const val BOARD_ARGB: Long = 0xFFDDE1E4

    /**
     * The board.
     */
    public val Board: Color = Color(BOARD_ARGB)
    private const val HAIR_ARGB: Long = 0xFFC9CED2

    /**
     * The hair.
     */
    public val Hair: Color = Color(HAIR_ARGB)
    private const val DIVIDER_LIGHT_ARGB: Long = 0xFFE6E8EA

    /**
     * The divider light.
     */
    public val DividerLight: Color = Color(DIVIDER_LIGHT_ARGB)
    private const val INK_ARGB: Long = 0xFF191919

    /**
     * The ink.
     */
    public val Ink: Color = Color(INK_ARGB)
    private const val MUTED_LIGHT_ARGB: Long = 0xFF54575B

    /**
     * The muted light.
     */
    public val MutedLight: Color = Color(MUTED_LIGHT_ARGB)

    // Night Mode (Instrumen Dark)
    private const val NIGHT_BG_ARGB: Long = 0xFF17191C

    /**
     * The night bg.
     */
    public val NightBg: Color = Color(NIGHT_BG_ARGB)
    private const val NIGHT_SURFACE_ARGB: Long = 0xFF1E2126

    /**
     * The night surface.
     */
    public val NightSurface: Color = Color(NIGHT_SURFACE_ARGB)
    private const val NIGHT_ELEVATED_ARGB: Long = 0xFF22252A

    /**
     * The night elevated.
     */
    public val NightElevated: Color = Color(NIGHT_ELEVATED_ARGB)
    private const val NIGHT_HAIR_ARGB: Long = 0xFF2E3238

    /**
     * The night hair.
     */
    public val NightHair: Color = Color(NIGHT_HAIR_ARGB)
    private const val NIGHT_BORDER_ARGB: Long = 0xFF33373D

    /**
     * The night border.
     */
    public val NightBorder: Color = Color(NIGHT_BORDER_ARGB)
    private const val NIGHT_INK_ARGB: Long = 0xFFECE9E2

    /**
     * The night ink.
     */
    public val NightInk: Color = Color(NIGHT_INK_ARGB)
    private const val NIGHT_MUTED_ARGB: Long = 0xFF9AA0A6

    /**
     * The night muted.
     */
    public val NightMuted: Color = Color(NIGHT_MUTED_ARGB)

    // Kaca Malam Floating Chrome (Dark translucent frosted glass — leans dark over dark content)
    private const val GLASS_ARGB: Long = 0xFF0E1013

    /**
     * The glass.
     */
    public val Glass: Color = Color(GLASS_ARGB)
    private const val GLASS_FROSTED_PILL_ARGB: Long = 0x730B0C0E

    /**
     * The glass frosted pill.
     */
    public val GlassFrostedPill: Color = Color(GLASS_FROSTED_PILL_ARGB)
    private const val GLASS_FROSTED_SHEET_ARGB: Long = 0x8C0B0C0E

    /**
     * The glass frosted sheet.
     */
    public val GlassFrostedSheet: Color = Color(GLASS_FROSTED_SHEET_ARGB)
    private const val GLASS_TRANSLUCENT_ARGB: Long = 0x800B0C0E

    /**
     * The glass translucent.
     */
    public val GlassTranslucent: Color = Color(GLASS_TRANSLUCENT_ARGB)
    private const val GLASS_MENU_ARGB: Long = 0xFF0E1013

    /**
     * The glass menu.
     */
    public val GlassMenu: Color = Color(GLASS_MENU_ARGB)
    private const val GLASS_BORDER_ARGB: Long = 0x1FFFFFFF

    /**
     * The glass border.
     */
    public val GlassBorder: Color = Color(GLASS_BORDER_ARGB)
    private const val GLASS_SOFT_ARGB: Long = 0x18FFFFFF

    /**
     * The glass soft.
     */
    public val GlassSoft: Color = Color(GLASS_SOFT_ARGB)
    private const val GLASS_MUTED_TEXT_ARGB: Long = 0xFFB9BDC4

    /**
     * The glass muted text.
     */
    public val GlassMutedText: Color = Color(GLASS_MUTED_TEXT_ARGB)
    private const val GLASS_CLOSE_TEXT_ARGB: Long = 0xFFC9CDD3

    /**
     * The glass close text.
     */
    public val GlassCloseText: Color = Color(GLASS_CLOSE_TEXT_ARGB)
    private const val BADGE_ZERO_ARGB: Long = 0xFF6B6F73

    /**
     * The badge zero.
     */
    public val BadgeZero: Color = Color(BADGE_ZERO_ARGB)
}

/**
 * The nox colors.
 */
@Immutable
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

private const val SOFT_SURFACE_ARGB: Long = 0x14FFFFFF
private const val HAIRLINE_ARGB: Long = 0x29FFFFFF
private const val DIVIDER_ARGB: Long = 0x1AFFFFFF

/**
 * The pill glass nox colors.
 */
public val PillGlassNoxColors: NoxColors =
    NoxColors(
        isNight = true,
        background = NoxPalette.Glass,
        surface = NoxPalette.NightElevated,
        softSurface = Color(SOFT_SURFACE_ARGB),
        hairline = Color(HAIRLINE_ARGB),
        divider = Color(DIVIDER_ARGB),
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

private const val ON_PRIMARY_ARGB: Long = 0xFF2D0D04
private const val ON_TERTIARY_ARGB: Long = 0xFF2D0D04

/**
 * The nox dark color scheme.
 */
public val NoxDarkColorScheme: ColorScheme =
    darkColorScheme(
        primary = NoxPalette.AccentSoftTextDark,
        onPrimary = Color(ON_PRIMARY_ARGB),
        primaryContainer = NoxPalette.AccentSoftDark,
        onPrimaryContainer = NoxPalette.AccentSoftTextDark,
        secondary = NoxPalette.Accent,
        onSecondary = Color.White,
        secondaryContainer = NoxPalette.NightElevated,
        onSecondaryContainer = NoxPalette.NightInk,
        tertiary = NoxPalette.AccentSoftTextDark,
        onTertiary = Color(ON_TERTIARY_ARGB),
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
        onError = Color(ON_ERROR_ARGB),
        errorContainer = NoxPalette.AccentSoftDark,
        onErrorContainer = NoxPalette.AccentSoftTextDark,
    )

private const val ON_PRIMARY_ARGB_2: Long = 0xFF2D0D04
private const val ON_TERTIARY_ARGB_2: Long = 0xFF2D0D04

/**
 * The pill glass color scheme.
 */
public val PillGlassColorScheme: ColorScheme =
    darkColorScheme(
        primary = NoxPalette.AccentSoftTextDark,
        onPrimary = Color(ON_PRIMARY_ARGB_2),
        primaryContainer = NoxPalette.AccentSoftDark,
        onPrimaryContainer = NoxPalette.AccentSoftTextDark,
        secondary = NoxPalette.Accent,
        onSecondary = Color.White,
        secondaryContainer = NoxPalette.NightElevated,
        onSecondaryContainer = Color.White,
        tertiary = NoxPalette.AccentSoftTextDark,
        onTertiary = Color(ON_TERTIARY_ARGB_2),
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
        outlineVariant = Color(OUTLINE_VARIANT_ARGB),
        scrim = Color.Black,
        error = NoxPalette.AccentSoftTextDark,
        onError = Color(ON_ERROR_ARGB),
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
                letterSpacing = (DISPLAY_LARGE_LETTER_SPACING_SP).sp,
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
                letterSpacing = (DISPLAY_SMALL_LETTER_SPACING_SP).sp,
            ),
        headlineLarge =
            TextStyle(
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                fontSize = 32.sp,
                lineHeight = 40.sp,
                letterSpacing = (HEADLINE_LARGE_LETTER_SPACING_SP).sp,
            ),
        headlineMedium =
            TextStyle(
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                lineHeight = 30.sp,
                letterSpacing = (HEADLINE_MEDIUM_LETTER_SPACING_SP).sp,
            ),
        headlineSmall =
            TextStyle(
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                lineHeight = 26.sp,
                letterSpacing = (HEADLINE_SMALL_LETTER_SPACING_SP).sp,
            ),
        titleLarge =
            TextStyle(
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                lineHeight = 24.sp,
                letterSpacing = (TITLE_LARGE_LETTER_SPACING_SP).sp,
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
                letterSpacing = (TITLE_SMALL_LETTER_SPACING_SP).sp,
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
public fun noxTypographyFor(fontChoice: String, fontScalePercent: Int = DEFAULT_FONT_SCALE_PERCENT): Typography {
    val family =
        when (fontChoice) {
            "JetBrains Mono" -> JetBrainsMono
            "System Default" -> FontFamily.Default
            else -> PlusJakartaSans
        }

    fun TextStyle.scaled(): TextStyle {
        val scale = (fontScalePercent.coerceIn(MIN_FONT_SCALE_PERCENT, MAX_FONT_SCALE_PERCENT) / PERCENT_MAX_FLOAT)
        return copy(
            fontFamily = family,
            fontSize = fontSize * scale,
            lineHeight = lineHeight * scale,
        )
    }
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
        accentTextOnDark =
            if (isNight) {
                scheme.primary
            } else {
                scheme.inversePrimary
            },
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
    if (!useDynamic) {
        return PillGlassNoxColors
    }
    val darkAccent =
        if (isNight) {
            scheme.primary
        } else {
            scheme.inversePrimary
        }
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
    if (!useDynamic) {
        return PillGlassColorScheme
    }
    val darkPrimary =
        if (isNight) {
            scheme.primary
        } else {
            scheme.inversePrimary
        }
    return dynamicPillGlassColorScheme(scheme, darkPrimary, isNight)
}

/**
 * Builds the dynamic pill-glass color scheme from the base scheme.
 */
private fun dynamicPillGlassColorScheme(
    scheme: ColorScheme,
    darkPrimary: Color,
    isNight: Boolean,
): ColorScheme =
    PillGlassColorScheme.copy(
        primary = darkPrimary,
        onPrimary = scheme.onPrimary,
        primaryContainer = scheme.primaryContainer,
        onPrimaryContainer = scheme.onPrimaryContainer,
        secondary =
            if (isNight) {
                scheme.secondary
            } else {
                darkPrimary
            },
        onSecondary = scheme.onSecondary,
        tertiary =
            if (isNight) {
                scheme.tertiary
            } else {
                darkPrimary
            },
        onTertiary = scheme.onTertiary,
    )

private const val NOX_SPRING_DAMPING_RATIO = 1.0f
private const val NOX_SPRING_STIFFNESS = 220f

/**
 * Single standardized motion scheme for Nox: every spring, spatial and effects,
 * uses damping 1.0 and stiffness 220, so animations feel identical everywhere.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
public val NoxMotionScheme: MotionScheme =
    object : MotionScheme {
        override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> =
            spring(dampingRatio = NOX_SPRING_DAMPING_RATIO, stiffness = NOX_SPRING_STIFFNESS)

        override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> =
            spring(dampingRatio = NOX_SPRING_DAMPING_RATIO, stiffness = NOX_SPRING_STIFFNESS)

        override fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> =
            spring(dampingRatio = NOX_SPRING_DAMPING_RATIO, stiffness = NOX_SPRING_STIFFNESS)

        override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> =
            spring(dampingRatio = NOX_SPRING_DAMPING_RATIO, stiffness = NOX_SPRING_STIFFNESS)

        override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> =
            spring(dampingRatio = NOX_SPRING_DAMPING_RATIO, stiffness = NOX_SPRING_STIFFNESS)

        override fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> =
            spring(dampingRatio = NOX_SPRING_DAMPING_RATIO, stiffness = NOX_SPRING_STIFFNESS)
    }

/**
 * Displays the nox theme.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
public fun NoxTheme(
    nightMode: Boolean = androidx.compose.foundation.isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    fontChoice: String = "Plus Jakarta Sans",
    uiFontScalePercent: Int = DEFAULT_UI_FONT_SCALE_PERCENT,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val useDynamic = dynamicColor
    val colorScheme = dynamicColorSchemeFor(context, useDynamic, nightMode)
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
            motionScheme = NoxMotionScheme,
            typography = typography,
            shapes = NoxShapes,
            content = content,
        )
    }
}

/**
 * Resolves the Material color scheme for the given dynamic and night inputs.
 */
private fun dynamicColorSchemeFor(
    context: Context,
    useDynamic: Boolean,
    nightMode: Boolean,
): ColorScheme =
    when {
        useDynamic && nightMode -> dynamicDarkColorScheme(context)
        useDynamic && !nightMode -> dynamicLightColorScheme(context)
        nightMode -> NoxDarkColorScheme
        else -> NoxLightColorScheme
    }

/**
 * Displays the nox pill glass theme.
 * @param content the content.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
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

/**
 * Displays the nox standard motion theme.
 * @param content the content.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
public fun NoxStandardMotionTheme(content: @Composable () -> Unit) {
    MaterialExpressiveTheme(
        colorScheme = androidx.compose.material3.MaterialTheme.colorScheme,
        motionScheme = NoxMotionScheme,
        typography = androidx.compose.material3.MaterialTheme.typography,
        shapes = androidx.compose.material3.MaterialTheme.shapes,
        content = content,
    )
}
