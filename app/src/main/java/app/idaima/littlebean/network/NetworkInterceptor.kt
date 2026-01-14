package app.idaima.littlebean.network

import app.idaima.littlebean.data.AuthEventManager
import app.idaima.littlebean.data.TokenManager
import app.idaima.littlebean.data.UserManager
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 请求头拦截器
 * 添加通用请求头
 */
@Singleton
class HeaderInterceptor @Inject constructor() : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()

        val newRequest = originalRequest.newBuilder()
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .header("x-hb-client-type", "xiaobien-pc")
            .build()

        return chain.proceed(newRequest)
    }
}

/**
 * Token 认证拦截器
 * 自动添加 Authorization 请求头
 */
@Singleton
class AuthInterceptor @Inject constructor(
    private val tokenManager: TokenManager
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()

        // 从 TokenManager 获取 token
        val token = runBlocking {
            tokenManager.getTokenSync()
        }

        // 如果 token 为空，直接发起请求
        if (token.isNullOrEmpty()) {
            return chain.proceed(originalRequest)
        }

        // 添加 Authorization 请求头
        val newRequest = originalRequest.newBuilder()
            .header("Authorization", "Bearer $token")
            .build()

        return chain.proceed(newRequest)
    }
}

/**
 * 响应拦截器
 * 处理通用响应逻辑，如 Token 过期等
 */
@Singleton
class ResponseInterceptor @Inject constructor(
    private val tokenManager: TokenManager,
    private val userManager: UserManager,
    private val authEventManager: AuthEventManager
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val response = chain.proceed(request)

        // 处理 Token 过期 (401)
        when (response.code) {
            401 -> {
                // Token 过期，清除本地 Token 和用户信息
                runBlocking {
                    tokenManager.clearToken()
                    userManager.clearUserInfo()
                }
                // 发送 Token 过期事件，通知 UI 层跳转登录页
                authEventManager.sendTokenExpiredEvent()
            }
        }

        return response
    }
}
