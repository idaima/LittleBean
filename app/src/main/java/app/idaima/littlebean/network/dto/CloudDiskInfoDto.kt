package app.idaima.littlebean.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * 云空间信息响应
 * 接口：GET xiaobien-api/diandubi/v1/disk/info
 */
@Serializable
data class CloudDiskInfoResponse(
    /** 使用百分比 (0.0 - 1.0) */
    val percent: Double = 0.0,
    /** 资源数量（音频数量） */
    @SerialName("resource_num")
    val resourceNum: Int = 0,
    /** 已使用空间 (MB) */
    @SerialName("using_space")
    val usingSpace: Double = 0.0,
    /** 总空间限制 (MB) */
    @SerialName("size_limit")
    val sizeLimit: Int = 0,
    /** 限制警告信息 */
    @SerialName("limit_warm")
    val limitWarm: String = "",
    /** 云管理地址 URL */
    @SerialName("cloud_url")
    val cloudUrl: String = "",
    /** 剩余可用空间 (MB) */
    @SerialName("free_space")
    val freeSpace: Double = 0.0,
    /** 是否可领取奖励: 0-否, 1-是 */
    @SerialName("can_get_awards")
    val canGetAwards: Int = 0
)
