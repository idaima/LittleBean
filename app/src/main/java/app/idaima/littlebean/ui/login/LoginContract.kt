package app.idaima.littlebean.ui.login

import app.idaima.littlebean.mvi.UiEffect
import app.idaima.littlebean.mvi.UiEvent
import app.idaima.littlebean.mvi.UiState

/**
 * 登录页面数据状态
 */
data class LoginData(
    /** 是否正在登录中 */
    val isLogging: Boolean = false,
    /** 是否正在发送验证码 */
    val isSendingCode: Boolean = false,
    /** 验证码倒计时剩余秒数，0 表示未在倒计时 */
    val countdownSeconds: Int = 0,
    /** 缓存的签名 */
    val cachedSign: String? = null
)

/**
 * 登录页面 UI 状态别名
 */
typealias LoginUiState = UiState<LoginData>

/**
 * 登录页面用户事件
 */
sealed class LoginEvent : UiEvent {
    /**
     * 发送验证码
     * @param mobile 手机号
     */
    data class SendVerificationCode(val mobile: String) : LoginEvent()

    /**
     * 验证码登录
     * @param mobile 手机号
     * @param code 验证码
     */
    data class LoginWithCode(val mobile: String, val code: String) : LoginEvent()

    /**
     * 密码登录
     * @param mobile 手机号
     * @param password 密码
     */
    data class LoginWithPassword(val mobile: String, val password: String) : LoginEvent()

    /**
     * 重置登录状态
     */
    data object ResetState : LoginEvent()
}

/**
 * 登录页面副作用
 */
sealed class LoginEffect : UiEffect {
    /**
     * 登录成功，导航到主页
     */
    data object NavigateToMain : LoginEffect()

    /**
     * 显示 Toast 消息
     */
    data class ShowToast(val message: String) : LoginEffect()

    /**
     * 验证码发送成功，开始倒计时
     * @param ttl 倒计时秒数
     */
    data class StartCountdown(val ttl: Int) : LoginEffect()
}
