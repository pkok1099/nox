package com.onlasdan.nox

import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.ReaderTheme
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.ReaderContent
import androidx.core.graphics.toColorInt

/** The inputs for deciding whether the page behind the system bars is dark. */
internal data class DarkPageInputs(
    /** The view-source HTML, or null when not viewing source. */
    val viewSourceHtml: String?,
    /** The reader content, or null when reader mode is off. */
    val readerContent: ReaderContent?,
    /** The effective settings. */
    val effectiveSettings: NoxSettings,
    /** Whether the current route is the browser root. */
    val isAtBrowserRoot: Boolean,
    /** The active tab, or null when none. */
    val activeTab: BrowserTab?,
)

/** Returns whether the page behind the system bars is dark. */
internal fun computeDarkPageActive(inputs: DarkPageInputs): Boolean =
    when {
        inputs.viewSourceHtml != null -> true
        inputs.readerContent != null -> isDarkReaderTheme(inputs.effectiveSettings)
        inputs.effectiveSettings.nightMode -> true
        isDarkHomepageBackground(inputs) -> true
        else -> false
    }

/** Returns whether the reader theme is a dark theme. */
internal fun isDarkReaderTheme(settings: NoxSettings): Boolean =
    settings.readerTheme == ReaderTheme.GELAP || settings.readerTheme == ReaderTheme.ARANG

/** Returns whether the homepage uses a dark background theme. */
internal fun isDarkHomepageBackground(inputs: DarkPageInputs): Boolean =
    inputs.isAtBrowserRoot &&
        inputs.activeTab?.isHomepage != false &&
        inputs.effectiveSettings.customization.backgroundThemeColor == "Dark"

/** Returns the system bar style for a dark or light page. */
internal fun darkPageSystemBarStyle(darkPageActive: Boolean): SystemBarStyle =
    if (darkPageActive) {
        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
    } else {
        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
    }

/** Applies the system bar styles for a dark or light page. */
@Composable
internal fun DarkPageEffect(darkPageActive: Boolean, activity: ComponentActivity) {
    LaunchedEffect(darkPageActive) {
        val style = darkPageSystemBarStyle(darkPageActive)
        activity.enableEdgeToEdge(
            statusBarStyle = style,
            navigationBarStyle = style,
        )
        activity.window.decorView.setBackgroundColor(
            if (darkPageActive) {
                "#17191C".toColorInt()
            } else {
                android.graphics.Color.WHITE
            },
        )
    }
}
