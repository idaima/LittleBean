package app.idaima.littlebean.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * 用户信息响应
 * 接口：GET api/account/v1/user
 */
@Serializable
data class UserInfoResponse(
    /** 用户ID */
    @SerialName("user_id")
    val userId: String = "",
    /** 用户名 */
    @SerialName("user_name")
    val userName: String = "",
    /** 头像URL */
    val avatar: String = "",
    /** 头像缩略图URL */
    @SerialName("avatar_thumb")
    val avatarThumb: String = "",
    /** 生日 */
    val birthday: String = "",
    /** 简介 */
    @SerialName("brief_intro")
    val briefIntro: String = "",
    /** 个性签名 */
    val signature: String = "",
    /** 性别：0-未知，1-男，2-女 */
    val sex: String = "",
    /** 角色列表 */
    val role: List<String> = emptyList(),
    /** 手机号 */
    @SerialName("mobile_phone")
    val mobilePhone: String = "",
    /** 国家代码 */
    @SerialName("country_code")
    val countryCode: String = "",
    /** 微信昵称 */
    @SerialName("we_nick_name")
    val weNickName: String = "",
    /** 用户余额 */
    @SerialName("user_money")
    val userMoney: String = "",
    /** 积分 */
    @SerialName("pay_points")
    val payPoints: String = "",
    /** 是否绑定微信：0-未绑定，1-已绑定 */
    @SerialName("is_bind_wechat")
    val isBindWechat: Int = 0,
    /** 是否是专家用户：0-否，1-是 */
    @SerialName("is_expert_user")
    val isExpertUser: Int = 0,
    /** 封面图列表 */
    val covers: List<String> = emptyList()
)
