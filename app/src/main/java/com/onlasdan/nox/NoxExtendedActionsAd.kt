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
                viewModel.sheetHandler.pushMorph(MorphSheet.AdBlocking)
            } else {
                deps.navController.navigate(NoxRoute.AdBlocking) { launchSingleTop = true }
            }
        },
        onToggleAdBlocking = viewModel.adBlockingHandler::toggleAdBlocking,
        onToggleBuiltinAdFilters = viewModel.adBlockingHandler::toggleBuiltinAdFilters,
        onAddCustomAdFilter = viewModel.adBlockingHandler::addCustomAdFilter,
        onRemoveCustomAdFilter = viewModel.adBlockingHandler::removeCustomAdFilter,
        onRemoveCosmeticSelector = viewModel.adBlockingHandler::removeCosmeticAdSelector,
    )

internal fun ExtendedFeaturesActions.withAdBlockingBActions(viewModel: BrowserViewModel): ExtendedFeaturesActions =
    copy(
        onAddAdSubscription = viewModel.adFilterSubscriptionHandler::addAdFilterSubscription,
        onToggleAdSubscription = viewModel.adBlockingHandler::toggleAdSubscription,
        onDeleteAdSubscription = viewModel.adBlockingHandler::deleteAdSubscription,
        onUpdateAllAdSubscriptions = viewModel.adFilterSubscriptionHandler::updateAllAdSubscriptions,
        onStartMarkAsAd = viewModel.adBlockingHandler::startMarkAsAd,
        onToggleSiteAdBlocking = viewModel.adBlockingHandler::toggleSiteAdBlocking,
    )

internal fun ExtendedFeaturesActions.withScriptsActions(
    viewModel: BrowserViewModel,
    deps: ExtendedActionsDeps,
): ExtendedFeaturesActions =
    copy(
        onOpenScripts = {
            if (deps.currentIsAtBrowserRoot.value) {
                viewModel.sheetHandler.pushMorph(MorphSheet.Scripts)
            } else {
                deps.navController.navigate(NoxRoute.Scripts) { launchSingleTop = true }
            }
        },
        onToggleScriptsEnabled = viewModel.scriptSettingsHandler::toggleScriptsEnabled,
        onCycleScriptsUpdateInterval = viewModel.scriptSettingsHandler::cycleScriptsUpdateInterval,
        onUpdateAllScripts = viewModel.userScriptHandler::updateAllUserScripts,
        onSaveUserScript = viewModel.userScriptHandler::saveUserScript,
        onToggleUserScript = viewModel.userScriptHandler::toggleUserScript,
        onDeleteUserScript = viewModel.userScriptHandler::deleteUserScript,
    )

internal fun ExtendedFeaturesActions.withTranslateReadAloudActions(
    viewModel: BrowserViewModel,
    deps: ExtendedActionsDeps,
): ExtendedFeaturesActions =
    copy(
        onOpenTranslate = {
            viewModel.sheetHandler.pushSheet(NoxSheet.TranslatePicker(deps.currentSettings.value.translateTargetLang))
        },
        onTranslateToLang = viewModel.pageActionHandler::translateActivePage,
        onStartReadAloud = viewModel.readAloudHandler::startReadAloud,
        onReadAloudPrev = viewModel.readAloudHandler::readAloudPrev,
        onReadAloudTogglePause = viewModel.readAloudHandler::readAloudTogglePause,
        onReadAloudNext = viewModel.readAloudHandler::readAloudNext,
        onReadAloudCycleRate = viewModel.readAloudHandler::readAloudCycleRate,
        onReadAloudStop = viewModel.readAloudHandler::readAloudStop,
    )

internal fun ExtendedFeaturesActions.withSnifferNetworkAActions(
    viewModel: BrowserViewModel,
    deps: ExtendedActionsDeps,
): ExtendedFeaturesActions =
    copy(
        onOpenResourceSniffer = {
            if (deps.currentIsAtBrowserRoot.value) {
                viewModel.sheetHandler.pushMorph(MorphSheet.ResourceSniffer)
            } else {
                deps.navController.navigate(NoxRoute.ResourceSniffer) { launchSingleTop = true }
            }
        },
        onRescanSniffer = viewModel.snifferHandler::rescanSnifferForActiveTab,
        onClearSniffer = viewModel.snifferHandler::clearSniffedResources,
        onToggleShowSnifferButton = viewModel.displaySettingsHandler::toggleShowSnifferButton,
        onDownloadSniffed = viewModel.snifferHandler::downloadSniffedResource,
    )

