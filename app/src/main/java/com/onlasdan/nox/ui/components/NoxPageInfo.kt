package com.onlasdan.nox.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.state.NoxSheet
import com.onlasdan.nox.ui.theme.LocalNoxColors

/**
 * Content of the report abuse sheet.
 */
@Composable
internal fun ReportAbuseContent(sheet: NoxSheet.ReportAbuseSheet, onDismissTop: () -> Unit) {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    Text(
        text = sheet.url,
        fontSize = 12.sp,
        color = LocalNoxColors.current.muted,
        modifier = Modifier.padding(bottom = 12.dp),
    )
    ReportAbuseRows(sheet = sheet, onDismissTop = onDismissTop)
    NoxRowItem(
        title = "Salin tautan",
        onClick = {
            onDismissTop()
            ext.actions.onCopyText("URL", sheet.url)
        },
    )
}

/**
 * Report and block rows of the report abuse sheet.
 */
@Composable
private fun ReportAbuseRows(sheet: NoxSheet.ReportAbuseSheet, onDismissTop: () -> Unit) {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    NoxRowItem(
        title = "Laporkan ke Google Safe Browsing",
        subtitle = "Buka formulir resmi pelaporan situs berbahaya",
        onClick = {
            onDismissTop()
            ext.actions.onOpenReportSafeBrowsing(sheet.url)
        },
    )
    NoxRowItem(
        title = "Blokir domain ${sheet.domain}",
        subtitle = "Tambahkan ke custom filter Ad blocking",
        onClick = {
            onDismissTop()
            ext.actions.onBlockDomainFromLog(sheet.domain)
        },
    )
}

/**
 * Content of the page info sheet.
 */
@Composable
internal fun PageInfoContent(sheet: NoxSheet.PageInfoSheet, onDismissTop: () -> Unit) {
    if (sheet.domain.isNotBlank() && !sheet.domain.startsWith("nox")) {
        PageInfoSiteAdBlockRow(sheet = sheet)
    }
    PageInfoConnectionRows(sheet = sheet)
    PageInfoOpenAdBlockRow(onDismissTop = onDismissTop)
}

/**
 * Site ad blocking toggle row of the page info sheet.
 */
@Composable
private fun PageInfoSiteAdBlockRow(sheet: NoxSheet.PageInfoSheet) {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    var siteBlockActive by remember(sheet.domain, sheet.isAdBlockActive) {
        mutableStateOf(sheet.isAdBlockActive)
    }
    NoxRowItem(
        title = stringResource(R.string.blocker_site_toggle, sheet.domain),
        subtitle = pageInfoSiteToggleSubtitle(siteBlockActive = siteBlockActive, blockedCount = sheet.blockedCount),
        leadingIcon = Icons.Outlined.Shield,
        showChevron = false,
        onClick = {
            siteBlockActive = !siteBlockActive
            ext.actions.onToggleSiteAdBlocking(sheet.domain)
        },
        toggleChecked = siteBlockActive,
        content = {
            NoxToggleSwitch(
                checked = siteBlockActive,
                onCheckedChange = null,
            )
        },
        modifier = Modifier.testTag("page_info_site_adblock_toggle"),
    )
}

/**
 * Subtitle of the page info site ad blocking toggle.
 */
private fun pageInfoSiteToggleSubtitle(siteBlockActive: Boolean, blockedCount: Int): String =
    if (siteBlockActive) {
        "$blockedCount pelacak/iklan diblokir di tab ini"
    } else {
        "Dijeda untuk situs ini"
    }

/**
 * Connection and page detail rows of the page info sheet.
 */
@Composable
private fun PageInfoConnectionRows(sheet: NoxSheet.PageInfoSheet) {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    NoxRowItem(
        title = pageInfoConnectionTitle(isHttps = sheet.isHttps),
        subtitle = sheet.domain,
        showChevron = false,
    )
    NoxRowItem(title = "Judul halaman", subtitle = sheet.pageTitle, showChevron = false)
    NoxRowItem(
        title = "URL lengkap",
        subtitle = sheet.url,
        showChevron = false,
        onClick = { ext.actions.onCopyText("URL", sheet.url) },
    )
    NoxRowItem(
        title = "Diblokir (tab ini / sesi)",
        value = "${sheet.blockedCount} / ${sheet.sessionBlockedCount}",
        showChevron = false,
    )
}

/**
 * Title of the page info connection row.
 */
private fun pageInfoConnectionTitle(isHttps: Boolean): String =
    if (isHttps) {
        "Koneksi terenkripsi (HTTPS)"
    } else {
        "Koneksi tidak terenkripsi (HTTP)"
    }

/**
 * Open ad blocking settings row of the page info sheet.
 */
@Composable
private fun PageInfoOpenAdBlockRow(onDismissTop: () -> Unit) {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    NoxRowItem(
        title = stringResource(R.string.blocker_open_settings),
        leadingIcon = Icons.Outlined.Shield,
        onClick = {
            onDismissTop()
            ext.actions.onOpenAdBlocking()
        },
        modifier = Modifier.testTag("page_info_open_adblock"),
    )
}

@Composable
internal fun PickerRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalNoxColors.current
    NoxRowItem(
        title = label,
        onClick = onClick,
        content = {
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Terpilih",
                    tint = colors.accentLabel,
                    modifier = Modifier.size(20.dp),
                )
            }
        },
    )
}
