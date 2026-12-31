package com.onlasdan.nox.ui.components

import com.onlasdan.nox.ui.screens.BrowserScreenActions
import com.onlasdan.nox.ui.screens.BrowserScreenState
import com.onlasdan.nox.ui.state.ExtendedFeaturesActions

/** Adds the toolbar and appearance toggle actions to the sheet actions. */
internal fun withToggleActions1(
    sheetActions: MorphSheetContentActions,
    screenActions: BrowserScreenActions,
): MorphSheetContentActions =
    sheetActions.copy(
        onToggleAutoHide = {
            screenActions.onUpdateSettings { it.copy(autoHideToolbars = !it.autoHideToolbars) }
        },
        onToggleTabBar = { screenActions.onUpdateSettings { it.copy(enableTabBar = !it.enableTabBar) } },
        onCycleUrlFieldContent = {
            screenActions.onUpdateSettings { it.copy(urlFieldContent = nextUrlFieldContent(it.urlFieldContent)) }
        },
    )

/** Adds the do-not-track and WebRTC toggle actions to the sheet actions. */
internal fun withToggleActions2(
    sheetActions: MorphSheetContentActions,
    screenActions: BrowserScreenActions,
): MorphSheetContentActions =
    sheetActions.copy(
        onToggleDnt = {
            screenActions.onUpdateSettings {
                it.copy(
                    privacy =
                        it.privacy.copy(
                            doNotTrack = !it.privacy.doNotTrack,
                        ),
                )
            }
        },
        onToggleWebRtc = {
            screenActions.onUpdateSettings {
                it.copy(
                    privacy =
                        it.privacy.copy(
                            disableWebRtc = !it.privacy.disableWebRtc,
                        ),
                )
            }
        },
    )

/** Adds the privacy, password and extended-features toggle actions to the sheet actions. */
internal fun withToggleActions3(
    sheetActions: MorphSheetContentActions,
    screenActions: BrowserScreenActions,
    extActions: ExtendedFeaturesActions,
): MorphSheetContentActions =
    sheetActions.copy(
        onToggleDoNotSell = {
            screenActions.onUpdateSettings {
                it.copy(
                    privacy =
                        it.privacy.copy(
                            doNotSellOrShareData = !it.privacy.doNotSellOrShareData,
                        ),
                )
            }
        },
        onToggleHttpsOnly = screenActions.onToggleHttpsOnly,
        onAddHttpAllowlist = screenActions.onAddHttpAllowlist,
        onRemoveHttpAllowlist = screenActions.onRemoveHttpAllowlist,
        onSetNextLaunchCleanupEnabled = screenActions.onSetNextLaunchCleanupEnabled,
        onSetNextLaunchCleanupIntervalDays = screenActions.onSetNextLaunchCleanupIntervalDays,
        onToggleOfferToSave = {
            screenActions.onUpdateSettings { it.copy(offerToSavePasswords = !it.offerToSavePasswords) }
        },
        onSelectFontFamily = { family -> screenActions.onUpdateSettings { it.copy(fontChoice = family) } },
        onToggleDynamicColor = { extActions.onToggleDynamicColor() },
        onToggleBlurEffect = { extActions.onToggleBlurEffect() },
    )

/** Adds the UI font scale action to the sheet actions. */
internal fun withToggleActions4(
    sheetActions: MorphSheetContentActions,
    screenActions: BrowserScreenActions,
): MorphSheetContentActions =
    sheetActions.copy(
        onUiFontScaleChange = { pct ->
            screenActions.onUpdateSettings {
                it.copy(
                    uiFontScalePercent =
                        pct.coerceIn(
                            MIN_UI_FONT_SCALE_PERCENT,
                            MAX_UI_FONT_SCALE_PERCENT,
                        ),
                )
            }
        },
    )

/** Adds the webpage text size action to the sheet actions. */
internal fun withToggleActions5(
    sheetActions: MorphSheetContentActions,
    screenActions: BrowserScreenActions,
): MorphSheetContentActions =
    sheetActions.copy(
        onWebpageTextSizeChange = { pct ->
            screenActions.onUpdateSettings {
                it.copy(
                    siteConfig =
                        it.siteConfig.copy(
                            textSizePercent =
                                pct.coerceIn(
                                    MIN_TEXT_SIZE_PERCENT,
                                    MAX_TEXT_SIZE_PERCENT,
                                ),
                        ),
                )
            }
        },
    )

/** Builds the sheet content state from the screen state and the displayed sheet. */
internal fun buildSheetContentState(
    state: BrowserScreenState,
    displayedDepth: Int,
    showSettingsBack: Boolean,
): MorphSheetContentState =
    MorphSheetContentState(
        tabs = state.tabs,
        activeTab = state.activeTab,
        tabsFlow = state.tabsFlow,
        activeTabFlow = state.activeTabFlow,
        bookmarks = state.bookmarks,
        history = state.recentHistory,
        downloads = state.downloads,
        settings = state.settings,
        appPreferences = state.appPreferences,
        dnsTestState = state.dnsTestState,
        cacheSizeMb = state.cacheSizeMb,
        isIncognitoNext = state.isIncognitoNext,
        stackDepth = displayedDepth,
        showSettingsBack = showSettingsBack,
    )
