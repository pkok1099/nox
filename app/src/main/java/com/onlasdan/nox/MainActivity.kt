package com.onlasdan.nox

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import com.onlasdan.nox.data.local.AppDatabase
import com.onlasdan.nox.data.repository.NoxRepository
import com.onlasdan.nox.data.repository.NoxRepositoryContent
import com.onlasdan.nox.data.repository.NoxRepositoryCore
import com.onlasdan.nox.data.repository.SettingsRepository
import com.onlasdan.nox.ui.viewmodel.BrowserViewModel
import com.onlasdan.nox.ui.viewmodel.NoxViewModelFactory
import com.onlasdan.nox.webview.WebViewPool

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

    private val webViewPoolLazy = lazy { WebViewPool(this, viewModel.callbacks) }
    private val webViewPool: WebViewPool by webViewPoolLazy

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        viewModel.webViewPoolHandler.attachWebViewPool(webViewPool)
        handleIncomingIntent(intent)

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
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val uri = intent?.data ?: return
        val scheme = uri.scheme?.lowercase()
        val isViewHttpIntent =
            intent.action == Intent.ACTION_VIEW && (scheme == "http" || scheme == "https")
        if (isViewHttpIntent) {
            viewModel.tabOpenHandler.openOrSwitchToUrl(uri.toString())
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
