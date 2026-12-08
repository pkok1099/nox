package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import com.onlasdan.nox.ui.components.NoxSheetContentBody
import com.onlasdan.nox.ui.state.NoxSheet

/**
 * Values needed by the page info sheet body, grouped so the content-body
 * call fits in an expression-body helper.
 */
internal data class PageInfoSheetBodyScope(
    val sheet: NoxSheet.PageInfoSheet,
    val state: BrowserScreenState,
    val actions: BrowserScreenActions,
)

/**
 * Body of the page info sheet: the sheet content for its page. Expression
 * body so the 21-argument [NoxSheetContentBody] call (23 lines) fits the
 * LongMethod budget with a one-line signature.
 */
@Composable
internal fun ColumnScope.PageInfoSheetContentBody(scope: PageInfoSheetBodyScope) =
    NoxSheetContentBody(
        sheet = scope.sheet,
        initialClearSelection = scope.state.settings.clearDataSelection,
        onDismissTop = scope.actions.onPopMorph,
        onConfirmPadam = scope.actions.onConfirmPadam,
        onConfirmClearOnExit = scope.actions.onConfirmClearOnExit,
        onPickUserAgent = scope.actions.onPickUserAgent,
        onOpenCustomUserAgent = scope.actions.onOpenCustomUserAgent,
        onSaveCustomUserAgent = scope.actions.onSaveCustomUserAgent,
        onPickSearchEngine = scope.actions.onPickSearchEngine,
        onOpenCustomSearchEngine = scope.actions.onOpenCustomSearchEngine,
        onSaveCustomSearchEngine = scope.actions.onSaveCustomSearchEngine,
        onPickHomepage = scope.actions.onPickHomepage,
        onSaveCustomHomepageUrl = scope.actions.onSaveCustomHomepageUrl,
        onPickDownloadManager = scope.actions.onPickDownloadManager,
        onPickDownloadLocation = scope.actions.onPickDownloadLocation,
        onPickVideoPlayer = scope.actions.onPickVideoPlayer,
        onPickAdBlock = scope.actions.onPickAdBlock,
        onPickTextSize = scope.actions.onPickTextSize,
        onPickOrientation = scope.actions.onPickOrientation,
        onPickLanguage = scope.actions.onPickLanguage,
        onPickFont = scope.actions.onPickFont,
    )
