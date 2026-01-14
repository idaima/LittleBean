package app.idaima.littlebean.data

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 认证事件
 */
sealed class AuthEvent {
    /**
     * Token 过期，需要重新登录
     */
    data object TokenExpired : AuthEvent()

    /**
     * 登录成功，需要刷新页面
     */
    data object LoginSuccess : AuthEvent()
}

/**
 * 认证事件管理器
 * 用于在 Interceptor 和 UI 层之间传递认证相关事件
 */
@Singleton
class AuthEventManager @Inject constructor() {

    private val _authEvents = MutableSharedFlow<AuthEvent>(
        replay = 0,
        extraBufferCapacity = 1
    )

    /**
     * 认证事件流
     */
    val authEvents = _authEvents.asSharedFlow()

    /**
     * 发送 Token 过期事件
     */
    fun sendTokenExpiredEvent() {
        _authEvents.tryEmit(AuthEvent.TokenExpired)
    }

    /**
     * 发送登录成功事件
     */
    fun sendLoginSuccessEvent() {
        _authEvents.tryEmit(AuthEvent.LoginSuccess)
    }
}
