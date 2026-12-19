package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.ReaderTheme
import kotlinx.coroutines.launch

/**
 * Toggles night mode, dynamic color and reader appearance.
 */
internal class AppearanceSettingsHandler(private val state: BrowserState) {
    /**
     * Toggles the night mode.
     */
    public fun toggleNightMode() {
        state.scope.launch {
            state.repository.updateSettings {
                val currentEffectiveDark =
                    if (it.followSystemDarkMode) {
                        state.systemDarkMode.value
                    } else {
                        it.nightMode
                    }
                it.copy(
                    followSystemDarkMode = false,
                    nightMode = !currentEffectiveDark,
                )
            }
        }
    }

    /**
     * Toggles the follow system dark mode.
     */
    public fun toggleFollowSystemDarkMode() {
        state.scope.launch {
            state.repository.updateSettings {
                val nextFollow = !it.followSystemDarkMode
                it.copy(
                    followSystemDarkMode = nextFollow,
                    nightMode = state.systemDarkMode.value,
                )
            }
        }
    }

    /**
     * Toggles the dynamic color.
     */
    public fun toggleDynamicColor() {
        state.scope.launch {
            state.repository.toggleDynamicColor()
        }
    }

    /**
     * Performs the sync system dark mode operation.
     * @param isSystemDark the is system dark.
     */
    public fun syncSystemDarkMode(isSystemDark: Boolean) {
        if (state.systemDarkMode.value != isSystemDark) {
            state.systemDarkMode.value = isSystemDark
        }
    }

    /**
     * Performs the cycle ui font scale percent operation.
     */
    public fun cycleUiFontScalePercent() {
        val steps =
            listOf(
                FONT_SCALE_STEP_85,
                FONT_SCALE_STEP_95,
                FONT_SCALE_STEP_100,
                FONT_SCALE_STEP_110,
                FONT_SCALE_STEP_120,
                FONT_SCALE_STEP_130,
            )
        val current = state.settings.value.uiFontScalePercent
        val idx = steps.indexOf(current)
        val next = steps[(idx + 1) % steps.size]
        state.scope.launch {
            state.repository.updateSettings { it.copy(uiFontScalePercent = next) }
        }
        state.showToast(state.localizedString(R.string.msg_ui_font_size, next))
    }

    /**
     * Sets the reader theme.
     * @param theme the theme.
     */
    public fun setReaderTheme(theme: ReaderTheme) {
        state.scope.launch {
            state.repository.updateSettings { it.copy(readerTheme = theme) }
        }
    }

    /**
     * Sets the reader text size.
     * @param sizeSp the size sp.
     */
    public fun setReaderTextSize(sizeSp: Int) {
        state.scope.launch {
            state.repository.updateSettings {
                it.copy(readerTextSizeSp = sizeSp.coerceIn(MIN_READER_TEXT_SIZE_SP, MAX_READER_TEXT_SIZE_SP))
            }
        }
    }

    // WebViewCallbacks

    /**
     * Updates the reader custom css.
     * @param css the css.
     */
    public fun updateReaderCustomCss(css: String) {
        state.scope.launch {
            state.repository.updateSettings { it.copy(readerCustomCss = css) }
        }
        state.showToast(
            if (css.isBlank()) {
                state.localizedString(R.string.msg_custom_css_reset)
            } else {
                state.localizedString(R.string.msg_custom_reader_css_saved)
            },
        )
    }
}
