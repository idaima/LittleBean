package app.idaima.littlebean.network

import kotlinx.serialization.Serializable

/**
 * 通用 API 响应封装
 * @param T 响应数据类型
 */
@Serializable
data class ApiResponse<T>(
    val code: Int = 0,
    val message: String = "",
    val data: T? = null
) {
    /**
     * 判断请求是否成功
     */
    val isSuccess: Boolean
        get() = code == 200 || code == 0

    /**
     * 判断请求是否失败
     */
    val isError: Boolean
        get() = !isSuccess

    companion object {
        /**
         * 创建成功响应
         */
        fun <T> success(data: T): ApiResponse<T> {
            return ApiResponse(code = 200, message = "success", data = data)
        }

        /**
         * 创建错误响应
         */
        fun <T> error(code: Int, message: String): ApiResponse<T> {
            return ApiResponse(code = code, message = message, data = null)
        }
    }
}

/**
 * 网络请求结果封装
 */
sealed class NetworkResult<out T> {
    /**
     * 请求成功
     */
    data class Success<T>(val data: T) : NetworkResult<T>()

    /**
     * 请求失败
     */
    data class Error(
        val code: Int = -1,
        val message: String,
        val exception: Throwable? = null
    ) : NetworkResult<Nothing>()

    /**
     * 加载中
     */
    data object Loading : NetworkResult<Nothing>()

    /**
     * 判断是否成功
     */
    val isSuccess: Boolean
        get() = this is Success

    /**
     * 判断是否失败
     */
    val isError: Boolean
        get() = this is Error

    /**
     * 判断是否加载中
     */
    val isLoading: Boolean
        get() = this is Loading

    /**
     * 获取数据，如果失败则返回 null
     */
    fun getOrNull(): T? = when (this) {
        is Success -> data
        else -> null
    }

    /**
     * 获取数据，如果失败则返回默认值
     */
    fun getOrDefault(default: @UnsafeVariance T): T = when (this) {
        is Success -> data
        else -> default
    }

    /**
     * 获取错误信息
     */
    fun errorMessageOrNull(): String? = when (this) {
        is Error -> message
        else -> null
    }
}
