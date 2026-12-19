package com.onlasdan.nox.ui.state

/**
 * Returns the title string resource that is rendered for [sheet].
 *
 * Every sealed [NoxSheet] subtype implements [NoxSheet.titleRes], so the compiler keeps the mapping
 * exhaustive when a sheet type is added.
 * @param sheet the sheet being displayed.
 * @return the string resource id of the sheet title.
 */
internal fun sheetTitleRes(sheet: NoxSheet): Int = sheet.titleRes

/**
 * Returns the subtitle string resource of [sheet], or null when it has no subtitle.
 *
 * Every sealed [NoxSheet] subtype implements [NoxSheet.subtitleRes], so the compiler keeps the
 * mapping exhaustive when a sheet type is added.
 * @param sheet the sheet being displayed.
 * @return the string resource id of the sheet subtitle, or null.
 */
internal fun sheetSubtitleRes(sheet: NoxSheet): Int? = sheet.subtitleRes
