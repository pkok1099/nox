package com.onlasdan.nox.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.state.NoxSheet

/** Honest HTTPS-only scope note shown on page info when the policy is enabled. */
@Composable
internal fun PageInfoHttpsOnlyScopeRow(sheet: NoxSheet.PageInfoSheet) {
    if (!sheet.httpsOnlyEnabled) {
        return
    }
    NoxRowItem(
        title = stringResource(R.string.https_only_title),
        value = stringResource(R.string.https_only_page_info_scope),
        showChevron = false,
    )
}
