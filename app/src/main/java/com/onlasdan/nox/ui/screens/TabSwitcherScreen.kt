@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults.animateIcon
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.components.NoxFaviconLetter
import com.onlasdan.nox.ui.components.NoxScreenHeader
import com.onlasdan.nox.ui.components.NoxToggleSwitch
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors
import com.onlasdan.nox.ui.theme.NoxStandardMotionTheme

private const val DASH_LENGTH_PX = 14f
private const val DASH_GAP_PX = 10f
private const val CHECKED_PROGRESS_HALF = 0.5f
private const val PROGRESS_COMPLETE = 100
private const val PERCENT_MAX_FLOAT = 100f

/**
 * Displays the tab switcher screen.
 */
@Composable
public fun TabSwitcherScreen(
    tabs: List<BrowserTab>,
    activeTabId: Long?,
    onSelectTab: (Long) -> Unit,
    onCloseTab: (Long) -> Unit,
    onNewTab: () -> Unit,
    onReloadActive: () -> Unit,
    onDone: () -> Unit,
) {
    val colors = LocalNoxColors.current
    val ext = LocalExtendedFeatures.current
    BackHandler { onDone() }

    NoxStandardMotionTheme {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(colors.background)
                    .navigationBarsPadding(),
        ) {
            NoxScreenHeader(
                title = stringResource(R.string.tabs_title),
                trailing = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        TabCountPill(count = tabs.size)
                        if (tabs.isNotEmpty()) {
                            TextButton(
                                onClick = ext.actions.onCloseAllTabs,
                                modifier = Modifier.testTag("tabs_close_all_button"),
                            ) {
                                Text(
                                    text = stringResource(R.string.tabs_close_all),
                                    color = colors.muted,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                        TextButton(
                            onClick = onDone,
                            modifier = Modifier.testTag("tabs_done_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.action_done),
                                color = colors.accentLabel,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        IconButton(
                            onClick = onReloadActive,
                            enabled = activeTabId != null,
                            modifier =
                                Modifier
                                    .size(48.dp)
                                    .testTag("tabs_reload_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Muat ulang tab aktif",
                                tint =
                                    if (activeTabId != null) {
                                        colors.ink
                                    } else {
                                        colors.muted.copy(alpha = 0.4f)
                                    },
                            )
                        }
                    }
                },
            )

            TabSwitcherListBody(
                tabs = tabs,
                activeTabId = activeTabId,
                onSelectTab = onSelectTab,
                onCloseTab = onCloseTab,
                onNewTab = onNewTab,
                modifier =
                    Modifier
                        .weight(1f)
                        .widthIn(max = 600.dp)
                        .align(Alignment.CenterHorizontally)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
            )
        }
    }
}

/**
 * Displays the tab switcher panel content.
 */
@Composable
public fun TabSwitcherPanelContent(
    tabs: List<BrowserTab>,
    activeTabId: Long?,
    onSelectTab: (Long) -> Unit,
    onCloseTab: (Long) -> Unit,
    onNewTab: () -> Unit,
    onReloadActive: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalNoxColors.current
    val ext = LocalExtendedFeatures.current
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.tabs_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.ink,
                )
                TabCountPill(count = tabs.size)
            }
            if (tabs.isNotEmpty()) {
                TextButton(
                    onClick = ext.actions.onCloseAllTabs,
                    modifier = Modifier.testTag("tabs_close_all_button"),
                ) {
                    Text(
                        text = stringResource(R.string.tabs_close_all),
                        color = colors.muted,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
            TextButton(
                onClick = onDone,
                modifier = Modifier.testTag("tabs_done_button"),
            ) {
                Text(
                    text = stringResource(R.string.action_done),
                    color = colors.accentLabel,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            IconButton(
                onClick = onReloadActive,
                enabled = activeTabId != null,
                modifier =
                    Modifier
                        .size(48.dp)
                        .testTag("tabs_reload_button"),
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Muat ulang tab aktif",
                    tint =
                        if (activeTabId != null) {
                            colors.ink
                        } else {
                            colors.muted.copy(alpha = 0.4f)
                        },
                )
            }
        }

        TabSwitcherListBody(
            tabs = tabs,
            activeTabId = activeTabId,
            onSelectTab = onSelectTab,
            onCloseTab = onCloseTab,
            onNewTab = onNewTab,
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
        )
    }
}

@Composable
private fun TabCountPill(count: Int) {
    val colors = LocalNoxColors.current
    Surface(
        shape = RoundedCornerShape(8.dp),
        color =
            if (count > 0) {
                colors.accentSoft
            } else {
                colors.softSurface
            },
        border =
            BorderStroke(
                width = 1.dp,
                color =
                    if (count > 0) {
                        colors.accentLabel.copy(alpha = 0.4f)
                    } else {
                        colors.hairline
                    },
            ),
        modifier = Modifier.testTag("tabs_count_badge"),
    ) {
        Text(
            text = count.toString(),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color =
                if (count > 0) {
                    colors.accentLabel
                } else {
                    colors.muted
                },
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun TabSwitcherListBody(
    tabs: List<BrowserTab>,
    activeTabId: Long?,
    onSelectTab: (Long) -> Unit,
    onCloseTab: (Long) -> Unit,
    onNewTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalNoxColors.current
    val ext = LocalExtendedFeatures.current
    val isIncognitoMode = ext.state.isIncognitoMode
    val incognitoCount = remember(tabs) { tabs.count { it.isIncognito } }
    var fabMenuExpanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            IncognitoModeToggleCard(
                isIncognitoMode = isIncognitoMode,
                incognitoCount = incognitoCount,
                onToggleIncognito = ext.actions.onToggleIncognitoMode,
                onCloseAllIncognito = ext.actions.onCloseAllIncognitoTabs,
                modifier = Modifier.padding(bottom = 12.dp),
            )
            LazyColumn(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (tabs.isEmpty()) {
                    item(key = "tabs_empty_state", contentType = "tabs_empty") {
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp, horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier =
                                    Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(colors.softSurface),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Layers,
                                    contentDescription = null,
                                    tint = colors.accentLabel,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            Text(
                                text = stringResource(R.string.tabs_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.ink,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = stringResource(R.string.tabs_empty_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.muted,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Button(
                                    onClick = onNewTab,
                                    colors =
                                        ButtonDefaults.buttonColors(
                                            containerColor = colors.accentDeep,
                                            contentColor = Color.White,
                                        ),
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier.testTag("empty_new_tab_button"),
                                ) {
                                    Icon(
                                        imageVector =
                                            if (isIncognitoMode) {
                                                Icons.Outlined.VisibilityOff
                                            } else {
                                                Icons.Default.Add
                                            },
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text =
                                            if (isIncognitoMode) {
                                                stringResource(
                                                    R.string.tabs_new_incognito,
                                                )
                                            } else {
                                                "Tab baru"
                                            },
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                if (!isIncognitoMode) {
                                    OutlinedButton(
                                        onClick = ext.actions.onOpenIncognitoTab,
                                        border = BorderStroke(1.dp, colors.hairline),
                                        shape = RoundedCornerShape(4.dp),
                                        modifier = Modifier.testTag("empty_new_incognito_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.VisibilityOff,
                                            contentDescription = null,
                                            tint = colors.ink,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Tab Incognito", color = colors.ink, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(tabs, key = { it.id }, contentType = { "tab_card" }) { tab ->
                        val isActive = tab.id == activeTabId
                        val dismissState = rememberSwipeToDismissBoxState()
                        LaunchedEffect(dismissState.currentValue) {
                            if (dismissState.currentValue != SwipeToDismissBoxValue.Settled) {
                                onCloseTab(tab.id)
                            }
                        }

                        SwipeToDismissBox(
                            state = dismissState,
                            backgroundContent = {
                                val alignment =
                                    when (dismissState.dismissDirection) {
                                        SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                                        else -> Alignment.CenterEnd
                                    }
                                Surface(
                                    modifier = Modifier.fillMaxSize(),
                                    shape = RoundedCornerShape(4.dp),
                                    color = colors.accentSoft,
                                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.4f)),
                                ) {
                                    Box(
                                        modifier =
                                            Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 16.dp),
                                        contentAlignment = alignment,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = null,
                                                tint = colors.accentLabel,
                                            )
                                            Text(
                                                text = "Tutup tab",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = colors.accentLabel,
                                            )
                                        }
                                    }
                                }
                            },
                        ) {
                            TabSwitcherCard(
                                tab = tab,
                                isActive = isActive,
                                colors = colors,
                                onSelect = { onSelectTab(tab.id) },
                                onClose = { onCloseTab(tab.id) },
                            )
                        }
                    }
                }

                item(key = "tabs_new_footer") {
                    Spacer(modifier = Modifier.height(4.dp))
                    val dashedBorderColor =
                        if (isIncognitoMode) {
                            colors.accentLabel.copy(
                                alpha = 0.65f,
                            )
                        } else {
                            colors.hairline
                        }
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .drawWithCache {
                                    val stroke =
                                        Stroke(
                                            width = 1.5.dp.toPx(),
                                            pathEffect =
                                                PathEffect.dashPathEffect(
                                                    floatArrayOf(DASH_LENGTH_PX, DASH_GAP_PX),
                                                    0f,
                                                ),
                                        )
                                    val cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                    onDrawBehind {
                                        drawRoundRect(
                                            color = dashedBorderColor,
                                            cornerRadius = cornerRadius,
                                            style = stroke,
                                        )
                                    }
                                }.testTag("new_tab_button")
                                .clickable(onClick = onNewTab),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector =
                                    if (isIncognitoMode) {
                                        Icons.Outlined.VisibilityOff
                                    } else {
                                        Icons.Default.Add
                                    },
                                contentDescription = null,
                                tint =
                                    if (isIncognitoMode) {
                                        colors.accentLabel
                                    } else {
                                        colors.ink
                                    },
                            )
                            Text(
                                text =
                                    if (isIncognitoMode) {
                                        stringResource(R.string.tabs_new_incognito)
                                    } else {
                                        "Tab baru"
                                    },
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color =
                                    if (isIncognitoMode) {
                                        colors.accentLabel
                                    } else {
                                        colors.ink
                                    },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "${tabs.size} tab terbuka · Geser tab atau ketuk × untuk menutup.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.muted,
                    )
                    Spacer(modifier = Modifier.height(84.dp))
                }
            }
        }

        FloatingActionButtonMenu(
            modifier =
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 8.dp),
            expanded = fabMenuExpanded,
            button = {
                ToggleFloatingActionButton(
                    checked = fabMenuExpanded,
                    onCheckedChange = { fabMenuExpanded = !fabMenuExpanded },
                    containerColor = { colors.accentDeep },
                    modifier =
                        Modifier
                            .semantics {
                                traversalIndex = -1f
                                stateDescription =
                                    if (fabMenuExpanded) {
                                        "Expanded"
                                    } else {
                                        "Collapsed"
                                    }
                                contentDescription = "Menu tab baru"
                            }.testTag("tabs_fab_menu_toggle"),
                ) {
                    val iconVector by remember {
                        derivedStateOf {
                            if (checkedProgress >
                                CHECKED_PROGRESS_HALF
                            ) {
                                Icons.Default.Close
                            } else {
                                Icons.Default.Add
                            }
                        }
                    }
                    Icon(
                        imageVector = iconVector,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.animateIcon({ checkedProgress }),
                    )
                }
            },
        ) {
            FloatingActionButtonMenuItem(
                onClick = {
                    fabMenuExpanded = false
                    onNewTab()
                },
                icon = { Icon(Icons.Outlined.AddCircleOutline, contentDescription = null) },
                text = { Text("Tab baru") },
                modifier = Modifier.testTag("tabs_fab_new_normal"),
            )
            FloatingActionButtonMenuItem(
                onClick = {
                    fabMenuExpanded = false
                    ext.actions.onOpenIncognitoTab()
                },
                icon = { Icon(Icons.Outlined.VisibilityOff, contentDescription = null) },
                text = { Text("Tab Incognito") },
                modifier = Modifier.testTag("tabs_fab_new_incognito"),
            )
        }
    }
}

@Composable
private fun TabSwitcherCard(
    tab: BrowserTab,
    isActive: Boolean,
    onSelect: () -> Unit,
    onClose: () -> Unit,
    colors: NoxColors = LocalNoxColors.current,
) {
    val subtitle =
        remember(tab.url, tab.domain, tab.isHomepage) {
            if (tab.isHomepage || tab.url.isBlank()) {
                ""
            } else {
                tab.url
                    .removePrefix("https://")
                    .removePrefix("http://")
                    .trimEnd('/')
            }
        }

    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("tab_row_${tab.id}")
                .clickable(onClick = onSelect),
        shape = RoundedCornerShape(4.dp),
        color = colors.surface,
        border =
            BorderStroke(
                width = 1.dp,
                color =
                    if (isActive) {
                        colors.accent
                    } else {
                        colors.divider
                    },
            ),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isActive) {
                    Box(
                        modifier =
                            Modifier
                                .width(4.dp)
                                .fillMaxHeight()
                                .background(colors.accent),
                    )
                }
                Row(
                    modifier =
                        Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    NoxFaviconLetter(
                        letter = tab.title.firstOrNull()?.toString() ?: "N",
                        highlighted = isActive,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = tab.title.ifBlank { tab.domain },
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (isActive) {
                                TabMetaChip(
                                    label = stringResource(R.string.tabs_active_badge),
                                    highlighted = true,
                                )
                            }
                            if (tab.isIncognito) {
                                TabMetaChip(
                                    label = stringResource(R.string.tabs_incognito_badge),
                                    highlighted = false,
                                    leadingIcon = Icons.Outlined.VisibilityOff,
                                )
                            }
                            if (tab.isDesktopSite) {
                                TabMetaChip(
                                    label = stringResource(R.string.tabs_desktop_badge),
                                    highlighted = false,
                                    leadingIcon = Icons.Outlined.DesktopWindows,
                                )
                            }
                        }
                        Text(
                            text = subtitle.ifBlank { stringResource(R.string.tabs_homepage_label) },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(
                    onClick = onClose,
                    modifier =
                        Modifier
                            .size(48.dp)
                            .testTag("tab_close_${tab.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Tutup tab",
                        tint = colors.muted,
                    )
                }
            }
            if (tab.isLoading) {
                LinearProgressIndicator(
                    progress = { (tab.progress.coerceIn(0, PROGRESS_COMPLETE) / PERCENT_MAX_FLOAT) },
                    color = colors.accent,
                    trackColor = colors.divider,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(2.dp),
                )
            }
        }
    }
}

@Composable
private fun TabMetaChip(
    label: String,
    highlighted: Boolean,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    val colors = LocalNoxColors.current
    Surface(
        shape = RoundedCornerShape(8.dp),
        color =
            if (highlighted) {
                colors.accentSoft
            } else {
                colors.softSurface
            },
        border =
            BorderStroke(
                width = 1.dp,
                color =
                    if (highlighted) {
                        colors.accentLabel.copy(alpha = 0.35f)
                    } else {
                        colors.hairline
                    },
            ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint =
                        if (highlighted) {
                            colors.accentLabel
                        } else {
                            colors.muted
                        },
                    modifier = Modifier.size(12.dp),
                )
            }
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color =
                    if (highlighted) {
                        colors.accentLabel
                    } else {
                        colors.muted
                    },
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun IncognitoModeToggleCard(
    isIncognitoMode: Boolean,
    incognitoCount: Int,
    onToggleIncognito: () -> Unit,
    onCloseAllIncognito: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalNoxColors.current
    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .testTag("tabs_incognito_toggle_card"),
        shape = RoundedCornerShape(4.dp),
        color =
            if (isIncognitoMode) {
                colors.accentSoft
            } else {
                colors.surface
            },
        border =
            BorderStroke(
                width = 1.dp,
                color =
                    if (isIncognitoMode) {
                        colors.accent.copy(alpha = 0.55f)
                    } else {
                        colors.divider
                    },
            ),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clickable(onClick = onToggleIncognito)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (isIncognitoMode) {
                                    colors.accentDeep
                                } else {
                                    colors.softSurface
                                },
                            ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VisibilityOff,
                        contentDescription = null,
                        tint =
                            if (isIncognitoMode) {
                                Color.White
                            } else {
                                colors.muted
                            },
                        modifier = Modifier.size(18.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.tabs_incognito_toggle_title),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (incognitoCount > 0) {
                            TabMetaChip(
                                label = "$incognitoCount aktif",
                                highlighted = isIncognitoMode,
                            )
                        }
                    }
                    Text(
                        text =
                            stringResource(
                                if (isIncognitoMode) {
                                    R.string.tabs_incognito_toggle_on
                                } else {
                                    R.string.tabs_incognito_toggle_off
                                },
                            ),
                        style = MaterialTheme.typography.bodySmall,
                        color =
                            if (isIncognitoMode) {
                                colors.accentLabel
                            } else {
                                colors.muted
                            },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                NoxToggleSwitch(
                    checked = isIncognitoMode,
                    onCheckedChange = { onToggleIncognito() },
                    modifier =
                        Modifier
                            .semantics {
                                contentDescription = "Mode Incognito"
                                stateDescription =
                                    if (isIncognitoMode) {
                                        "Aktif"
                                    } else {
                                        "Nonaktif"
                                    }
                            }.testTag("tabs_incognito_toggle"),
                )
            }

            if (incognitoCount > 0) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = colors.divider.copy(alpha = 0.7f),
                )
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("tabs_close_incognito_button")
                            .clickable(onClick = onCloseAllIncognito)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        tint = colors.accentLabel,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.tabs_incognito_close_all, incognitoCount),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.accentLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
