package com.onlasdan.nox.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.onlasdan.nox.R

/** Resource ids for the stable stored context-menu item ids. */
private val CONTEXT_MENU_LABEL_RESOURCES: Map<String, Int> =
    mapOf(
        "open_bg" to R.string.browser_ctx_open_background,
        "open_new" to R.string.browser_open_in_new_tab,
        "open_incognito" to R.string.browser_ctx_open_incognito,
        "view_img" to R.string.browser_ctx_view_image,
        "dl_img" to R.string.browser_ctx_download_image,
        ACTION_COPY_IMAGE to R.string.browser_ctx_copy_image_url,
        "share_img" to R.string.browser_ctx_share_image,
        "search_img" to R.string.browser_ctx_search_image,
        "pic_mode" to R.string.browser_ctx_picture_mode,
        "reload_page" to R.string.browser_ctx_reload_page,
        ACTION_COPY_PAGE_URL to R.string.browser_ctx_copy_page_url,
        "bookmark_page" to R.string.browser_menu_add_bookmark,
        "reader_mode" to R.string.reader_mode_title,
        "page_info" to R.string.browser_sheet_page_info_title,
        "mark_ad" to R.string.browser_menu_mark_as_ad,
        "select_text" to R.string.browser_ctx_select_text,
        ACTION_COPY_LINK to R.string.action_copy_link,
        "share" to R.string.browser_menu_share,
        "save_img" to R.string.browser_ctx_save_image,
        "copy_link_text" to R.string.browser_ctx_copy_link_text,
        "copy_text" to R.string.browser_ctx_copy_text,
        "open_external" to R.string.browser_ctx_open_external,
    )

/** Resource ids for the stored hit-type labels produced by the WebView long-press handler. */
private val HIT_TYPE_LABEL_RESOURCES: Map<String, Int> =
    mapOf(
        "Tautan" to R.string.browser_label_link,
        "Halaman" to R.string.browser_label_page,
        "Gambar" to R.string.browser_label_image,
        "Gambar & Tautan" to R.string.browser_label_image_link,
        "Email" to R.string.browser_label_email,
        "Telepon" to R.string.browser_label_phone,
        "Lokasi" to R.string.browser_label_location,
        "Media" to R.string.browser_label_media,
    )

/** Resource ids for the "copy <hit type>" action of special-scheme targets. */
private val COPY_HIT_TYPE_RESOURCES: Map<String, Int> =
    mapOf(
        "Email" to R.string.browser_ctx_copy_email,
        "Telepon" to R.string.browser_ctx_copy_phone,
        "Lokasi" to R.string.browser_ctx_copy_location,
        "Gambar" to R.string.browser_ctx_copy_image,
    )

/**
 * Returns the display resource of a stored context-menu item id, or null when unknown.
 * @param id the stable stored context-menu item id.
 * @return the string resource id, or null.
 */
internal fun contextMenuLabelRes(id: String): Int? = CONTEXT_MENU_LABEL_RESOURCES[id]

/**
 * Returns the display resource of a stored hit-type label, or null when unknown.
 * @param hitTypeLabel the stored hit-type label.
 * @return the string resource id, or null.
 */
internal fun hitTypeLabelRes(hitTypeLabel: String): Int? = HIT_TYPE_LABEL_RESOURCES[hitTypeLabel]

/**
 * Returns the resource of the copy action label for a special-scheme hit type.
 * @param hitTypeLabel the stored hit-type label.
 * @return the string resource id.
 */
internal fun contextCopyLabelRes(hitTypeLabel: String): Int =
    COPY_HIT_TYPE_RESOURCES[hitTypeLabel] ?: R.string.action_copy_link

/** Returns the localized label of a context-menu item id, falling back to the stored label. */
@Composable
internal fun contextMenuLabelText(id: String, fallback: String): String {
    val resource = contextMenuLabelRes(id = id)
    return if (resource != null) {
        stringResource(resource)
    } else {
        fallback
    }
}

/** Returns the localized hit-type label, falling back to the stored label. */
@Composable
internal fun hitTypeLabelText(hitTypeLabel: String): String {
    val resource = hitTypeLabelRes(hitTypeLabel = hitTypeLabel)
    return if (resource != null) {
        stringResource(resource)
    } else {
        hitTypeLabel
    }
}
