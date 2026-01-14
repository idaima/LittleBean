package app.idaima.littlebean.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.idaima.littlebean.mvi.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 登录 ViewModel
 * 使用 MVI 架构管理登录状态
 */
@HiltViewModel
class LoginViewModel @Inject constructor(
    private val loginRepository: LoginRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<LoginUiState>(UiState.Success(LoginData()))
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private val _effect = MutableSharedFlow<LoginEffect>()
    val effect: SharedFlow<LoginEffect> = _effect.asSharedFlow()

    /**
     * 处理用户事件
     */
    fun onEvent(event: LoginEvent) {
        when (event) {
            is LoginEvent.SendVerificationCode -> sendVerificationCode(event.mobile)
            is LoginEvent.LoginWithCode -> loginWithCode(event.mobile, event.code)
            is LoginEvent.LoginWithPassword -> loginWithPassword(event.mobile, event.password)
            is LoginEvent.ResetState -> resetState()
        }
    }

    /**
     * 发送验证码
     */
    private fun sendVerificationCode(mobile: String) {
        val currentData = getCurrentData() ?: return
        if (currentData.isSendingCode) return

        viewModelScope.launch {
            updateData { copy(isSendingCode = true) }

            loginRepository.sendVerificationCode(mobile)
                .onSuccess { (sign, ttl) ->
                    updateData {
                        copy(
                            isSendingCode = false,
                            cachedSign = sign,
                            countdownSeconds = ttl
                        )
                    }
                    _effect.emit(LoginEffect.StartCountdown(ttl))
                }
                .onFailure { e ->
                    val message = e.message ?: "发送验证码失败"
                    updateData { copy(isSendingCode = false) }
                    _effect.emit(LoginEffect.ShowToast(message))
                }
        }
    }

    /**
     * 验证码登录
     */
    private fun loginWithCode(mobile: String, code: String) {
        val currentData = getCurrentData() ?: return
        if (currentData.isLogging) return

        viewModelScope.launch {
            updateData { copy(isLogging = true) }

            loginRepository.loginWithSmsCode(
                mobile = mobile,
                code = code,
                sign = currentData.cachedSign
            )
                .onSuccess {
                    updateData { copy(isLogging = false) }
                    _effect.emit(LoginEffect.NavigateToMain)
                }
                .onFailure { e ->
                    val message = e.message ?: "登录失败"
                    updateData { copy(isLogging = false) }
                    _effect.emit(LoginEffect.ShowToast(message))
                }
        }
    }

    /**
     * 密码登录
     */
    private fun loginWithPassword(mobile: String, password: String) {
        val currentData = getCurrentData() ?: return
        if (currentData.isLogging) return

        viewModelScope.launch {
            updateData { copy(isLogging = true) }

            loginRepository.loginWithPassword(
                mobile = mobile,
                password = password
            )
                .onSuccess {
                    updateData { copy(isLogging = false) }
                    _effect.emit(LoginEffect.NavigateToMain)
                }
                .onFailure { e ->
                    val message = e.message ?: "登录失败"
                    updateData { copy(isLogging = false) }
                    _effect.emit(LoginEffect.ShowToast(message))
                }
        }
    }

    /**
     * 重置状态
     */
    private fun resetState() {
        _uiState.value = UiState.Success(LoginData())
    }

    /**
     * 获取当前数据
     */
    private fun getCurrentData(): LoginData? {
        return (_uiState.value as? UiState.Success)?.data
    }

    /**
     * 更新数据
     */
    private inline fun updateData(transform: LoginData.() -> LoginData) {
        _uiState.update { currentState ->
            when (currentState) {
                is UiState.Success -> UiState.Success(currentState.data.transform())
                else -> currentState
            }
        }
    }
}
