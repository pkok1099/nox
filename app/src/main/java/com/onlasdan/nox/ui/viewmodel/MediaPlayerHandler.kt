package com.onlasdan.nox.ui.viewmodel

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.state.SniffedCategory
import com.onlasdan.nox.ui.state.SniffedResource

/**
 * Plays sniffed media with the preferred external player, or a chooser.
 */
internal class MediaPlayerHandler(
    private val localize: (Int) -> String,
    private val getExternalPlayerPref: () -> String,
    private val onToast: (String) -> Unit,
) {
    /**
     * Resolves the mime type for a sniffed media category.
     * @param category the sniffed category.
     */
    private fun mediaMimeForCategory(category: SniffedCategory): String =
        when (category) {
            SniffedCategory.VIDEO -> "video/*"
            SniffedCategory.AUDIO -> "audio/*"
            else -> "*/*"
        }

    /**
     * Resolves the external player package for a player preference.
     * @param pref the external player preference.
     */
    private fun externalPlayerPackage(pref: String): String? =
        when (pref) {
            "VLC" -> "org.videolan.vlc"
            "1DM" -> "idm.internet.download.manager"
            "Perambaan 1DM" -> "idm.internet.download.manager.plus"
            else -> null
        }

    /**
     * Plays media with the preferred external player, true when it started.
     * @param context the context for starting the activity.
     * @param item the sniffed media resource.
     * @param mime the media mime type.
     * @param pkg the preferred player package, may be null.
     */
    private fun playMediaIntent(
        context: Context,
        item: SniffedResource,
        mime: String,
        pkg: String? = null,
    ): Boolean =
        runCatching {
            val intent =
                Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(item.url.toUri(), mime)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    if (pkg != null) {
                        setPackage(pkg)
                    }
                }
            context.startActivity(
                if (pkg != null) {
                    intent
                } else {
                    Intent.createChooser(intent, localize(R.string.msg_play_with)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                },
            )
        }.isSuccess

    /**
     * Plays media with a system chooser when the preferred player failed.
     * @param context the context for starting the activity.
     * @param item the sniffed media resource.
     * @param mime the media mime type.
     */
    private fun playMediaFallback(
        context: Context,
        item: SniffedResource,
        mime: String,
    ) {
        runCatching {
            val fallback =
                Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(item.url.toUri(), mime)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            context.startActivity(
                Intent.createChooser(fallback, localize(R.string.msg_play_with)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
        }.onFailure { onToast(localize(R.string.msg_no_media_player)) }
    }

    /**
     * Performs the play media externally operation.
     * @param context the context.
     * @param item the item.
     */
    public fun playMediaExternally(context: Context, item: SniffedResource) {
        val mime = mediaMimeForCategory(item.category)
        val pkg = externalPlayerPackage(getExternalPlayerPref())
        val ok = playMediaIntent(context, item, mime, pkg)
        if (!ok && pkg != null) {
            playMediaFallback(context, item, mime)
        } else if (!ok) {
            onToast(localize(R.string.msg_no_media_player))
        }
    }
}
