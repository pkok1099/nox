package com.onlasdan.nox

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.onlasdan.nox.data.local.AppDatabase
import com.onlasdan.nox.data.repository.NoxRepository
import com.onlasdan.nox.data.repository.NoxRepositoryContent
import com.onlasdan.nox.data.repository.NoxRepositoryCore
import com.onlasdan.nox.data.repository.SettingsRepository
import com.onlasdan.nox.i18n.AppLanguage
import com.onlasdan.nox.i18n.AppLanguageStore
import com.onlasdan.nox.i18n.observeLanguageChanges
import com.onlasdan.nox.ui.viewmodel.BrowserViewModel
import com.onlasdan.nox.ui.viewmodel.NoxViewModelFactory
import com.onlasdan.nox.webview.WebViewPool
import java.util.Locale

/** Duplicated string literals extracted as constants. */

internal const val MENU_LABEL_BOOKMARKS = "Bookmarks"

internal const val DOUBLE_BACK_PRESS_WINDOW_MS = 2000L
internal const val MIN_UI_FONT_SCALE_PERCENT = 85
internal const val MAX_UI_FONT_SCALE_PERCENT = 130
internal const val MIN_WEB_TEXT_SIZE_PERCENT = 90
internal const val MAX_WEB_TEXT_SIZE_PERCENT = 125

/**
 * The main activity.
 */
public class MainActivity : ComponentActivity() {
    private val viewModel: BrowserViewModel by viewModels {
        val db = AppDatabase.getInstance(applicationContext)
        val settingsRepo = SettingsRepository.getInstance(applicationContext)
        val repo =
            NoxRepository(
                core =
                    NoxRepositoryCore(
                        settingsRepository = settingsRepo,
                        bookmarkDao = db.bookmarkDao(),
                        historyDao = db.historyDao(),
                        downloadDao = db.downloadDao(),
                        tabDao = db.tabDao(),
                    ),
                content =
                    NoxRepositoryContent(
                        searchHistoryDao = db.searchHistoryDao(),
                        savedPasswordDao = db.savedPasswordDao(),
                        userScriptDao = db.userScriptDao(),
                        savedPageDao = db.savedPageDao(),
                        adFilterSubscriptionDao = db.adFilterSubscriptionDao(),
                        savedPagesDir = java.io.File(applicationContext.filesDir, "saved_pages"),
                    ),
            )
        NoxViewModelFactory(application, repo)
    }

    private val webViewPoolLazy =
        lazy {
            WebViewPool(
                this,
                viewModel.callbacks,
                onWebViewCreated = { viewModel.state.nextLaunchCleanupWebViewGate.markWebViewStart() },
                onWebViewCreationFinished = {
                    viewModel.state.nextLaunchCleanupWebViewGate.markWebViewStartFinished()
                },
            )
        }
    private val webViewPool: WebViewPool by webViewPoolLazy

    /**
     * Coordinates clearing data when the activity leaves the foreground.
     */
    internal val clearOnExit = ClearOnExitCoordinator()
    private val clearOnExitObserver =
        LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> clearOnExit.onStart()
                Lifecycle.Event.ON_RESUME -> clearOnExit.onResume()
                Lifecycle.Event.ON_PAUSE -> clearOnExit.onPause()
                else -> Unit
            }
        }

    override fun attachBaseContext(newBase: Context) {
        val languageTag = AppLanguageStore.readTag(context = newBase)
        Locale.setDefault(AppLanguage.localeForTag(tag = languageTag))
        super.attachBaseContext(AppLanguage.wrap(base = newBase, value = languageTag))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycle.addObserver(clearOnExitObserver)
        enableEdgeToEdge()

        viewModel.webViewPoolHandler.attachWebViewPool(webViewPool)
        handleIncomingIntent(intent = intent, viewModel = viewModel)
        observeLanguageChanges(
            activity = this,
            settingsLoaded = viewModel.settingsLoaded,
            settings = viewModel.state.settings,
        )

        setContent {
            NoxAppContent()
        }
    }

    /**
     * The root composable of the app: state wiring, effects, navigation and overlays.
     */
    @Composable
    private fun NoxAppContent() {
        val theme = rememberNoxAppThemeSettings(viewModel)
        val state = collectNoxAppState(viewModel)
        NoxAppContentBody(NoxAppContentScope(viewModel, webViewPool, this, theme, state))
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent = intent, viewModel = viewModel)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        clearOnExit.onUserLeaveHint()
    }

    override fun onStop() {
        val shouldClear =
            clearOnExit.onStop(
                enabled = viewModel.state.settings.value.clearDataOnExitEnabled,
                isFinishing = isFinishing,
                isChangingConfigurations = isChangingConfigurations,
            )
        if (shouldClear) {
            viewModel.clearDataHandler.clearOnExit()
        }
        super.onStop()
    }

    // Legacy override is required to intercept external launches;
    // the Activity Result API still routes through this method.
    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    override fun startActivityForResult(intent: Intent, requestCode: Int) {
        val external =
            clearOnExit.markExternalIntent(
                intent = intent,
                packageName = packageName,
                packageManager = packageManager,
            )
        try {
            super.startActivityForResult(intent, requestCode)
        } catch (error: ActivityNotFoundException) {
            if (external) {
                clearOnExit.cancelExternalLaunch()
            }
            throw error
        }
    }

    // Legacy override is required to intercept external launches;
    // the Activity Result API still routes through this method.
    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    override fun startActivityForResult(
        intent: Intent,
        requestCode: Int,
        options: Bundle?,
    ) {
        val external =
            clearOnExit.markExternalIntent(
                intent = intent,
                packageName = packageName,
                packageManager = packageManager,
            )
        try {
            super.startActivityForResult(intent, requestCode, options)
        } catch (error: ActivityNotFoundException) {
            if (external) {
                clearOnExit.cancelExternalLaunch()
            }
            throw error
        }
    }

    override fun onDestroy() {
        viewModel.webViewPoolHandler.detachWebViewPool()
        if (webViewPoolLazy.isInitialized()) {
            webViewPool.destroyAll()
        }
        super.onDestroy()
    }
}
