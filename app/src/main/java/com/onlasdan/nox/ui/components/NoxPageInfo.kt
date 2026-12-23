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
import androidx.compose.ui.res.pluralStringResource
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
    val clipboardLabel = stringResource(R.string.browser_clipboard_url)
    Text(
        text = sheet.url,
        fontSize = 12.sp,
        color = LocalNoxColors.current.muted,
        modifier = Modifier.padding(bottom = 12.dp),
    )
    ReportAbuseRows(sheet = sheet, onDismissTop = onDismissTop)
    NoxRowItem(
        title = stringResource(R.string.action_copy_link),
        onClick = {
            onDismissTop()
            ext.actions.onCopyText(clipboardLabel, sheet.url)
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
        title = stringResource(R.string.browser_report_safe_browsing),
        subtitle = stringResource(R.string.browser_report_safe_browsing_subtitle),
        onClick = {
            onDismissTop()
            ext.actions.onOpenReportSafeBrowsing(sheet.url)
        },
    )
    NoxRowItem(
        title = stringResource(R.string.browser_block_domain, sheet.domain),
        subtitle = stringResource(R.string.browser_block_domain_subtitle),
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
    PageInfoHttpsOnlyScopeRow(sheet)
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
@Composable
private fun pageInfoSiteToggleSubtitle(siteBlockActive: Boolean, blockedCount: Int): String =
    if (siteBlockActive) {
        pluralStringResource(R.plurals.browser_blocked_tab_count, blockedCount, blockedCount)
    } else {
        stringResource(R.string.browser_paused_for_site)
    }

/**
 * Connection and page detail rows of the page info sheet.
 */
@Composable
private fun PageInfoConnectionRows(sheet: NoxSheet.PageInfoSheet) {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    val clipboardLabel = stringResource(R.string.browser_clipboard_url)
    NoxRowItem(title = pageInfoConnectionTitle(sheet), subtitle = sheet.domain, showChevron = false)
    NoxRowItem(
        title = stringResource(R.string.browser_page_title_label),
        subtitle = sheet.pageTitle,
        showChevron = false,
    )
    NoxRowItem(
        title = stringResource(R.string.browser_full_url_label),
        subtitle = sheet.url,
        showChevron = false,
        onClick = { ext.actions.onCopyText(clipboardLabel, sheet.url) },
    )
    NoxRowItem(
        title = stringResource(R.string.browser_blocked_tab_session),
        value = "${sheet.blockedCount} / ${sheet.sessionBlockedCount}",
        showChevron = false,
    )
}

/**
 * Title of the page info connection row.
 */
@Composable
private fun pageInfoConnectionTitle(sheet: NoxSheet.PageInfoSheet): String {
    val states =
        listOf(
            sheet.blocked to R.string.https_only_indicator_blocked,
            sheet.upgradeFailed to R.string.https_only_indicator_upgrade_failed,
            sheet.sslBypass to R.string.https_only_indicator_ssl_bypass,
            sheet.sslBypassBlocked to R.string.https_only_indicator_ssl_bypass_blocked,
            sheet.isHttps to R.string.browser_connection_https,
            sheet.httpAllowlisted to R.string.https_only_indicator_http_allowlisted,
        )
    val title = states.firstOrNull { it.first }?.second ?: R.string.browser_connection_http
    return stringResource(title)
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
                    contentDescription = stringResource(R.string.browser_selected),
                    tint = colors.accentLabel,
                    modifier = Modifier.size(20.dp),
                )
            }
        },
    )
}
