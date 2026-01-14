package app.idaima.littlebean.ui.splash

import app.idaima.littlebean.mvi.UiEffect
import app.idaima.littlebean.mvi.UiEvent
import app.idaima.littlebean.mvi.UiState

/**
 * Splash 页面数据
 */
data class SplashData(
    val isChecking: Boolean = true
)

/**
 * Splash 页面 UI 状态别名
 */
typealias SplashUiState = UiState<SplashData>

/**
 * Splash 页面用户事件
 */
sealed class SplashEvent : UiEvent {
    data object CheckLoginStatus : SplashEvent()
}

/**
 * Splash 页面副作用
 */
sealed class SplashEffect : UiEffect {
    data object NavigateToLogin : SplashEffect()
    data object NavigateToMain : SplashEffect()
}
