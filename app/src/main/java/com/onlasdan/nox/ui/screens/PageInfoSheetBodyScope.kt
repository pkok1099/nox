package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import com.onlasdan.nox.ui.components.NoxSheetContentBody
import com.onlasdan.nox.ui.components.SheetConfirmCallbacks
import com.onlasdan.nox.ui.components.SheetContentCallbacks
import com.onlasdan.nox.ui.components.SheetDisplayCallbacks
import com.onlasdan.nox.ui.components.SheetInputCallbacks
import com.onlasdan.nox.ui.components.SheetOptionCallbacks
import com.onlasdan.nox.ui.components.SheetSearchEngineCallbacks
import com.onlasdan.nox.ui.components.SheetUserAgentCallbacks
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
 * Body of the page info sheet: the sheet content for its page.
 */
@Composable
internal fun ColumnScope.PageInfoSheetContentBody(scope: PageInfoSheetBodyScope) =
    NoxSheetContentBody(
        sheet = scope.sheet,
        initialClearSelection = scope.state.settings.clearDataSelection,
        callbacks =
            with(scope.actions) {
                SheetContentCallbacks(
                    confirm = SheetConfirmCallbacks(onPopMorph, onConfirmPadam, onConfirmClearOnExit),
                    userAgent = SheetUserAgentCallbacks(onPickUserAgent, onOpenCustomUserAgent, onSaveCustomUserAgent),
                    searchEngine = SheetSearchEngineCallbacks(onPickSearchEngine, onOpenCustomSearchEngine),
                    inputs = SheetInputCallbacks(onSaveCustomSearchEngine, onSaveCustomHomepageUrl, onPickHomepage),
                    options =
                        SheetOptionCallbacks(
                            onPickDownloadManager,
                            onPickDownloadLocation,
                            onPickVideoPlayer,
                            onPickAdBlock,
                            onPickTextSize,
                        ),
                    display = SheetDisplayCallbacks(onPickOrientation, onPickLanguage, onPickFont),
                )
            },
    )