internal fun ExtendedFeaturesActions.withSnifferNetworkBActions(
    viewModel: BrowserViewModel,
    deps: ExtendedActionsDeps,
): ExtendedFeaturesActions =
    copy(
        onPlaySniffedExternal = { item -> viewModel.mediaPlayerHandler.playMediaExternally(deps.context, item) },
        onOpenNetworkLog = {
            if (deps.currentIsAtBrowserRoot.value) {
                viewModel.sheetHandler.pushMorph(MorphSheet.NetworkLog)
            } else {
                deps.navController.navigate(NoxRoute.NetworkLog) { launchSingleTop = true }
            }
        },
        onClearNetworkLog = viewModel.snifferHandler::clearNetworkLogs,
        onBlockDomainFromLog = { dom -> viewModel.adBlockingHandler.addCustomAdFilter("||$dom^") },
    )

internal fun ExtendedFeaturesActions.withSavedPagesActions(
    viewModel: BrowserViewModel,
    deps: ExtendedActionsDeps,
): ExtendedFeaturesActions =
    copy(
        onSaveActivePageOffline = viewModel.savedPageHandler::saveActivePageOffline,
        onOpenSavedPages = {
            if (deps.currentIsAtBrowserRoot.value) {
                viewModel.sheetHandler.pushMorph(MorphSheet.SavedPages)
            } else {
                deps.navController.navigate(NoxRoute.SavedPages) { launchSingleTop = true }
            }
        },
        onOpenSavedPageFile = viewModel.savedPageHandler::openSavedPageOffline,
        onDeleteSavedPage = viewModel.savedPageHandler::deleteSavedPage,
    )

internal fun ExtendedFeaturesActions.withPasswordsActions(
    viewModel: BrowserViewModel,
    deps: ExtendedActionsDeps,
): ExtendedFeaturesActions =
    copy(
        onSavePassword = viewModel.passwordHandler::savePasswordEntry,
        onDeletePassword = viewModel.passwordHandler::deletePasswordEntry,
        onAddNeverSaveDomain = viewModel.passwordHandler::addNeverSavePasswordDomain,
        onRemoveNeverSaveDomain = viewModel.passwordHandler::removeNeverSavePasswordDomain,
        onImportPasswordsCsv = { uri -> viewModel.backupHandler.importPasswordsCsvFromUri(deps.context, uri) },
        onExportPasswordsCsv = { uri -> viewModel.backupHandler.exportPasswordsCsvToUri(deps.context, uri) },
        onAcceptPendingPassword = viewModel.passwordHandler::acceptPendingPasswordSave,
        onNeverPendingPassword = viewModel.passwordHandler::neverPendingPasswordSave,
        onDismissPendingPassword = viewModel.passwordHandler::dismissPendingPasswordSave,
    )

internal fun ExtendedFeaturesActions.withWebDavBackupActions(
    viewModel: BrowserViewModel,
    deps: ExtendedActionsDeps,
): ExtendedFeaturesActions {
    val backupHandler = viewModel.backupHandler
    val context = deps.context
    return copy(
        onOpenWebDavSync = {
            if (deps.currentIsAtBrowserRoot.value) {
                viewModel.sheetHandler.pushMorph(MorphSheet.WebDavSync)
            } else {
                deps.navController.navigate(NoxRoute.WebDavSync) { launchSingleTop = true }
            }
        },
        onSaveWebDavConfig = backupHandler::saveWebDavConfig,
        onUploadWebDavSync = viewModel.webDavSyncHandler::uploadWebDavSync,
        onDownloadWebDavSync = viewModel.webDavSyncHandler::downloadWebDavSync,
        onConfirmPendingBackupImport = viewModel.webDavSyncHandler::confirmPendingImport,
        onDismissPendingBackupImport = viewModel.webDavSyncHandler::dismissPendingImport,
        onRetryPendingBackupImport = viewModel.webDavSyncHandler::retryPendingImport,
        onConfirmLocalBackupRestore = backupHandler.localRestore::confirm,
        onDismissLocalBackupRestore = backupHandler.localRestore::dismiss,
        onRetryLocalBackupRestore = backupHandler.localRestore::confirm,
        onExportFullBackup = { uri, selection -> backupHandler.exportFullBackupToUri(context, uri, selection) },
        onImportFullBackup = { uri, selection -> backupHandler.importFullBackupFromUri(context, uri, selection) },
    )
}
