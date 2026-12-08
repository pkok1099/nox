@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.AddToHomeScreen
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.onlasdan.nox.ui.theme.NoxPalette

/** Renders the label text of a menu grid tile. */
@Composable
internal fun MenuTileLabelText(label: String) {
    Text(
        text = displayLabelForMenuItem(label),
        color = Color.White.copy(alpha = 0.88f),
        fontSize = 11.sp,
        lineHeight = 13.sp,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
    )
}

/** Computes the offset of the menu drag tooltip. */
private fun Density.menuTooltipOffset(state: MenuPanelState): IntOffset {
    val centerX = state.activeTooltipOffset.x + state.activeTooltipSize.width / 2
    val y = (state.activeTooltipOffset.y - 40.dp.roundToPx()).coerceAtLeast(0)
    return IntOffset((centerX - 48.dp.roundToPx()).coerceAtLeast(0), y)
}

/** Renders the drag tooltip of the menu grid. */
@Composable
internal fun MenuGridTooltip(state: MenuPanelState) {
    val tooltipLabel = state.activeTooltipLabel ?: return
    Surface(
        color = NoxPalette.NightElevated,
        contentColor = Color.White,
        shape = RoundedCornerShape(4.dp),
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
        modifier = Modifier.offset { menuTooltipOffset(state) }.zIndex(DRAGGING_Z_INDEX),
    ) {
        Text(
            text = tooltipLabel,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

/** Tile dengan dot status (toggle) vs tile biasa — dipakai contentType grid + item. */
internal fun isToggleMenuItem(label: String): Boolean =
    label == TOGGLE_LABEL_NIGHT_MODE ||
        label == TOGGLE_LABEL_DESKTOP_SITE ||
        label == TOGGLE_LABEL_INCOGNITO_MODE ||
        label == TOGGLE_LABEL_SHOW_IMAGES ||
        label == TOGGLE_LABEL_AD_BLOCKING ||
        label == TOGGLE_LABEL_GAME_MODE ||
        label == TOGGLE_LABEL_READ_ALOUD

/** Label pendek untuk grid menu (kunci item tetap label penuh, hanya tampilan dipendekkan). */
private fun displayLabelForMenuItem(label: String): String =
    when (label) {
        "Add to home screen" -> "Add to home"
        MENU_ITEM_SITE_CONFIGURATION -> "Site config"
        else -> label
    }

/** Icons of the menu items by label. */
private val MENU_ICONS: Map<String, ImageVector> =
    mapOf(
        TOGGLE_LABEL_NIGHT_MODE to Icons.Outlined.DarkMode,
        "Bookmarks" to Icons.Outlined.BookmarkBorder,
        "History" to Icons.Outlined.History,
        "Downloads" to Icons.Outlined.Download,
        TOGGLE_LABEL_INCOGNITO_MODE to Icons.Outlined.VisibilityOff,
        "Share" to Icons.Outlined.Share,
        "Add bookmark" to Icons.Outlined.AddCircleOutline,
        "Add favorite" to Icons.Outlined.StarOutline,
        TOGGLE_LABEL_DESKTOP_SITE to Icons.Outlined.DesktopWindows,
        "Tools" to Icons.Outlined.Build,
        "Settings" to Icons.Outlined.Settings,
        "Find in page" to Icons.Outlined.Search,
        "Translate" to Icons.Outlined.Translate,
        "View source" to Icons.Outlined.Code,
        "Scripts" to Icons.Outlined.Code,
        TOGGLE_LABEL_SHOW_IMAGES to Icons.Outlined.Image,
        "Resource sniffer" to Icons.Outlined.Layers,
        "User-agent" to Icons.Outlined.Devices,
        "Network log" to Icons.Outlined.Terminal,
        MENU_ITEM_SITE_CONFIGURATION to Icons.Outlined.Tune,
        TOGGLE_LABEL_READ_ALOUD to Icons.AutoMirrored.Outlined.VolumeUp,
        "Reload" to Icons.Outlined.Refresh,
        "Reader mode" to Icons.Outlined.Book,
        "AI" to Icons.Outlined.AutoAwesome,
        "Save" to Icons.Outlined.Save,
        "Saved pages" to Icons.Outlined.Bookmarks,
        "Text size" to Icons.Outlined.FormatSize,
        "Print/PDF" to Icons.Outlined.Print,
        "Add to home screen" to Icons.AutoMirrored.Outlined.AddToHomeScreen,
        "Customize menu" to Icons.Outlined.DashboardCustomize,
        "Open with" to Icons.AutoMirrored.Outlined.OpenInNew,
        "Report abuse" to Icons.Outlined.Flag,
        "Full-screen" to Icons.Outlined.Fullscreen,
        "Mark as ad" to Icons.Outlined.Block,
        TOGGLE_LABEL_AD_BLOCKING to Icons.Outlined.Shield,
        "Orientation" to Icons.Outlined.ScreenRotation,
        "Clear data" to Icons.Outlined.DeleteSweep,
        TOGGLE_LABEL_GAME_MODE to Icons.Outlined.SportsEsports,
    )

/** Returns the icon of a menu item, or a folder icon for unknown items. */
internal fun iconForMenuItem(label: String): ImageVector = MENU_ICONS[label] ?: Icons.Outlined.Folder
