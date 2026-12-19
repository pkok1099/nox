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
        assertEquals(R.string.browser_sheet_padam_title, sheetTitleRes(NoxSheet.PadamConfirm(tabCount = 2)))
        assertEquals(R.string.browser_sheet_clear_on_exit_title, sheetTitleRes(NoxSheet.ClearOnExit()))
        assertEquals(R.string.browser_menu_user_agent, sheetTitleRes(agentPicker()))
        assertEquals(R.string.browser_sheet_custom_user_agent_title, sheetTitleRes(NoxSheet.CustomUserAgentInput()))
        assertEquals(R.string.browser_sheet_search_settings_title, sheetTitleRes(enginePicker()))
        assertEquals(R.string.browser_sheet_clear_on_exit_subtitle, sheetSubtitleRes(NoxSheet.ClearOnExit()))
        assertEquals(R.string.browser_sheet_custom_user_agent_subtitle, sheetSubtitleRes(NoxSheet.CustomUserAgentInput()))
        assertEquals(R.string.browser_sheet_search_settings_subtitle, sheetSubtitleRes(enginePicker()))
    }

    /** Verifies the second group of sheet types maps to the expected title resources. */
    @Test
    public fun `second sheet group titles resolve`() {
        assertEquals(R.string.browser_sheet_custom_search_engine_title, sheetTitleRes(NoxSheet.CustomSearchEngineInput()))
        assertEquals(R.string.tabs_homepage_label, sheetTitleRes(NoxSheet.HomepagePicker(current = "x", options = emptyList())))
        assertEquals(R.string.homepage_url_label, sheetTitleRes(NoxSheet.CustomHomepageUrlInput(currentUrl = "x")))
        assertEquals(R.string.browser_sheet_download_location_title, sheetTitleRes(NoxSheet.DownloadLocationPicker(current = "x")))
        assertEquals(R.string.browser_sheet_right_sidebar_title, sheetTitleRes(NoxSheet.RightSidebarPicker(current = "x")))
        assertEquals(R.string.browser_sheet_custom_search_engine_subtitle, sheetSubtitleRes(NoxSheet.CustomSearchEngineInput()))
        assertEquals(R.string.browser_sheet_custom_homepage_subtitle, sheetSubtitleRes(NoxSheet.CustomHomepageUrlInput(currentUrl = "x")))
    }

    /** Verifies the third group of sheet types maps to the expected title resources. */
    @Test
    public fun `third sheet group titles resolve`() {
        assertEquals(R.string.browser_sheet_address_bar_button_title, sheetTitleRes(NoxSheet.AddressBarButtonPicker(current = "x")))
        assertEquals(R.string.browser_sheet_tab_display_title, sheetTitleRes(NoxSheet.TabDisplayFormPicker(current = "x")))
        assertEquals(R.string.browser_sheet_video_player_title, sheetTitleRes(NoxSheet.VideoPlayerPicker(current = "x")))
        assertEquals(R.string.browser_menu_ad_blocking, sheetTitleRes(NoxSheet.AdBlockingPreview()))
        assertEquals(R.string.settings_text_size, sheetTitleRes(NoxSheet.TextSizeQuickPicker(currentPercent = 2)))
        assertEquals(R.string.browser_sheet_text_size_subtitle, sheetSubtitleRes(NoxSheet.TextSizeQuickPicker(currentPercent = 2)))
    }

    /** Verifies the fourth and final sheet groups map to the expected title resources. */
    @Test
    public fun `fourth sheet group titles resolve`() {
        assertEquals(R.string.browser_menu_orientation, sheetTitleRes(NoxSheet.OrientationPicker(current = "x")))
        assertEquals(R.string.settings_language_title, sheetTitleRes(NoxSheet.LanguagePicker(current = "Indonesian")))
        assertEquals(R.string.browser_sheet_font_title, sheetTitleRes(NoxSheet.FontPicker(current = "x")))
        assertEquals(R.string.browser_sheet_translate_title, sheetTitleRes(NoxSheet.TranslatePicker(currentLang = "id")))
        assertEquals(R.string.browser_menu_report_abuse, sheetTitleRes(NoxSheet.ReportAbuseSheet(url = "https://x", domain = "x")))
        assertEquals(R.string.browser_sheet_page_info_title, sheetTitleRes(pageInfo()))
        assertEquals(R.string.browser_sheet_translate_subtitle, sheetSubtitleRes(NoxSheet.TranslatePicker(currentLang = "id")))
        assertEquals(R.string.browser_sheet_report_abuse_subtitle, sheetSubtitleRes(NoxSheet.ReportAbuseSheet(url = "https://x", domain = "x")))
    }

    /** Verifies sheets without a subtitle resolve to no subtitle resource. */
    @Test
    public fun `sheets without subtitle return null`() {
        assertNull(sheetSubtitleRes(NoxSheet.PadamConfirm(tabCount = 1)))
        assertNull(sheetSubtitleRes(NoxSheet.UserAgentPicker(current = "x", options = emptyList())))
        assertNull(sheetSubtitleRes(NoxSheet.PageInfoSheet(pageTitle = "x", url = "https://x", domain = "x", isHttps = true, blockedCount = 0)))
        assertNotNull(sheetTitleRes(NoxSheet.PageInfoSheet(pageTitle = "x", url = "https://x", domain = "x", isHttps = true, blockedCount = 0)))
    }

    /** Returns a user-agent picker for title tests. */
    private fun agentPicker(): NoxSheet = NoxSheet.UserAgentPicker(current = "x", options = emptyList())

    /** Returns a search-engine picker for title tests. */
    private fun enginePicker(): NoxSheet = NoxSheet.SearchEnginePicker(current = "x", options = emptyList())

    /** Returns a page-info sheet for title tests. */
    private fun pageInfo(): NoxSheet =
        NoxSheet.PageInfoSheet(pageTitle = "x", url = "https://x", domain = "x", isHttps = true, blockedCount = 0)
}
