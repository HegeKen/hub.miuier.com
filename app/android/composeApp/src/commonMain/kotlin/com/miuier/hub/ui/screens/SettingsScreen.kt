package com.miuier.hub.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import com.miuier.hub.HubAppState
import com.miuier.hub.ThemeMode
import com.miuier.hub.data.AppLang
import com.miuier.hub.platform.rememberUrlOpener
import com.miuier.hub.ui.components.SectionCard
import com.miuier.hub.ui.components.rememberScreenListState
import com.miuier.hub.ui.i18n.UiText
import com.miuier.hub.ui.theme.HubIcons
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassDropdownPopup
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
import top.yukonga.miuix.kmp.glass.GlassPopupItem
import top.yukonga.miuix.kmp.glass.GlassPopupSizing
import top.yukonga.miuix.kmp.glass.glassPopupAnchorRow
import top.yukonga.miuix.kmp.glass.glassPopupAnchorValue
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 项目相关链接，与网页端 Footer.vue 用的是同一批 */
private const val REPO_URL = "https://github.com/HegeKen/hub.miuier.com"
private const val ISSUES_URL = "$REPO_URL/issues"
private const val AUTHOR_URL = "https://www.helilab.cn/#/"
private const val API_URL = "https://api.miuier.com/api/v3"

@Composable
fun SettingsScreen(
    app: HubAppState,
    contentPadding: PaddingValues,
    scrollBehavior: ScrollBehavior,
) {
    val l10n = app.ui
    val listState = rememberScreenListState(app)
    val openUrl = rememberUrlOpener()
    val themeModes = ThemeMode.entries.toList()

    // 玻璃下拉的采样源：只记录列表内容，弹窗本身画在这层之外，避免自采样。
    val backdrop = rememberLayerBackdrop()
    // 两个下拉各自一个锚点：弹窗按「设置行 / 当前值」的窗口坐标对齐。
    val themeAnchor = rememberGlassPopupAnchor()
    val languageAnchor = rememberGlassPopupAnchor()
    var opened by remember { mutableStateOf<SettingsDropdown?>(null) }
    var themeRowBounds by remember { mutableStateOf(Rect.Zero) }
    var languageRowBounds by remember { mutableStateOf(Rect.Zero) }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                // 记录内容层（含不透明底色），供玻璃下拉采样
                .layerBackdrop(backdrop)
                .background(MiuixTheme.colorScheme.surface)
                // 顶栏的大标题收起 + 悬浮按钮的方向判断，各接一条
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .nestedScroll(app.scrollToTop.nestedScrollConnection),
            contentPadding = PaddingValues(
                top = contentPadding.calculateTopPadding() + 8.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp,
            ),
            // 整页统一用「分组卡片」：间隔交给 LazyColumn，不用手写 Spacer
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                // 外观原本是三段 TabRow。MIUIX 的 TabRow 是 LazyRow，内部还会把选中项
                // 「居中」滚动一次（见 TabRow.kt 的 scrollToItem(selected, -centerOffset)），
                // 放进卡片后实测会整体右移、贴着卡片边缘被圆角切掉。
                // 参考 Updater-KMP 的做法（Android 版本 / 区域 / 运营商全是下拉行），
                // 这里改成和「语言」完全同款的玻璃下拉 —— 两张卡片结构一致，也就不用和布局打架。
                SectionCard(
                    title = l10n.strings.appearance,
                    modifier = CARD_MODIFIER,
                    insideMargin = DROPDOWN_CARD_INSIDE,
                    titlePadding = DROPDOWN_CARD_TITLE_PADDING,
                ) {
                    GlassDropdownRow(
                        value = themeModeLabel(app.themeMode, l10n),
                        anchor = themeAnchor,
                        onBoundsChange = { themeRowBounds = it },
                        onClick = { opened = SettingsDropdown.Theme },
                    )
                }
            }

            item {
                SectionCard(
                    title = l10n.strings.language,
                    modifier = CARD_MODIFIER,
                    insideMargin = DROPDOWN_CARD_INSIDE,
                    titlePadding = DROPDOWN_CARD_TITLE_PADDING,
                ) {
                    // 当前语言直接作为行的主文本，小标题「语言」交给 SectionCard
                    GlassDropdownRow(
                        value = app.lang.label,
                        anchor = languageAnchor,
                        onBoundsChange = { languageRowBounds = it },
                        onClick = { opened = SettingsDropdown.Language },
                    )
                }
            }

            item {
                SectionCard(l10n.strings.about, modifier = CARD_MODIFIER) {
                    Text("MiROMS HUB", style = MiuixTheme.textStyles.title4)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = l10n.strings.aboutSource,
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = API_URL,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = MiuixTheme.colorScheme.dividerLine)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = l10n.strings.appDisclaimer,
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }

            item {
                // 项目引导：仓库 / 问题反馈 / 作者主页，与网页端 Footer.vue 保持一致
                SectionCard(
                    title = l10n.strings.project,
                    modifier = CARD_MODIFIER,
                    insideMargin = ROW_CARD_INSIDE,
                    titlePadding = ROW_CARD_TITLE_PADDING,
                ) {
                    BasicComponent(
                        title = "GitHub",
                        summary = "HegeKen/hub.miuier.com",
                        onClick = { openUrl(REPO_URL) },
                    )
                    HorizontalDivider(color = MiuixTheme.colorScheme.dividerLine)
                    BasicComponent(
                        title = l10n.strings.feedback,
                        summary = "GitHub Issues",
                        onClick = { openUrl(ISSUES_URL) },
                    )
                    HorizontalDivider(color = MiuixTheme.colorScheme.dividerLine)
                    BasicComponent(
                        title = l10n.strings.authorSite,
                        summary = "helilab.cn",
                        onClick = { openUrl(AUTHOR_URL) },
                    )
                }
            }

            item {
                SectionCard(l10n.strings.builtWith, modifier = CARD_MODIFIER) {
                    // 标签在上、值在下（Updater-KMP 的 MessageTextView 形态）：
                    // 版本串很长，两列排版会把它挤成三行
                    Text(
                        text = "Compose Multiplatform 1.13.0 · MIUIX 0.9.5-rc06 · Kotlin 2.5.0",
                        style = MiuixTheme.textStyles.body2,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "© 2019 - 2026 MiROMS HUB",
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
        }

        // 弹窗放在整页 Box 的最后：不放进卡片 / LazyColumn，避免被它们的边界裁掉。
        GlassDropdownPopup(
            show = opened == SettingsDropdown.Theme,
            onDismissRequest = { opened = null },
            anchorBounds = themeRowBounds,
            backdrop = backdrop,
            anchor = themeAnchor,
        ) {
            themeModes.forEach { mode ->
                GlassPopupItem(
                    text = themeModeLabel(mode, l10n),
                    selected = mode == app.themeMode,
                    onClick = {
                        app.themeMode = mode
                        opened = null
                    },
                )
            }
        }

        GlassDropdownPopup(
            show = opened == SettingsDropdown.Language,
            onDismissRequest = { opened = null },
            anchorBounds = languageRowBounds,
            backdrop = backdrop,
            anchor = languageAnchor,
            // 21 种语言，限制一下高度免得弹层比屏幕还高
            sizing = GlassPopupSizing(maxHeight = 420.dp),
        ) {
            AppLang.entries.forEach { lang ->
                GlassPopupItem(
                    text = lang.label,
                    selected = lang == app.lang,
                    onClick = {
                        app.lang = lang
                        opened = null
                    },
                )
            }
        }
    }
}

