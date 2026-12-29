package com.miuier.hub.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.miuier.hub.HubAppState
import com.miuier.hub.Screen
import com.miuier.hub.data.HubRepository
import com.miuier.hub.data.I18nText
import com.miuier.hub.data.XmsAppDetail
import com.miuier.hub.data.XmsAppEntry
import com.miuier.hub.data.XmsDeviceEntry
import com.miuier.hub.data.XmsDownloadRequest
import com.miuier.hub.data.XmsDownloadResult
import com.miuier.hub.data.XmsGroup
import com.miuier.hub.data.XmsGroupDevice
import com.miuier.hub.data.XmsLog
import com.miuier.hub.data.XmsPush
import com.miuier.hub.data.XmsStatus
import com.miuier.hub.data.XmsUpdate
import com.miuier.hub.data.findXmsUpdates
import com.miuier.hub.data.pickXmsLog
import com.miuier.hub.platform.DownloadRequest
import com.miuier.hub.platform.LocalDevice
import com.miuier.hub.platform.rememberDownloader
import com.miuier.hub.platform.rememberInstalledApps
import com.miuier.hub.ui.components.AsyncContent
import com.miuier.hub.ui.components.LocalPageActive
import com.miuier.hub.ui.components.Tag
import com.miuier.hub.ui.components.rememberAsync
import com.miuier.hub.ui.components.rememberScreenListState
import com.miuier.hub.ui.formatBytes
import com.miuier.hub.ui.i18n.UiText
import com.miuier.hub.ui.i18n.fill
import com.miuier.hub.ui.regionLabel
import com.miuier.hub.ui.theme.HubIcons
import com.miuier.hub.ui.xmsFileVersion
import com.miuier.hub.ui.xmsTypeLabel
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassSearchOverlay
import top.yukonga.miuix.kmp.glass.GlassSearchOverlayDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 应用更新（XMS / SOTA）首页：按机型 / 按应用两个入口。
 *
 * 数据来自 `v3/xms/index.json`。它只是一张总表，详情（推送明细、安装包、日志）
 * 在各自的 `apps/{pkg}.json` 与 `devices/{device}.json` 里，点进去才拉。
 */
