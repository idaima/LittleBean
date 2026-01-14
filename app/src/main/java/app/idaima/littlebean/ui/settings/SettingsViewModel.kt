package app.idaima.littlebean.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.idaima.littlebean.data.SettingsPreferences
import app.idaima.littlebean.data.TokenManager
import app.idaima.littlebean.data.UserManager
import app.idaima.littlebean.mvi.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 设置页面 ViewModel
 * 使用 MVI 架构管理状态
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsPreferences: SettingsPreferences,
    private val tokenManager: TokenManager,
    private val userManager: UserManager
) : ViewModel() {

    private val _uiState = MutableStateFlow<SettingsUiState>(UiState.Initial)
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val _effect = MutableSharedFlow<SettingsEffect>()
    val effect: SharedFlow<SettingsEffect> = _effect.asSharedFlow()

    init {
        onEvent(SettingsEvent.LoadSettings)
    }

    /**
     * 处理用户事件
     */
    fun onEvent(event: SettingsEvent) {
        when (event) {
            is SettingsEvent.LoadSettings -> loadSettings()
            is SettingsEvent.UpdateUploadNetworkType -> updateUploadNetworkType(event.type)
            is SettingsEvent.UpdateDownloadNetworkType -> updateDownloadNetworkType(event.type)
            is SettingsEvent.UpdateThemeMode -> updateThemeMode(event.mode)
            is SettingsEvent.UpdateDynamicColor -> updateDynamicColor(event.enabled)
            is SettingsEvent.NavigateToWebView -> navigateToWebView(event.title, event.url)
            is SettingsEvent.NavigateToAbout -> navigateToAbout()
            is SettingsEvent.ShowDisclaimer -> showDisclaimer()
            is SettingsEvent.DismissDisclaimer -> dismissDisclaimer()
            is SettingsEvent.ShowLogoutConfirm -> showLogoutConfirm()
            is SettingsEvent.DismissLogoutConfirm -> dismissLogoutConfirm()
            is SettingsEvent.ConfirmLogout -> confirmLogout()
        }
    }

    private fun navigateToWebView(title: String, url: String) {
        viewModelScope.launch {
            _effect.emit(SettingsEffect.NavigateToWebView(title, url))
        }
    }

    private fun navigateToAbout() {
        viewModelScope.launch {
            _effect.emit(SettingsEffect.NavigateToAbout)
        }
    }

    private fun showDisclaimer() {
        updateDialogState(showDisclaimerDialog = true)
    }

    private fun dismissDisclaimer() {
        updateDialogState(showDisclaimerDialog = false)
    }

    private fun showLogoutConfirm() {
        updateDialogState(showLogoutDialog = true)
    }

    private fun dismissLogoutConfirm() {
        updateDialogState(showLogoutDialog = false)
    }

    private fun confirmLogout() {
        viewModelScope.launch {
            // 先关闭弹窗
            updateDialogState(showLogoutDialog = false)
            // 清除用户数据
            tokenManager.clearToken()
            userManager.clearUserInfo()
            // 发出导航到登录页的 Effect
            _effect.emit(SettingsEffect.NavigateToLogin)
        }
    }

    /**
     * 更新弹窗状态的辅助方法
     */
    private fun updateDialogState(
        showDisclaimerDialog: Boolean? = null,
        showLogoutDialog: Boolean? = null
    ) {
        val currentState = _uiState.value
        if (currentState is UiState.Success) {
            _uiState.value = UiState.Success(
                currentState.data.copy(
                    showDisclaimerDialog = showDisclaimerDialog
                        ?: currentState.data.showDisclaimerDialog,
                    showLogoutDialog = showLogoutDialog ?: currentState.data.showLogoutDialog
                )
            )
        }
    }

    private fun loadSettings() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading

            try {
                combine(
                    settingsPreferences.uploadNetworkType,
                    settingsPreferences.downloadNetworkType,
                    settingsPreferences.themeMode,
                    settingsPreferences.dynamicColor
                ) { upload, download, theme, dynamic ->
                    SettingsData(
                        uploadNetworkType = upload,
                        downloadNetworkType = download,
                        themeMode = theme,
                        dynamicColor = dynamic
                    )
                }.collect { data ->
                    _uiState.value = UiState.Success(data)
                }
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "加载设置失败", e)
            }
        }
    }

    private fun updateUploadNetworkType(type: NetworkType) {
        viewModelScope.launch {
            settingsPreferences.saveUploadNetworkType(type)
        }
    }

    private fun updateDownloadNetworkType(type: NetworkType) {
        viewModelScope.launch {
            settingsPreferences.saveDownloadNetworkType(type)
        }
    }

    private fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsPreferences.saveThemeMode(mode)
        }
    }

    private fun updateDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            settingsPreferences.saveDynamicColor(enabled)
        }
    }
}

