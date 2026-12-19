package com.onlasdan.nox.ui.viewmodel

import android.content.res.Resources
import androidx.test.core.app.ApplicationProvider
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.BackupCryptoError
import com.onlasdan.nox.data.local.BackupCryptoException
import com.onlasdan.nox.data.model.HomepageMode
import com.onlasdan.nox.i18n.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val INDONESIAN_VALUE = "Indonesian"
private const val ENGLISH_VALUE = "English"
private const val TEST_SDK = 34
private const val SAMPLE_HOST = "127.0.0.1"
private const val SAMPLE_PORT = 8080
private const val SAMPLE_URL = "https://contoh.com/a"
private const val SAMPLE_COUNT_ONE = 1
private const val SAMPLE_COUNT_THREE = 3
private const val SAMPLE_PRUNED_FILES = 2
private const val SAMPLE_FONT_SCALE = 120
private const val INDONESIAN_SCOPE_LABEL = "Data lokal"
private const val ENGLISH_SCOPE_LABEL = "Local data"
private const val ERROR_DETAIL = "detail"

/** Resolves a string resource through the shared non-Compose locale helper. */
private fun localized(
    value: String,
    resId: Int,
    vararg args: Any,
): String =
    AppLanguage.localizedString(
        base = ApplicationProvider.getApplicationContext(),
        value = value,
        id = resId,
        args = args,
    )

/** Returns the resources wrapped for [value]. */
private fun resources(value: String): Resources =
    AppLanguage
        .wrap(
            base = ApplicationProvider.getApplicationContext(),
            value = value,
        ).resources

/** Resolves the backup decrypt failure message id for [error], or null for an unknown failure. */
private fun decryptRes(error: BackupCryptoError?): Int =
    decryptFailureMessageRes(
        if (error == null) {
            IllegalStateException(ERROR_DETAIL)
        } else {
            BackupCryptoException(error, ERROR_DETAIL)
        },
    )

