package com.onlasdan.nox

import com.onlasdan.nox.ui.state.ExtendedFeaturesActions
import com.onlasdan.nox.ui.state.MorphSheet
import com.onlasdan.nox.ui.state.NoxRoute
import com.onlasdan.nox.ui.state.NoxSheet
import com.onlasdan.nox.ui.viewmodel.BrowserViewModel

internal fun ExtendedFeaturesActions.withAdBlockingAActions(
    viewModel: BrowserViewModel,
    deps: ExtendedActionsDeps,
): ExtendedFeaturesActions =
    copy(
        onOpenAdBlocking = {
            if (deps.currentIsAtBrowserRoot.value) {
                viewModel.pushMorph(MorphSheet.AdBlocking)
            } else {
                deps.navController.navigate(NoxRoute.AdBlocking) { launchSingleTop = true }
            }
        },
        onToggleAdBlocking = viewModel::toggleAdBlocking,
        onToggleBuiltinAdFilters = viewModel::toggleBuiltinAdFilters,
        onAddCustomAdFilter = viewModel::addCustomAdFilter,
        onRemoveCustomAdFilter = viewModel::removeCustomAdFilter,
        onRemoveCosmeticSelector = viewModel::removeCosmeticAdSelector,
    )

internal fun ExtendedFeaturesActions.withAdBlockingBActions(viewModel: BrowserViewModel): ExtendedFeaturesActions =
    copy(
        onAddAdSubscription = viewModel::addAdFilterSubscription,
        onToggleAdSubscription = viewModel::toggleAdSubscription,
        onDeleteAdSubscription = viewModel::deleteAdSubscription,
        onUpdateAllAdSubscriptions = viewModel::updateAllAdSubscriptions,
        onStartMarkAsAd = viewModel::startMarkAsAd,
        onToggleSiteAdBlocking = viewModel::toggleSiteAdBlocking,
    )

internal fun ExtendedFeaturesActions.withScriptsActions(
    viewModel: BrowserViewModel,
    deps: ExtendedActionsDeps,
): ExtendedFeaturesActions =
    copy(
        onOpenScripts = {
            if (deps.currentIsAtBrowserRoot.value) {
                viewModel.pushMorph(MorphSheet.Scripts)
            } else {
                deps.navController.navigate(NoxRoute.Scripts) { launchSingleTop = true }
            }
        },
        onToggleScriptsEnabled = viewModel::toggleScriptsEnabled,
        onCycleScriptsUpdateInterval = viewModel::cycleScriptsUpdateInterval,
        onUpdateAllScripts = viewModel::updateAllUserScripts,
        onSaveUserScript = viewModel::saveUserScript,
        onToggleUserScript = viewModel::toggleUserScript,
        onDeleteUserScript = viewModel::deleteUserScript,
    )

internal fun ExtendedFeaturesActions.withTranslateReadAloudActions(
    viewModel: BrowserViewModel,
    deps: ExtendedActionsDeps,
): ExtendedFeaturesActions =
    copy(
        onOpenTranslate = {
            viewModel.pushSheet(NoxSheet.TranslatePicker(deps.currentSettings.value.translateTargetLang))
        },
        onTranslateToLang = viewModel::translateActivePage,
        onStartReadAloud = viewModel::startReadAloud,
        onReadAloudPrev = viewModel::readAloudPrev,
        onReadAloudTogglePause = viewModel::readAloudTogglePause,
        onReadAloudNext = viewModel::readAloudNext,
        onReadAloudCycleRate = viewModel::readAloudCycleRate,
        onReadAloudStop = viewModel::readAloudStop,
    )

