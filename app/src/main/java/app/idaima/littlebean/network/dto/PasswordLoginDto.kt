package app.idaima.littlebean.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * 密码登录请求
 * 接口：POST api/account/v1/login
 */
@Serializable
data class PasswordLoginRequest(
    /** 国家代码，固定为 "+86" */
    val countryCode: String = "+86",
    /** 手机号 */
    val account: String,
    /** 加密后的密码 */
    val password: String,
    /** 签名（预留字段） */
    val sign: String = "",
    /** 时间戳（用于密码加密的时间戳） */
    val timestamp: String
)

/**
 * 密码登录响应
 */
@Serializable
data class PasswordLoginResponse(
    /** 用户ID */
    @SerialName("user_id")
    val userId: String,
    /** 访问令牌 */
    val token: String,
    /** 令牌有效期（秒） */
    val ttl: Long,
    /** 继续访问的URL */
    @SerialName("continue_url")
    val continueUrl: String,
    /** 云信 Token */
    @SerialName("accid_token")
    val accidToken: String,
    /** JWT Token */
    @SerialName("jwt_token")
    val jwtToken: String
)