/**
 * Verifies the F4-06c message resources resolve in Indonesian and English,
 * including format arguments and plural forms.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [TEST_SDK])
public class MessageResourcesTest {
    /** Verifies plain messages follow the stored language value. */
    @Test
    public fun `plain messages follow the stored language`() {
        assertEquals("Buka halaman web terlebih dahulu.", localized(INDONESIAN_VALUE, R.string.msg_open_page_first))
        assertEquals("Open a web page first.", localized(ENGLISH_VALUE, R.string.msg_open_page_first))
        assertEquals("Bawaan", localized(INDONESIAN_VALUE, homepageModeLabelRes(HomepageMode.DEFAULT)))
        assertEquals("Default", localized(ENGLISH_VALUE, homepageModeLabelRes(HomepageMode.DEFAULT)))
        assertEquals("Halaman kosong", localized(INDONESIAN_VALUE, homepageModeLabelRes(HomepageMode.BLANK)))
        assertEquals("Blank page", localized(ENGLISH_VALUE, homepageModeLabelRes(HomepageMode.BLANK)))
        assertEquals("Daftar Bookmark", localized(INDONESIAN_VALUE, homepageModeLabelRes(HomepageMode.BOOKMARKS)))
        assertEquals("Bookmarks", localized(ENGLISH_VALUE, homepageModeLabelRes(HomepageMode.BOOKMARKS)))
        assertEquals("Halaman web", localized(INDONESIAN_VALUE, homepageModeLabelRes(HomepageMode.WEBPAGE)))
        assertEquals("Webpage", localized(ENGLISH_VALUE, homepageModeLabelRes(HomepageMode.WEBPAGE)))
    }

    /** Verifies formatted messages interpolate arguments in both languages. */
    @Test
    public fun `formatted messages interpolate arguments`() {
        assertEquals(
            "Proxy diaktifkan ($SAMPLE_HOST:$SAMPLE_PORT).",
            localized(INDONESIAN_VALUE, R.string.msg_proxy_enabled, SAMPLE_HOST, SAMPLE_PORT),
        )
        assertEquals(
            "Proxy enabled ($SAMPLE_HOST:$SAMPLE_PORT).",
            localized(ENGLISH_VALUE, R.string.msg_proxy_enabled, SAMPLE_HOST, SAMPLE_PORT),
        )
    }

    /** Verifies Indonesian plurals follow the quantity while keeping Indonesian wording. */
    @Test
    public fun `indonesian plurals follow quantity`() {
        val resources = resources(INDONESIAN_VALUE)
        assertEquals(
            "Berhasil mengekspor 1 bookmark ke JSON.",
            resources.getQuantityString(R.plurals.msg_bookmarks_exported, SAMPLE_COUNT_ONE, SAMPLE_COUNT_ONE),
        )
        assertEquals(
            "Berhasil mengekspor 3 bookmark ke JSON.",
            resources.getQuantityString(R.plurals.msg_bookmarks_exported, SAMPLE_COUNT_THREE, SAMPLE_COUNT_THREE),
        )
        assertEquals(
            "Data terhapus: 3 item.",
            resources.getQuantityString(R.plurals.msg_clear_data_done, SAMPLE_COUNT_THREE, SAMPLE_COUNT_THREE),
        )
        assertEquals(
            "Data lokal tersinkron (2 file hilang dibersihkan).",
            resources.getQuantityString(
                R.plurals.msg_local_sync_done_pruned,
                SAMPLE_PRUNED_FILES,
                INDONESIAN_SCOPE_LABEL,
                SAMPLE_PRUNED_FILES,
            ),
        )
    }

    /** Verifies English plurals follow the quantity and singular/plural nouns. */
    @Test
    public fun `english plurals follow quantity`() {
        val resources = resources(ENGLISH_VALUE)
        assertEquals(
            "Exported 1 bookmark to JSON.",
            resources.getQuantityString(R.plurals.msg_bookmarks_exported, SAMPLE_COUNT_ONE, SAMPLE_COUNT_ONE),
        )
        assertEquals(
            "Exported 3 bookmarks to JSON.",
            resources.getQuantityString(R.plurals.msg_bookmarks_exported, SAMPLE_COUNT_THREE, SAMPLE_COUNT_THREE),
        )
        assertEquals(
            "Data cleared: 3 items.",
            resources.getQuantityString(R.plurals.msg_clear_data_done, SAMPLE_COUNT_THREE, SAMPLE_COUNT_THREE),
        )
        assertEquals(
            "Local data synced (2 missing files cleaned up).",
            resources.getQuantityString(
                R.plurals.msg_local_sync_done_pruned,
                SAMPLE_PRUNED_FILES,
                ENGLISH_SCOPE_LABEL,
                SAMPLE_PRUNED_FILES,
            ),
        )
    }

    /** Verifies the bookmark import summary uses singular and plural nouns per locale. */
    @Test
    public fun `import parts use singular and plural nouns`() {
        val indonesian = resources(INDONESIAN_VALUE)
        val english = resources(ENGLISH_VALUE)
        val tags = R.plurals.msg_bookmark_import_tags_updated
        val one = SAMPLE_COUNT_ONE
        val three = SAMPLE_COUNT_THREE
        assertEquals("1 tag diperbarui", indonesian.getQuantityString(tags, one, one))
        assertEquals("3 tag diperbarui", indonesian.getQuantityString(tags, three, three))
        assertEquals("1 tag updated", english.getQuantityString(tags, one, one))
        assertEquals("3 tags updated", english.getQuantityString(tags, three, three))
    }

    /** Verifies dialog and clipboard messages keep their URL and label arguments. */
    @Test
    public fun `dialog and clipboard messages keep their arguments`() {
        assertEquals(
            "Situs ingin membuka jendela baru:\n$SAMPLE_URL",
            localized(INDONESIAN_VALUE, R.string.msg_popup_dialog_message, SAMPLE_URL),
        )
        assertEquals(
            "This site wants to open a new window:\n$SAMPLE_URL",
            localized(ENGLISH_VALUE, R.string.msg_popup_dialog_message, SAMPLE_URL),
        )
        val linkLabel = localized(ENGLISH_VALUE, R.string.msg_clipboard_link_label)
        assertEquals("Link copied.", localized(ENGLISH_VALUE, R.string.msg_clipboard_copied, linkLabel))
    }

    /** Verifies the font size message preserves a literal percent sign. */
    @Test
    public fun `font size keeps a literal percent sign`() {
        assertEquals(
            "Ukuran font: 120%",
            localized(INDONESIAN_VALUE, R.string.msg_ui_font_size, SAMPLE_FONT_SCALE),
        )
        assertEquals(
            "Font size: 120%",
            localized(ENGLISH_VALUE, R.string.msg_ui_font_size, SAMPLE_FONT_SCALE),
        )
    }

    /** Verifies every backup decrypt error code maps to its message resource. */
    @Test
    public fun `backup decrypt errors map to message resources`() {
        assertEquals(R.string.msg_backup_wrong_passphrase, decryptRes(BackupCryptoError.E_WRONG_PASSPHRASE))
        assertEquals(R.string.msg_backup_corrupted, decryptRes(BackupCryptoError.E_TAMPERED))
        assertEquals(R.string.msg_backup_unknown_encryption, decryptRes(BackupCryptoError.E_UNKNOWN_SUITE))
        assertEquals(R.string.msg_backup_unknown_version, decryptRes(BackupCryptoError.E_UNKNOWN_VERSION))
        assertEquals(R.string.msg_backup_too_large, decryptRes(BackupCryptoError.E_TOO_LARGE))
        assertEquals(R.string.msg_backup_open_failed, decryptRes(null))
    }

    /** Verifies the mapped decrypt failure messages localize in both languages. */
    @Test
    public fun `backup decrypt errors localize in both languages`() {
        val resId = decryptRes(BackupCryptoError.E_WRONG_PASSPHRASE)
        assertEquals("Passphrase salah. Backup tidak dapat dibuka.", localized(INDONESIAN_VALUE, resId))
        assertEquals("Wrong passphrase. The backup cannot be opened.", localized(ENGLISH_VALUE, resId))
        val generic = decryptRes(null)
        assertEquals("Gagal membuka backup terenkripsi.", localized(INDONESIAN_VALUE, generic))
        assertEquals("Failed to open the encrypted backup.", localized(ENGLISH_VALUE, generic))
    }
}
