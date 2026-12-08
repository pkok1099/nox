@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.data.model.SiteConfig
import com.onlasdan.nox.ui.state.MorphSheet
import com.onlasdan.nox.ui.state.NoxSheet

internal enum class PillSharedElementKey {
    Container,
}

/**
 * Height of the menu sheet from the number of menu rows.
 */
internal fun menuSheetHeight(availHeight: Dp, activeMenuCount: Int): Dp {
    val menuRows = ((activeMenuCount + MENU_COLUMNS - 1) / MENU_COLUMNS).coerceAtLeast(1)
    val targetMenuHeight = (MENU_BASE_HEIGHT_DP + menuRows * MENU_ROW_HEIGHT_DP + MENU_EXTRA_PADDING_DP).dp
    return targetMenuHeight.coerceIn(320.dp, (availHeight * MENU_SHEET_HEIGHT_FRACTION).coerceIn(340.dp, 540.dp))
}

/**
 * Height of a settings-like sheet.
 */
private fun settingsSheetHeight(availHeight: Dp): Dp =
    (availHeight * SETTINGS_SHEET_HEIGHT_FRACTION).coerceIn(340.dp, 700.dp)

/**
 * Height of the tools sheet.
 */
private fun toolsSheetHeight(availHeight: Dp): Dp = (availHeight * TOOLS_SHEET_HEIGHT_FRACTION).coerceIn(340.dp, 640.dp)

/**
 * Height of a small sheet.
 */
private fun smallSheetHeight(availHeight: Dp): Dp = (availHeight * SMALL_SHEET_HEIGHT_FRACTION).coerceIn(320.dp, 540.dp)

/**
 * Height of a picker sheet by the picked sheet type.
 */
internal fun pickerSheetHeight(sheet: NoxSheet, availHeight: Dp): Dp =
    when (sheet) {
        is NoxSheet.UserAgentPicker,
        is NoxSheet.SearchEnginePicker,
        is NoxSheet.TranslatePicker,
        -> (availHeight * PICKER_SHEET_HEIGHT_FRACTION).coerceIn(320.dp, 520.dp)

        is NoxSheet.ClearOnExit -> (availHeight * CLEAR_ON_EXIT_SHEET_HEIGHT_FRACTION).coerceIn(360.dp, 560.dp)

        is NoxSheet.CustomSearchEngineInput,
        is NoxSheet.PageInfoSheet,
        is NoxSheet.ReportAbuseSheet,
        -> 390.dp

        is NoxSheet.HomepagePicker, is NoxSheet.DownloadManagerPicker, is NoxSheet.DownloadLocationPicker,
        is NoxSheet.RightSidebarPicker, is NoxSheet.AddressBarButtonPicker, is NoxSheet.TabDisplayFormPicker,
        is NoxSheet.VideoPlayerPicker, is NoxSheet.OrientationPicker, is NoxSheet.LanguagePicker,
        is NoxSheet.FontPicker, is NoxSheet.TextSizeQuickPicker,
        -> 360.dp

        is NoxSheet.CustomUserAgentInput,
        is NoxSheet.CustomHomepageUrlInput,
        is NoxSheet.PadamConfirm,
        is NoxSheet.AdBlockingPreview,
        -> 290.dp
    }

/**
 * Height of a non-picker sheet that is neither tabs nor menu.
 */
internal fun morphSheetHeightFor(sheet: MorphSheet, availHeight: Dp): Dp =
    when (sheet) {
        MorphSheet.Settings, MorphSheet.Bookmarks, MorphSheet.History, MorphSheet.Downloads,
        MorphSheet.SavedPages, MorphSheet.ResourceSniffer, MorphSheet.NetworkLog, MorphSheet.AdBlocking,
        MorphSheet.Scripts, MorphSheet.WebDavSync, MorphSheet.SiteConfig, MorphSheet.ReaderMode,
        MorphSheet.Customization, MorphSheet.CustomizeMenu, MorphSheet.CustomizeContextMenu,
        MorphSheet.DnsSettings, MorphSheet.ClearData, MorphSheet.Advanced, MorphSheet.PasswordManager,
        -> settingsSheetHeight(availHeight)

        MorphSheet.Tools -> toolsSheetHeight(availHeight)

        MorphSheet.Toolbars, MorphSheet.Privacy, MorphSheet.ProxySettings,
        MorphSheet.FontSettings, MorphSheet.ThemeSettings, MorphSheet.About,
        -> smallSheetHeight(availHeight)

        else -> settingsSheetHeight(availHeight)
    }