internal fun ExtendedFeaturesActions.withSnifferNetworkAActions(
    viewModel: BrowserViewModel,
    deps: ExtendedActionsDeps,
): ExtendedFeaturesActions =
    copy(
        onOpenResourceSniffer = {
            if (deps.currentIsAtBrowserRoot.value) {
                viewModel.pushMorph(MorphSheet.ResourceSniffer)
            } else {
                deps.navController.navigate(NoxRoute.ResourceSniffer) { launchSingleTop = true }
            }
        },
        onRescanSniffer = viewModel::rescanSnifferForActiveTab,
        onClearSniffer = viewModel::clearSniffedResources,
        onToggleShowSnifferButton = viewModel::toggleShowSnifferButton,
        onDownloadSniffed = viewModel::downloadSniffedResource,
    )

internal fun ExtendedFeaturesActions.withSnifferNetworkBActions(
    viewModel: BrowserViewModel,
    deps: ExtendedActionsDeps,
): ExtendedFeaturesActions =
    copy(
        onPlaySniffedExternal = { item -> viewModel.playMediaExternally(deps.context, item) },
        onOpenNetworkLog = {
            if (deps.currentIsAtBrowserRoot.value) {
                viewModel.pushMorph(MorphSheet.NetworkLog)
            } else {
                deps.navController.navigate(NoxRoute.NetworkLog) { launchSingleTop = true }
            }
        },
        onClearNetworkLog = viewModel::clearNetworkLogs,
        onBlockDomainFromLog = { dom -> viewModel.addCustomAdFilter("||$dom^") },
    )

internal fun ExtendedFeaturesActions.withSavedPagesActions(
    viewModel: BrowserViewModel,
    deps: ExtendedActionsDeps,
): ExtendedFeaturesActions =
    copy(
        onSaveActivePageOffline = viewModel::saveActivePageOffline,
        onOpenSavedPages = {
            if (deps.currentIsAtBrowserRoot.value) {
                viewModel.pushMorph(MorphSheet.SavedPages)
            } else {
                deps.navController.navigate(NoxRoute.SavedPages) { launchSingleTop = true }
            }
        },
        onOpenSavedPageFile = viewModel::openSavedPageOffline,
        onDeleteSavedPage = viewModel::deleteSavedPage,
    )

internal fun ExtendedFeaturesActions.withPasswordsActions(
    viewModel: BrowserViewModel,
    deps: ExtendedActionsDeps,
): ExtendedFeaturesActions =
    copy(
        onSavePassword = viewModel::savePasswordEntry,
        onDeletePassword = viewModel::deletePasswordEntry,
        onAddNeverSaveDomain = viewModel::addNeverSavePasswordDomain,
        onRemoveNeverSaveDomain = viewModel::removeNeverSavePasswordDomain,
        onImportPasswordsCsv = { uri -> viewModel.importPasswordsCsvFromUri(deps.context, uri) },
        onExportPasswordsCsv = { uri -> viewModel.exportPasswordsCsvToUri(deps.context, uri) },
        onAcceptPendingPassword = viewModel::acceptPendingPasswordSave,
        onNeverPendingPassword = viewModel::neverPendingPasswordSave,
        onDismissPendingPassword = viewModel::dismissPendingPasswordSave,
    )

internal fun ExtendedFeaturesActions.withWebDavBackupActions(
    viewModel: BrowserViewModel,
    deps: ExtendedActionsDeps,
): ExtendedFeaturesActions =
    copy(
        onOpenWebDavSync = {
            if (deps.currentIsAtBrowserRoot.value) {
                viewModel.pushMorph(MorphSheet.WebDavSync)
            } else {
                deps.navController.navigate(NoxRoute.WebDavSync) { launchSingleTop = true }
            }
        },
        onSaveWebDavConfig = viewModel::saveWebDavConfig,
        onUploadWebDavSync = viewModel::uploadWebDavSync,
        onDownloadWebDavSync = viewModel::downloadWebDavSync,
        onExportFullBackup = { uri -> viewModel.exportFullBackupToUri(deps.context, uri) },
        onImportFullBackup = { uri -> viewModel.importFullBackupFromUri(deps.context, uri) },
    )
