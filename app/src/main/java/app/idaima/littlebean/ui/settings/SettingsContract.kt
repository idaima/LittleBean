package app.idaima.littlebean.ui.settings

import app.idaima.littlebean.mvi.UiEffect
import app.idaima.littlebean.mvi.UiEvent
import app.idaima.littlebean.mvi.UiState

/**
 * 网络类型枚举
 */
enum class NetworkType(val displayName: String) {
    ALL("移动网络/WIFI"),
    WIFI_ONLY("仅WIFI")
}

/**
 * 主题模式枚举
 */
enum class ThemeMode(val displayName: String) {
    AUTO("自动"),
    DARK("深色"),
    LIGHT("浅色")
}

/**
 * 设置页面数据
 */
data class SettingsData(
    val uploadNetworkType: NetworkType = NetworkType.ALL,
    val downloadNetworkType: NetworkType = NetworkType.ALL,
    val themeMode: ThemeMode = ThemeMode.AUTO,
    val dynamicColor: Boolean = true,
    // 弹窗状态
    val showDisclaimerDialog: Boolean = false,
    val showLogoutDialog: Boolean = false
)

/**
 * 设置页面 UI 状态别名
 */
typealias SettingsUiState = UiState<SettingsData>

/**
 * 设置页面用户事件
 */
sealed class SettingsEvent : UiEvent {
    data object LoadSettings : SettingsEvent()
    data class UpdateUploadNetworkType(val type: NetworkType) : SettingsEvent()
    data class UpdateDownloadNetworkType(val type: NetworkType) : SettingsEvent()
    data class UpdateThemeMode(val mode: ThemeMode) : SettingsEvent()
    data class UpdateDynamicColor(val enabled: Boolean) : SettingsEvent()
    data class NavigateToWebView(val title: String, val url: String) : SettingsEvent()
    data object NavigateToAbout : SettingsEvent()

    // 弹窗事件
    data object ShowDisclaimer : SettingsEvent()
    data object DismissDisclaimer : SettingsEvent()
    data object ShowLogoutConfirm : SettingsEvent()
    data object DismissLogoutConfirm : SettingsEvent()
    data object ConfirmLogout : SettingsEvent()
}

/**
 * 设置页面副作用
 */
sealed class SettingsEffect : UiEffect {
    data class NavigateToWebView(val title: String, val url: String) : SettingsEffect()
    data object NavigateToAbout : SettingsEffect()
    data object NavigateToLogin : SettingsEffect()
}
