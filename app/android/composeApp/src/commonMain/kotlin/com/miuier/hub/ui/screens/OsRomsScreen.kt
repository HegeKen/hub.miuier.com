package com.miuier.hub.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.miuier.hub.HubAppState
import com.miuier.hub.Screen
import com.miuier.hub.data.OsRom
import com.miuier.hub.ui.components.AsyncContent
import com.miuier.hub.ui.components.LocalPageActive
import com.miuier.hub.ui.components.Tag
import com.miuier.hub.ui.components.rememberAsync
import com.miuier.hub.ui.components.rememberScreenListState
import com.miuier.hub.ui.i18n.UiText
import com.miuier.hub.ui.i18n.fill
import com.miuier.hub.ui.regionLabel
import com.miuier.hub.ui.theme.HubIcons
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassSearchOverlay
import top.yukonga.miuix.kmp.glass.GlassSearchOverlayDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 某个系统大版本下的全部 ROM（OS1 有 5000+ 条，靠 LazyColumn 虚拟化 + 搜索收敛） */
@Composable
fun OsRomsScreen(
    app: HubAppState,
    os: String,
    contentPadding: PaddingValues,
    scrollBehavior: ScrollBehavior,
) {
    val l10n = app.ui
    val listState = rememberScreenListState(app)
    val searchListState = rememberLazyListState()
    val holder = rememberAsync("osRoms", os, onRefresh = app.repo::invalidate) { app.repo.osRoms(os) }

    AsyncContent(holder, contentPadding, l10n.strings, scrollBehavior) { all ->
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    // 顶栏的大标题收起 + 悬浮按钮的方向判断，各接一条
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .nestedScroll(app.scrollToTop.nestedScrollConnection),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = contentPadding.calculateTopPadding() + 8.dp,
                    bottom = contentPadding.calculateBottomPadding() + 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    Text(
                        text = l10n.strings.entryCount.fill("count" to all.size),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(start = 4.dp, top = 2.dp),
                    )
                }
                items(all) { rom ->
                    OsRomCard(rom, l10n) {
                        app.push(Screen.DeviceDetail(rom.device, rom.name.pick(l10n.dataLang)))
                    }
                }
            }

            if (LocalPageActive.current) {
                GlassSearchOverlay(
                    expanded = app.searchExpanded,
                    onDismissRequest = { app.searchExpanded = false },
                    label = l10n.strings.searchRom,
                    searchIcon = HubIcons.Search,
                    closeIcon = HubIcons.Close,
                    scrollOffset = {
                        when {
                            searchListState.layoutInfo.totalItemsCount == 0 -> 0f
                            searchListState.firstVisibleItemIndex > 0 -> Float.MAX_VALUE
                            else -> searchListState.firstVisibleItemScrollOffset.toFloat()
                        }
                    },
                ) { input ->
                    val q = input.trim().lowercase()
                    val results = remember(all, q) {
                        if (q.isBlank()) {
                            all
                        } else {
                            all.filter {
                                it.name.en.lowercase().contains(q) ||
                                    it.name.zh.lowercase().contains(q) ||
                                    it.device.lowercase().contains(q) ||
                                    it.version.lowercase().contains(q)
                            }
                        }
                    }
                    val listTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() +
                        GlassSearchOverlayDefaults.BarHeight +
                        GlassSearchOverlayDefaults.VerticalPadding * 2 + 12.dp
                    LazyColumn(
                        state = searchListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = listTop,
                            bottom = contentPadding.calculateBottomPadding() + 24.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item {
                            Text(
                                text = l10n.strings.entryCount.fill("count" to results.size),
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.padding(start = 4.dp),
                            )
                        }
                        items(results) { rom ->
                            OsRomCard(rom, l10n) {
                                app.searchExpanded = false
                                app.push(
                                    Screen.DeviceDetail(rom.device, rom.name.pick(l10n.dataLang)),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OsRomCard(rom: OsRom, l10n: UiText, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = rom.name.pick(l10n.dataLang),
                    style = MiuixTheme.textStyles.title4,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = rom.version,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (rom.region.isNotBlank()) Tag(regionLabel(rom.region, l10n.locale))
                Tag(rom.branchName.pick(l10n.dataLang))
                Tag(if (rom.android.isBlank()) "—" else "Android ${rom.android}")
                Tag(rom.release)
            }
        }
    }
}
