package app.idaima.littlebean.ui.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.idaima.littlebean.data.TokenManager
import app.idaima.littlebean.mvi.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Splash 页面 ViewModel
 * 使用 MVI 架构管理状态
 */
@HiltViewModel
class SplashViewModel @Inject constructor(
    private val tokenManager: TokenManager
) : ViewModel() {

    companion object {
        private const val MIN_SPLASH_DURATION = 1500L
    }

    private val _uiState = MutableStateFlow<SplashUiState>(UiState.Loading)
    val uiState: StateFlow<SplashUiState> = _uiState.asStateFlow()

    // 使用 replay = 1 确保导航 Effect 不会因为收集器还未开始监听而丢失
    private val _effect = MutableSharedFlow<SplashEffect>(replay = 1)
    val effect: SharedFlow<SplashEffect> = _effect.asSharedFlow()

    init {
        onEvent(SplashEvent.CheckLoginStatus)
    }

    /**
     * 处理用户事件
     */
    fun onEvent(event: SplashEvent) {
        when (event) {
            is SplashEvent.CheckLoginStatus -> checkLoginStatus()
        }
    }

    private fun checkLoginStatus() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading

            delay(MIN_SPLASH_DURATION)

            val isLoggedIn = tokenManager.isLoggedInSync()

            _uiState.value = UiState.Success(SplashData(isChecking = false))

            if (isLoggedIn) {
                _effect.emit(SplashEffect.NavigateToMain)
            } else {
                _effect.emit(SplashEffect.NavigateToLogin)
            }
        }
    }
}