@Composable
fun XmsScreen(app: HubAppState, contentPadding: PaddingValues, scrollBehavior: ScrollBehavior) {
    val l10n = app.ui
    val listState = rememberScreenListState(app)
    // 搜索浮层自己的结果列表：和页面列表分开记滚动位置
    val searchListState = rememberLazyListState()
    val holder = rememberAsync("xmsIndex", onRefresh = app.repo::invalidate) { app.repo.xmsIndex() }

    // 本机已安装应用：Android 端才有值，桌面端为空表（不显示「可更新」页签）
    val installed = rememberInstalledApps()

    // 页签状态放在 AsyncContent 之外，下拉刷新不会把用户的选择清掉
    var tab by remember { mutableIntStateOf(0) }

    AsyncContent(holder, contentPadding, l10n.strings, scrollBehavior) { index ->
        // 本机装着、且数据里同类别有更高版本的应用
        val updates by produceState(emptyList<XmsUpdate>(), index, installed, app.local?.deviceType) {
            value = findXmsUpdates(
                index = index,
                installed = installed,
                deviceType = app.local?.deviceType ?: LocalDevice.TYPE_PHONE,
                detailOf = { pkg -> runCatching { app.repo.xmsApp(pkg) }.getOrNull() },
            )
        }
        val updatePkgs = remember(updates) { updates.mapTo(HashSet()) { it.entry.pkg } }
        val hasInstalled = installed.isNotEmpty()
        val tabs = buildList {
            add(l10n.strings.xmsByDevice)
            add(l10n.strings.xmsByApp)
            if (hasInstalled) {
                add(if (updates.isEmpty()) l10n.strings.xmsUpdates else "${l10n.strings.xmsUpdates} ${updates.size}")
            }
        }
        val selectedTab = tab.coerceIn(0, tabs.lastIndex)

        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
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
                        text = l10n.strings.xmsSub,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(start = 4.dp, bottom = 2.dp),
                    )
                }

                // 本机有可更新应用时提醒一次，点一下直接跳到「可更新」
                if (hasInstalled && updates.isNotEmpty() && selectedTab != 2) {
                    item {
                        Card(
                            onClick = { tab = 2 },
                            insideMargin = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = l10n.strings.xmsUpdateBanner.fill("count" to updates.size),
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(
                                    imageVector = HubIcons.ChevronForward,
                                    contentDescription = null,
                                    tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                item {
                    TabRow(
                        tabs = tabs,
                        selectedTabIndex = selectedTab,
                        onTabSelected = { tab = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                item {
                    val summary = when (selectedTab) {
                        0 -> l10n.strings.totalDevices.fill("count" to index.devices.size)
                        1 -> l10n.strings.xmsApps.fill("count" to index.apps.size)
                        else -> l10n.strings.xmsApps.fill("count" to updates.size)
                    }
                    Text(
                        text = summary,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(start = 4.dp, top = 2.dp),
                    )
                }

                when (selectedTab) {
                    0 -> {
                        if (index.devices.isEmpty()) item { EmptyHint(l10n.strings.xmsEmpty) }
                        items(index.devices, key = { "device:${it.device}" }) { entry ->
                            XmsDeviceRow(entry, l10n) {
                                app.push(
                                    Screen.XmsDevice(entry.device, nameOf(entry.name, entry.device, l10n)),
                                )
                            }
                        }
                    }

                    1 -> {
                        if (index.apps.isEmpty()) item { EmptyHint(l10n.strings.xmsEmpty) }
                        items(index.apps, key = { "app:${it.pkg}" }) { entry ->
                            XmsAppRow(entry, l10n, updatable = entry.pkg in updatePkgs) {
                                app.push(
                                    Screen.XmsAppDetail(entry.pkg, nameOf(entry.name, entry.pkg, l10n)),
                                )
                            }
                        }
                    }

                    else -> {
                        if (updates.isEmpty()) {
                            item { EmptyHint(l10n.strings.xmsNoUpdates) }
                        }
                        items(updates, key = { "update:${it.entry.pkg}" }) { update ->
                            XmsUpdateRow(app.repo, update, l10n) {
                                app.push(
                                    Screen.XmsAppDetail(
                                        update.entry.pkg,
                                        nameOf(update.entry.name, update.entry.pkg, l10n),
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            if (LocalPageActive.current) {
                GlassSearchOverlay(
                    expanded = app.searchExpanded,
                    onDismissRequest = { app.searchExpanded = false },
                    label = l10n.strings.xmsSearchPlaceholder,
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
                    // 搜索沿用当前页签的维度：按机型 / 按应用 / 可更新
                    val devices = remember(index, q) {
                        index.devices.filter { entry ->
                            q.isBlank() ||
                                entry.device.lowercase().contains(q) ||
                                entry.name.zh.lowercase().contains(q) ||
                                entry.name.en.lowercase().contains(q)
                        }
                    }
                    val apps = remember(index, q) {
                        index.apps.filter { entry ->
                            q.isBlank() ||
                                entry.pkg.lowercase().contains(q) ||
                                entry.name.zh.lowercase().contains(q) ||
                                entry.name.en.lowercase().contains(q)
                        }
                    }
                    val matchedUpdates = remember(updates, q) {
                        if (q.isBlank()) {
                            updates
                        } else {
                            updates.filter { update ->
                                update.entry.pkg.lowercase().contains(q) ||
                                    update.entry.name.zh.lowercase().contains(q) ||
                                    update.entry.name.en.lowercase().contains(q)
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
                            val summary = when (selectedTab) {
                                0 -> l10n.strings.totalDevices.fill("count" to devices.size)
                                1 -> l10n.strings.xmsApps.fill("count" to apps.size)
                                else -> l10n.strings.xmsApps.fill("count" to matchedUpdates.size)
                            }
                            Text(
                                text = summary,
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.padding(start = 4.dp),
                            )
                        }

                        when (selectedTab) {
                            0 -> {
                                if (devices.isEmpty()) item { EmptyHint(l10n.strings.xmsEmpty) }
                                items(devices, key = { "search-device:${it.device}" }) { entry ->
                                    XmsDeviceRow(entry, l10n) {
                                        app.searchExpanded = false
                                        app.push(
                                            Screen.XmsDevice(
                                                entry.device,
                                                nameOf(entry.name, entry.device, l10n),
                                            ),
                                        )
                                    }
                                }
                            }

                            1 -> {
                                if (apps.isEmpty()) item { EmptyHint(l10n.strings.xmsEmpty) }
                                items(apps, key = { "search-app:${it.pkg}" }) { entry ->
                                    XmsAppRow(entry, l10n, updatable = entry.pkg in updatePkgs) {
                                        app.searchExpanded = false
                                        app.push(
                                            Screen.XmsAppDetail(
                                                entry.pkg,
                                                nameOf(entry.name, entry.pkg, l10n),
                                            ),
                                        )
                                    }
                                }
                            }

                            else -> {
                                if (matchedUpdates.isEmpty()) {
                                    item {
                                        EmptyHint(
                                            if (updates.isEmpty()) l10n.strings.xmsNoUpdates
                                            else l10n.strings.xmsEmpty,
                                        )
                                    }
                                }
                                items(matchedUpdates, key = { "search-update:${it.entry.pkg}" }) { update ->
                                    XmsUpdateRow(app.repo, update, l10n) {
                                        app.searchExpanded = false
                                        app.push(
                                            Screen.XmsAppDetail(
                                                update.entry.pkg,
                                                nameOf(update.entry.name, update.entry.pkg, l10n),
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 单个应用的推送历史：按「XMS 版本 + 应用版本」归组，安装包 / 日志只展示一次 */
@Composable
fun XmsAppDetailScreen(
    app: HubAppState,
    pkg: String,
    contentPadding: PaddingValues,
    scrollBehavior: ScrollBehavior,
) {
    val l10n = app.ui
    val listState = rememberScreenListState(app)
    val holder = rememberAsync("xms-app", pkg, onRefresh = app.repo::invalidate) { app.repo.xmsApp(pkg) }

    AsyncContent(holder, contentPadding, l10n.strings, scrollBehavior) { detail ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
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
                Card(onClick = null, insideMargin = PaddingValues(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth()) {
                        Text(
                            text = nameOf(detail.name, detail.pkg, l10n),
                            style = MiuixTheme.textStyles.title3,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = detail.pkg,
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                        if (detail.apkName.isNotBlank()) {
                            Text(
                                text = detail.apkName,
                                style = MiuixTheme.textStyles.footnote2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = l10n.strings.totalDevices.fill("count" to detail.deviceCount) +
                                " · " + l10n.strings.xmsRecords + " " + detail.recordCount,
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
            }

            if (detail.groups.isEmpty()) {
                item { EmptyHint(l10n.strings.xmsEmpty) }
            }

            itemsIndexed(detail.groups, key = { _, group -> "${group.version}|${group.appVersion}" }) { _, group ->
                XmsGroupCard(app, pkg, group, l10n)
            }
        }
    }
}

/** 单个机型的推送历史：默认展开最新一条，历史推送折叠 */
@Composable
fun XmsDeviceScreen(
    app: HubAppState,
    device: String,
    contentPadding: PaddingValues,
    scrollBehavior: ScrollBehavior,
) {
    val l10n = app.ui
    val listState = rememberScreenListState(app)
    val holder = rememberAsync("xms-device", device, onRefresh = app.repo::invalidate) {
        app.repo.xmsDevice(device)
    }

    AsyncContent(holder, contentPadding, l10n.strings, scrollBehavior) { detail ->
        // 下标集合：初始只展开第一条（最新的那次推送）
        val expanded = remember(detail) { mutableStateListOf(0) }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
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
                Card(onClick = null, insideMargin = PaddingValues(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth()) {
                        Text(
                            text = nameOf(detail.name, detail.device, l10n),
                            style = MiuixTheme.textStyles.title3,
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = detail.device,
                                style = MiuixTheme.textStyles.footnote2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                            if (detail.region.isNotBlank()) {
                                Spacer(Modifier.width(8.dp))
                                Tag(regionLabel(detail.region, l10n.locale))
                            }
                        }
                    }
                }
            }

            if (detail.pushes.isEmpty()) {
                item { EmptyHint(l10n.strings.xmsEmpty) }
            }

            itemsIndexed(detail.pushes, key = { index, push -> "${push.version}-$index" }) { index, push ->
                XmsPushCard(
                    push = push,
                    expanded = expanded.contains(index),
                    onToggle = {
                        if (expanded.contains(index)) expanded.remove(index) else expanded.add(index)
                    },
                    l10n = l10n,
                    onOpenApp = { pkg, name ->
                        app.push(Screen.XmsAppDetail(pkg, name.ifBlank { pkg }))
                    },
                )
            }
        }
    }
}

// —— 列表项 ——

@Composable
private fun XmsDeviceRow(entry: XmsDeviceEntry, l10n: UiText, onClick: () -> Unit) {
    Card(onClick = onClick, insideMargin = PaddingValues(horizontal = 16.dp, vertical = 14.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = nameOf(entry.name, entry.device, l10n),
                    style = MiuixTheme.textStyles.title4,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = entry.device,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    if (entry.region.isNotBlank()) {
                        Spacer(Modifier.width(6.dp))
                        Tag(regionLabel(entry.region, l10n.locale))
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                entry.latest?.let { latest ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Tag(latest.version)
                        if (latest.os.isNotBlank()) {
                            Spacer(Modifier.width(4.dp))
                            Tag(latest.os)
                        }
                    }
                }
                Text(
                    text = l10n.strings.xmsApps.fill("count" to (entry.latest?.appCount ?: 0)),
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = HubIcons.ChevronForward,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun XmsAppRow(
    entry: XmsAppEntry,
    l10n: UiText,
    updatable: Boolean = false,
    onClick: () -> Unit,
) {
    Card(onClick = onClick, insideMargin = PaddingValues(horizontal = 16.dp, vertical = 14.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = nameOf(entry.name, entry.pkg, l10n),
                    style = MiuixTheme.textStyles.title4,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = entry.pkg,
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (entry.types.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        entry.types.forEach { type ->
                            val label = xmsTypeLabel(type, l10n.strings)
                            if (label.isNotBlank()) Tag(label)
                        }
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (updatable) {
                    Tag(
                        text = l10n.strings.xmsUpdates,
                        container = MiuixTheme.colorScheme.primaryContainer,
                        content = MiuixTheme.colorScheme.onPrimaryContainer,
                    )
                }
                if (entry.latestVersion.isNotBlank()) Tag(entry.latestVersion)
                Text(
                    text = l10n.strings.totalDevices.fill("count" to entry.deviceCount),
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = HubIcons.ChevronForward,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
            )
        }
    }
}

// —— 应用详情里的版本卡 ——

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun XmsGroupCard(app: HubAppState, pkg: String, group: XmsGroup, l10n: UiText) {
    Card(onClick = null, insideMargin = PaddingValues(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (group.version.isNotBlank()) Tag(group.version)
                if (group.os.isNotBlank()) Tag(group.os)
                val typeLabel = xmsTypeLabel(group.type, l10n.strings)
                if (typeLabel.isNotBlank()) Tag(typeLabel)
                if (group.isLatest) {
                    Tag(
                        text = l10n.strings.xmsLatest,
                        container = MiuixTheme.colorScheme.primaryContainer,
                        content = MiuixTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = l10n.strings.xmsAppVersion,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = group.appVersion.ifBlank { "—" },
                    style = MiuixTheme.textStyles.body1,
                )
            }

            if (group.file.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Tag("APK")
                    Spacer(Modifier.width(6.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = xmsFileVersion(group.file, group.appVersion),
                            style = MiuixTheme.textStyles.footnote1,
                        )
                        val meta = listOfNotNull(
                            formatBytes(group.size).ifBlank { null },
                            group.releaseDate.ifBlank { null }?.let { l10n.strings.release + " " + it },
                        ).joinToString(" · ")
                        if (meta.isNotBlank()) {
                            Text(
                                text = meta,
                                style = MiuixTheme.textStyles.footnote2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    }
                    XmsDownloadButton(app.repo, pkg, group, l10n)
                }
                if (group.md5.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "MD5: ${group.md5}",
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            if (group.logs.isEmpty()) {
                Text(
                    text = l10n.strings.noChangelog,
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            } else {
                XmsLogList(group.logs, l10n.dataLang)
            }

            if (group.devices.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = l10n.strings.totalDevices.fill("count" to group.devices.size),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Spacer(Modifier.height(4.dp))
                group.devices.forEach { device ->
                    XmsDeviceLinkRow(
                        name = nameOf(device.name, device.device, l10n),
                        code = device.device,
                        isLatest = device.isLatest,
                        romVersions = device.romVersions,
                        trailing = device.pushDate,
                        onClick = { app.push(Screen.XmsDevice(device.device, nameOf(device.name, device.device, l10n))) },
                    )
                }
            }
        }
    }
}

/** 挑一台可用于换签名链接的设备：最新且带系统版本 → 带系统版本 → 第一台 */
private fun XmsGroup.downloadTarget(): XmsGroupDevice? =
    devices.firstOrNull { it.isLatest && it.romVersions.isNotEmpty() }
        ?: devices.firstOrNull { it.romVersions.isNotEmpty() }
        ?: devices.firstOrNull()

/** 按挑好的设备向小米换签名地址；没有可用设备、或请求失败都返回 null */
private suspend fun requestXmsDownload(repo: HubRepository, pkg: String, group: XmsGroup): XmsDownloadResult? {
    val target = group.downloadTarget() ?: return null
    return runCatching {
        repo.xmsDownload(
            XmsDownloadRequest(
                pkg = pkg,
                code = target.code.ifBlank { target.device },
                region = target.region.ifBlank { "cn" },
                android = target.android,
                romVersion = target.romVersions.firstOrNull().orEmpty(),
                xmsVersion = group.version,
            ),
        )
    }.getOrNull()
}

/** 应用详情里最新的一版：优先 isLatest，否则取第一组 */
private fun XmsAppDetail.newestGroup(): XmsGroup? =
    groups.firstOrNull { it.isLatest } ?: groups.firstOrNull()

/**
 * 换取签名下载地址。链接与「机型 + 系统版本」绑定，所以先按网页端的规则挑一台设备：
 * 最新且带系统版本 → 带系统版本 → 第一台。
 */
@Composable
private fun XmsDownloadButton(repo: HubRepository, pkg: String, group: XmsGroup, l10n: UiText) {
    val target = remember(group) { group.downloadTarget() }
    if (target == null) return

    val scope = rememberCoroutineScope()
    val download = rememberDownloader()
    var loading by remember(group) { mutableStateOf(false) }
    var error by remember(group) { mutableStateOf("") }

    Column(horizontalAlignment = Alignment.End) {
        GlassIconButton(
            onClick = {
                if (loading) return@GlassIconButton
                loading = true
                error = ""
                scope.launch {
                    val result = requestXmsDownload(repo, pkg, group)

                    loading = false
                    when {
                        result == null -> error = l10n.strings.requestFailed
                        result.status == XmsStatus.AVAILABLE && result.urls.isNotEmpty() ->
                            download(DownloadRequest(result.urls.first(), result.fileName.ifBlank { pkg }))

                        result.status == XmsStatus.UNSIGNED -> error = l10n.strings.otaUnsigned
                        result.status == XmsStatus.NOTFOUND -> error = l10n.strings.otaNotFound
                        else -> error = l10n.strings.xmsDownloadFailed
                    }
                }
            },
            size = 40.dp,
        ) {
            Icon(
                imageVector = HubIcons.Download,
                contentDescription = l10n.strings.download,
                modifier = Modifier.size(20.dp),
                tint = if (loading) {
                    MiuixTheme.colorScheme.onSurfaceVariantSummary
                } else {
                    MiuixTheme.colorScheme.primary
                },
            )
        }
        if (error.isNotBlank()) {
            Text(
                text = error,
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.error,
            )
        }
    }
}

/**
 * 「可更新」页签的一行：本机版本 → 数据里的最新版本。
 * 点整行进应用详情；点右侧下载按钮直接拉最新一版的签名地址。
 */
@Composable
private fun XmsUpdateRow(repo: HubRepository, update: XmsUpdate, l10n: UiText, onClick: () -> Unit) {
    val scope = rememberCoroutineScope()
    val download = rememberDownloader()
    var loading by remember(update.entry.pkg) { mutableStateOf(false) }
    var error by remember(update.entry.pkg) { mutableStateOf("") }

    Card(onClick = onClick, insideMargin = PaddingValues(horizontal = 16.dp, vertical = 14.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = nameOf(update.entry.name, update.entry.pkg, l10n),
                        style = MiuixTheme.textStyles.title4,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = update.entry.pkg,
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = listOf(
                            l10n.strings.xmsInstalledVersion.fill(
                                "version" to update.installedVersion.ifBlank { "—" },
                            ),
                            l10n.strings.xmsLatestVersion.fill("version" to update.latestVersion),
                        ).joinToString(" · "),
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
                GlassIconButton(
                    onClick = {
                        if (loading) return@GlassIconButton
                        loading = true
                        error = ""
                        scope.launch {
                            // 必须取「本机类别 + 检测到的版本」那一条，不能用 newestGroup()：
                            // 总表里的最新版可能是平板包，下到手机上是错的
                            val detail = runCatching { repo.xmsApp(update.entry.pkg) }.getOrNull()
                            val group = detail?.groups?.firstOrNull {
                                it.type == update.type && it.appVersion == update.latestVersion
                            } ?: detail?.newestGroup()
                            val result = group?.let { requestXmsDownload(repo, update.entry.pkg, it) }

                            loading = false
                            when {
                                result == null -> error = l10n.strings.requestFailed
                                result.status == XmsStatus.AVAILABLE && result.urls.isNotEmpty() ->
                                    download(
                                        DownloadRequest(
                                            result.urls.first(),
                                            result.fileName.ifBlank { update.entry.pkg },
                                        ),
                                    )

                                result.status == XmsStatus.UNSIGNED -> error = l10n.strings.otaUnsigned
                                result.status == XmsStatus.NOTFOUND -> error = l10n.strings.otaNotFound
                                else -> error = l10n.strings.xmsDownloadFailed
                            }
                        }
                    },
                    size = 40.dp,
                ) {
                    Icon(
                        imageVector = HubIcons.Download,
                        contentDescription = l10n.strings.download,
                        modifier = Modifier.size(20.dp),
                        tint = if (loading) {
                            MiuixTheme.colorScheme.onSurfaceVariantSummary
                        } else {
                            MiuixTheme.colorScheme.primary
                        },
                    )
                }
            }
            if (error.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = error,
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.error,
                )
            }
        }
    }
}

// —— 机型详情里的推送卡 ——

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun XmsPushCard(
    push: XmsPush,
    expanded: Boolean,
    onToggle: () -> Unit,
    l10n: UiText,
    onOpenApp: (pkg: String, name: String) -> Unit,
) {
    Card(onClick = null, insideMargin = PaddingValues(0.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Tag(push.version)
                        if (push.os.isNotBlank()) Tag(push.os)
                        if (push.isLatest) {
                            Tag(
                                text = l10n.strings.xmsLatest,
                                container = MiuixTheme.colorScheme.primaryContainer,
                                content = MiuixTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = l10n.strings.xmsPushDate + " " + push.pushDate + " · " +
                            l10n.strings.xmsApps.fill("count" to push.pkgCnt),
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    if (push.romVersions.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            push.romVersions.forEach { Tag(it) }
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = HubIcons.ChevronForward,
                    contentDescription = if (expanded) l10n.strings.collapse else l10n.strings.expand,
                    modifier = Modifier.size(16.dp).rotate(if (expanded) -90f else 90f),
                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }

            if (expanded) {
                Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 14.dp)) {
                    if (push.notice.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = l10n.strings.attentions,
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                        Spacer(Modifier.height(2.dp))
                        // notice 本身已经是「· 一行一条」的排版，直接按行铺开，不要再补前缀
                        push.notice.split('\n').filter { it.isNotBlank() }.forEach { line ->
                            Text(
                                text = line,
                                style = MiuixTheme.textStyles.footnote2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    push.apps.forEach { app ->
                        Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = nameOf(app.name, app.pkg, l10n),
                                        style = MiuixTheme.textStyles.body1,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (app.pkg.isNotBlank()) {
                                        Text(
                                            text = app.pkg,
                                            style = MiuixTheme.textStyles.footnote2,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                val typeLabel = xmsTypeLabel(app.type, l10n.strings)
                                if (typeLabel.isNotBlank()) Tag(typeLabel)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = app.version.ifBlank { "—" },
                                    style = MiuixTheme.textStyles.footnote1,
                                )
                            }
                            if (app.logs.isNotEmpty()) {
                                Spacer(Modifier.height(2.dp))
                                XmsLogList(app.logs, l10n.dataLang)
                            }
                            if (app.file.isNotBlank()) {
                                Text(
                                    text = "APK · " + xmsFileVersion(app.file, app.version),
                                    style = MiuixTheme.textStyles.footnote2,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { onOpenApp(app.pkg, nameOf(app.name, app.pkg, l10n)) }
                                        .padding(vertical = 4.dp),
                                )
                            }
                        }
                    }

                    push.extra.forEach { extra ->
                        Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                            Text(
                                text = extra.name.pick(l10n.dataLang),
                                style = MiuixTheme.textStyles.body1,
                            )
                            if (extra.logs.isNotEmpty()) {
                                Spacer(Modifier.height(2.dp))
                                XmsLogList(extra.logs, l10n.dataLang)
                            }
                        }
                    }
                }
            }
        }
    }
}

// —— 通用小件 ——

@Composable
private fun XmsDeviceLinkRow(
    name: String,
    code: String,
    isLatest: Boolean,
    romVersions: List<String>,
    trailing: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = name,
                    style = MiuixTheme.textStyles.body2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (isLatest) {
                    Spacer(Modifier.width(4.dp))
                    Tag("★")
                }
            }
            Text(
                text = code,
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (romVersions.isNotEmpty()) {
            // 右侧版本列表可能很长，必须限制在剩余的一半宽度内测量；
            // 否则会先占满整行，把左侧机型名挤成逐字竖排。
            Column(
                modifier = Modifier.weight(1f).padding(start = 8.dp),
                horizontalAlignment = Alignment.End,
            ) {
                Text(
                    text = romVersions.joinToString(" / "),
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                )
                Text(
                    text = trailing,
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
    }
}

/** 多语言日志：每行取当前语言，缺失回落 en / zh */
@Composable
private fun XmsLogList(logs: List<XmsLog>, lang: String) {
    val lines = remember(logs, lang) {
        logs.map { pickXmsLog(it, lang) }.filter { it.isNotBlank() }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        lines.forEach { line ->
            Row(Modifier.fillMaxWidth()) {
                Text(
                    text = "·",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = line,
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
    }
}

@Composable
private fun EmptyHint(text: String) {
    Box(Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
        Text(
            text = text,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }
}

private fun nameOf(name: I18nText, fallback: String, l10n: UiText): String {
    val picked = name.pick(l10n.dataLang)
    // I18nText.pick 在两边都为空时返回 “—”，这时退回代号比留个破折号有用
    return if (picked.isBlank() || picked == "—") fallback else picked
}
