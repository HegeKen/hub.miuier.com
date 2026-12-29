package com.miuier.hub.ui.theme

import androidx.compose.ui.graphics.vector.ImageVector
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Copy
import top.yukonga.miuix.kmp.icon.symbol.Desktop
import top.yukonga.miuix.kmp.icon.symbol.Download
import top.yukonga.miuix.kmp.icon.symbol.Folder
import top.yukonga.miuix.kmp.icon.symbol.FoldingScreenMyDevice
import top.yukonga.miuix.kmp.icon.symbol.GridView
import top.yukonga.miuix.kmp.icon.symbol.Install
import top.yukonga.miuix.kmp.icon.symbol.Link
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.PadDevice
import top.yukonga.miuix.kmp.icon.symbol.PhoneBackupRestore
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.Update
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.toImageVector

/**
 * 界面用到的图标。
 *
 * MIUIX 0.9.5 移除了旧的 `miuix-icons`（`MiuixIcons.Demibold.*`），改用可变字重的
 * `miuix-icons-symbol`。`MiuixIcons.Symbol.*` 本身不是 `ImageVector`，这里统一按
 * Demibold 字重固化成 `ImageVector`，调用处仍然只传 `ImageVector`，不用到处写转换。
 */
object HubIcons {
    val Back: ImageVector = MiuixIcons.Symbol.Back.toImageVector(SymbolWeights.Demibold)
    val ChevronForward: ImageVector = MiuixIcons.Symbol.ChevronForward.toImageVector(SymbolWeights.Demibold)
    val Close: ImageVector = MiuixIcons.Symbol.Close1.toImageVector(SymbolWeights.Demibold)
    val Copy: ImageVector = MiuixIcons.Symbol.Copy.toImageVector(SymbolWeights.Demibold)
    // 底栏图标统一用浅色线框风格；MIUIX 中 Device / HomeScreen 为实心，
    // 这里用语义相近的 GridView / Desktop 保持与 Folder / Update / Settings 一致。
    val Device: ImageVector = MiuixIcons.Symbol.GridView.toImageVector(SymbolWeights.Demibold)
    val Download: ImageVector = MiuixIcons.Symbol.Download.toImageVector(SymbolWeights.Demibold)
    val Folder: ImageVector = MiuixIcons.Symbol.Folder.toImageVector(SymbolWeights.Demibold)
    val FoldingScreenMyDevice: ImageVector =
        MiuixIcons.Symbol.FoldingScreenMyDevice.toImageVector(SymbolWeights.Demibold)
    val HomeScreen: ImageVector = MiuixIcons.Symbol.Desktop.toImageVector(SymbolWeights.Demibold)
    val Install: ImageVector = MiuixIcons.Symbol.Install.toImageVector(SymbolWeights.Demibold)
    val Link: ImageVector = MiuixIcons.Symbol.Link.toImageVector(SymbolWeights.Demibold)
    val MyDevice: ImageVector =
        MiuixIcons.Symbol.PhoneBackupRestore.toImageVector(SymbolWeights.Demibold)
    val Ok: ImageVector = MiuixIcons.Symbol.Ok.toImageVector(SymbolWeights.Demibold)
    val PadDevice: ImageVector = MiuixIcons.Symbol.PadDevice.toImageVector(SymbolWeights.Demibold)
    val Search: ImageVector = MiuixIcons.Symbol.Search.toImageVector(SymbolWeights.Demibold)
    val Settings: ImageVector = MiuixIcons.Symbol.Settings.toImageVector(SymbolWeights.Demibold)
    val Update: ImageVector = MiuixIcons.Symbol.Update.toImageVector(SymbolWeights.Demibold)
}
