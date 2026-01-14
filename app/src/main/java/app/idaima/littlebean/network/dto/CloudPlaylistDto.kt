package app.idaima.littlebean.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * 云盘播单列表响应
 * 接口：GET xiaobien-api/diandubi/v1/user/disk/dirs
 */
@Serializable
data class CloudPlaylistListResponse(
    val data: CloudPlaylistPageData? = null
)

/**
 * 云盘播单分页数据
 */
@Serializable
data class CloudPlaylistPageData(
    /** 当前页码 */
    val page: Int = 1,
    /** 下一页页码，-1 表示没有下一页 */
    @SerialName("next_page")
    val nextPage: Int = -1,
    /** 每页数量 */
    @SerialName("per_page")
    val perPage: Int = 10,
    /** 总页数 */
    @SerialName("total_page")
    val totalPage: Int = 1,
    /** 总数量 */
    val total: Int = 0,
    /** 播单列表 */
    val list: List<CloudPlaylist> = emptyList()
) {
    /** 是否有更多数据 */
    val hasMore: Boolean
        get() = nextPage != -1
}

/**
 * 云盘播单项
 */
@Serializable
data class CloudPlaylist(
    /** 播单ID */
    val id: Long = 0,
    /** 播单标题 */
    val title: String = "",
    /** 封面图URL */
    val cover: String = "",
    /** 资源数量（音频数量） */
    @SerialName("resource_num")
    val resourceNum: Int = 0,
    /** 是否公开: 1-公开, 2-私密 */
    @SerialName("is_open")
    val isOpen: Int = 0,
    /** 系统类型: 0-用户创建, 其他-系统创建 */
    @SerialName("sys_type")
    val sysType: Int = 0,
    /** 创建时间 */
    @SerialName("created_at")
    val createdAt: String = ""
)
