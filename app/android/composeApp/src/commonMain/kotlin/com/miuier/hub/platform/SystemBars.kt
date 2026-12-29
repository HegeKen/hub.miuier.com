package com.miuier.hub.platform

import androidx.compose.runtime.Composable

/**
 * 按当前 App 实际生效的主题（深色 / 浅色）同步系统状态栏、导航栏的图标明暗。
 *
 * 不能只依赖 `enableEdgeToEdge()` 的自动判断：它读的是系统 `uiMode`，
 * 而 App 内可以单独切换主题（跟随系统 / 浅色 / 深色），系统浅色 + App 深色时
 * 状态栏图标会继续用深色，在黑色顶栏上几乎不可见（反之亦然）。
 */
@Composable
expect fun PlatformSystemBars(dark: Boolean)
