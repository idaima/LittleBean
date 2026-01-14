package app.idaima.littlebean.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * 生成签名响应
 * 接口：GET api/sms/v1/gen_sign
 */
@Serializable
data class GenSignResponse(
    /** 签名字符串 */
    val sign: String,
    /** 过期时间（秒） */
    val expire: Int
)

/**
 * 发送验证码请求
 * 接口：POST api/sms/v1/codes
 */
@Serializable
data class SendCodeRequest(
    /** 类型，固定为 "login" */
    val type: String = "login",
    /** 手机号 */
    val mobile: String,
    /** 国家代码，固定为 "+86" */
    @SerialName("country_code")
    val countryCode: String = "+86",
    /** 签名，来自 genSign 接口 */
    val sign: String,
    /** 来源，固定为 "xiaobien" */
    val source: String = "xiaobien"
)

/**
 * 发送验证码响应
 */
@Serializable
data class SendCodeResponse(
    /** 倒计时秒数 */
    val ttl: Int
)

/**
 * 校验验证码请求
 * 接口：POST api/sms/v1/verify_code
 */
@Serializable
data class VerifyCodeRequest(
    /** 类型，固定为 "login" */
    val type: String = "login",
    /** 手机号 */
    val mobile: String,
    /** 国家代码，固定为 "+86" */
    @SerialName("country_code")
    val countryCode: String = "+86",
    /** 签名，来自 genSign 接口 */
    val sign: String,
    /** 验证码 */
    val code: String
)

/**
 * 校验验证码响应
 */
@Serializable
data class VerifyCodeResponse(
    /** 校验结果，"pass" 表示通过 */
    val result: String
) {
    /** 验证码是否校验通过 */
    val isPass: Boolean
        get() = result == "pass"
}

/**
 * 手机号登录请求
 * 接口：POST api/account/v1/login/mobile
 */
@Serializable
data class MobileLoginRequest(
    /** 手机号 */
    val mobile: String,
    /** 短信验证码 */
    val smscode: String,
    /** 手机号国家代码，固定为 "+86" */
    @SerialName("mobile_country_code")
    val mobileCountryCode: String = "+86"
)

/**
 * 手机号登录响应
 */
@Serializable
data class MobileLoginResponse(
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
