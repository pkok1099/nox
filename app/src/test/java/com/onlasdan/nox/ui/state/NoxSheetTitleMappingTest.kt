package com.onlasdan.nox.ui.state

import com.onlasdan.nox.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Verifies every sealed [NoxSheet] subtype maps to a title resource and the expected subtitle.
 */
public class NoxSheetTitleMappingTest {
    /** Verifies the first group of sheet types maps to the expected title resources. */
    @Test
    public fun `first sheet group titles resolve`() {
        assertTitle(R.string.browser_sheet_padam_title, NoxSheet.PadamConfirm(tabCount = 2))
        assertTitle(R.string.browser_sheet_clear_on_exit_title, NoxSheet.ClearOnExit())
        assertTitle(R.string.browser_menu_user_agent, agentPicker())
        assertTitle(R.string.browser_sheet_custom_user_agent_title, NoxSheet.CustomUserAgentInput())
        assertTitle(R.string.browser_sheet_search_settings_title, enginePicker())
        assertSubtitle(R.string.browser_sheet_clear_on_exit_subtitle, NoxSheet.ClearOnExit())
        assertSubtitle(R.string.browser_sheet_custom_user_agent_subtitle, NoxSheet.CustomUserAgentInput())
        assertSubtitle(R.string.browser_sheet_search_settings_subtitle, enginePicker())
    }

    /** Verifies the second group of sheet types maps to the expected title resources. */
    @Test
    public fun `second sheet group titles resolve`() {
        assertTitle(R.string.browser_sheet_custom_search_engine_title, NoxSheet.CustomSearchEngineInput())
        assertTitle(
            R.string.tabs_homepage_label,
            NoxSheet.HomepagePicker(current = "x", options = emptyList()),
        )
        assertTitle(R.string.homepage_url_label, NoxSheet.CustomHomepageUrlInput(currentUrl = "x"))
        assertTitle(R.string.browser_sheet_download_location_title, NoxSheet.DownloadLocationPicker(current = "x"))
        assertTitle(R.string.browser_sheet_right_sidebar_title, NoxSheet.RightSidebarPicker(current = "x"))
        assertSubtitle(R.string.browser_sheet_custom_search_engine_subtitle, NoxSheet.CustomSearchEngineInput())
        assertSubtitle(
            R.string.browser_sheet_custom_homepage_subtitle,
            NoxSheet.CustomHomepageUrlInput(currentUrl = "x"),
        )
    }

    /** Verifies the third group of sheet types maps to the expected title resources. */
    @Test
    public fun `third sheet group titles resolve`() {
        assertTitle(R.string.browser_sheet_address_bar_button_title, NoxSheet.AddressBarButtonPicker(current = "x"))
        assertTitle(R.string.browser_sheet_tab_display_title, NoxSheet.TabDisplayFormPicker(current = "x"))
        assertTitle(R.string.browser_sheet_video_player_title, NoxSheet.VideoPlayerPicker(current = "x"))
        assertTitle(R.string.browser_menu_ad_blocking, NoxSheet.AdBlockingPreview())
        assertTitle(R.string.settings_text_size, NoxSheet.TextSizeQuickPicker(currentPercent = 2))
        assertSubtitle(R.string.browser_sheet_text_size_subtitle, NoxSheet.TextSizeQuickPicker(currentPercent = 2))
    }

    /** Verifies the fourth and final sheet groups map to the expected title resources. */
    @Test
    public fun `fourth sheet group titles resolve`() {
        assertTitle(R.string.browser_menu_orientation, NoxSheet.OrientationPicker(current = "x"))
        assertTitle(R.string.settings_language_title, NoxSheet.LanguagePicker(current = "Indonesian"))
        assertTitle(R.string.browser_sheet_font_title, NoxSheet.FontPicker(current = "x"))
        assertTitle(R.string.browser_sheet_translate_title, NoxSheet.TranslatePicker(currentLang = "id"))
        assertTitle(
            R.string.browser_menu_report_abuse,
            NoxSheet.ReportAbuseSheet(url = "https://x", domain = "x"),
        )
        assertTitle(R.string.browser_sheet_page_info_title, pageInfo())
        assertSubtitle(R.string.browser_sheet_translate_subtitle, NoxSheet.TranslatePicker(currentLang = "id"))
        assertSubtitle(
            R.string.browser_sheet_report_abuse_subtitle,
            NoxSheet.ReportAbuseSheet(url = "https://x", domain = "x"),
        )
    }

    /** Verifies sheets without a subtitle resolve to no subtitle resource. */
    @Test
    public fun `sheets without subtitle return null`() {
        assertNull(sheetSubtitleRes(NoxSheet.PadamConfirm(tabCount = 1)))
        assertNull(sheetSubtitleRes(NoxSheet.UserAgentPicker(current = "x", options = emptyList())))
        assertNull(sheetSubtitleRes(pageInfo()))
        assertNotNull(sheetTitleRes(pageInfo()))
    }

    /** Asserts that a sheet maps to the expected title resource. */
    private fun assertTitle(expected: Int, sheet: NoxSheet) {
        assertEquals(expected, sheetTitleRes(sheet))
    }

    /** Asserts that a sheet maps to the expected subtitle resource. */
    private fun assertSubtitle(expected: Int, sheet: NoxSheet) {
        assertEquals(expected, sheetSubtitleRes(sheet))
    }

    /** Returns a user-agent picker for title tests. */
    private fun agentPicker(): NoxSheet = NoxSheet.UserAgentPicker(current = "x", options = emptyList())

    /** Returns a search-engine picker for title tests. */
    private fun enginePicker(): NoxSheet = NoxSheet.SearchEnginePicker(current = "x", options = emptyList())

    /** Returns a page-info sheet for title tests. */
    private fun pageInfo(): NoxSheet =
        NoxSheet.PageInfoSheet(pageTitle = "x", url = "https://x", domain = "x", isHttps = true, blockedCount = 0)
}