/** 设置页里两个玻璃下拉的标识 */
private enum class SettingsDropdown { Theme, Language }

/**
 * 下拉设置行：左边当前值、右边箭头，整行可点。
 *
 * 行的窗口坐标上报给 [GlassDropdownPopup] 做定位；值文本额外挂 `glassPopupAnchorValue`，
 * 让弹窗按值的水平位置对齐（与 MIUI 下拉偏好一致）。
 */
@Composable
private fun GlassDropdownRow(
    value: String,
    anchor: GlassPopupAnchor,
    onBoundsChange: (Rect) -> Unit,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glassPopupAnchorRow(anchor)
            .onGloballyPositioned { onBoundsChange(it.boundsInWindow()) }
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = value,
            style = MiuixTheme.textStyles.body1,
            modifier = Modifier
                .weight(1f)
                .glassPopupAnchorValue(anchor),
        )
        Icon(
            imageVector = HubIcons.ChevronForward,
            contentDescription = null,
            modifier = Modifier.size(16.dp).rotate(90f),
            tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
        )
    }
}

/** 每个分组卡片左右各留 16dp 外边距 */
private val CARD_MODIFIER = Modifier.padding(horizontal = 16.dp)

/**
 * 内容是 MIUIX 行组件（`BasicComponent` / 下拉行）的卡片：这些行自带内边距，
 * 卡片左右不能再留白，否则行的按压反馈够不到卡片边缘；标题自己补 start 与行文字对齐。
 */
private val ROW_CARD_INSIDE = PaddingValues(vertical = 14.dp)
private val ROW_CARD_TITLE_PADDING = PaddingValues(start = 16.dp, bottom = 2.dp)

/**
 * 玻璃下拉行自己带左右 16dp、上下 15dp 内边距，所以卡片不再留内边距，
 * 让点击反馈能铺满整行；标题的上边距也由它自己补，保持和别的分组卡片一致。
 */
private val DROPDOWN_CARD_INSIDE = PaddingValues(0.dp)
private val DROPDOWN_CARD_TITLE_PADDING = PaddingValues(start = 16.dp, top = 14.dp, bottom = 2.dp)

/**
 * 主题模式的显示名。
 *
 * 放在这里而不是 `ThemeMode` 上：枚举不该反向依赖界面文案表，
 * 否则 `AppState.kt` 要 import 整个 i18n 包。
 */
private fun themeModeLabel(mode: ThemeMode, l10n: UiText): String = when (mode) {
    ThemeMode.System -> l10n.strings.themeSystem
    ThemeMode.Light -> l10n.strings.themeLight
    ThemeMode.Dark -> l10n.strings.themeDark
}
