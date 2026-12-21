package com.onlasdan.nox

import android.content.Context
import com.onlasdan.nox.data.repository.AD_BLOCK_CONFIG_SELECTION
import com.onlasdan.nox.ui.screens.AdBlockingScreenActions
import com.onlasdan.nox.ui.viewmodel.BrowserViewModel
import com.onlasdan.nox.ui.viewmodel.nextUpdateInterval

/**
 * Adds the independent filter interval and scoped configuration transfer actions to the
 * ad blocking screen.
 */
internal fun AdBlockingScreenActions.withConfigActions(
    viewModel: BrowserViewModel,
    context: Context,
): AdBlockingScreenActions =
    copy(
        onCycleFilterUpdateInterval = {
            viewModel.state.updateSettings { cfg ->
                cfg.copy(adFilterUpdateInterval = nextUpdateInterval(cfg.adFilterUpdateInterval))
            }
        },
        onExportConfigUri = { uri ->
            viewModel.backupHandler.exportFullBackupToUri(
                context = context,
                uri = uri,
                selection = AD_BLOCK_CONFIG_SELECTION,
            )
        },
        onImportConfigUri = { uri ->
            viewModel.backupHandler.importFullBackupFromUri(
                context = context,
                uri = uri,
                selection = AD_BLOCK_CONFIG_SELECTION,
            )
        },
    )
