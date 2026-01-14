package app.idaima.littlebean.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * 播单资源列表响应
 * 接口：GET xiaobien-api/diandubi/v1/disk/dir/resources/{dirId}
 */
@Serializable
data class PlaylistResourceListResponse(
    /** 当前页码 */
    val page: Int = 1,
    /** 下一页页码，-1 表示没有下一页 */
    @SerialName("next_page")
    val nextPage: Int = -1,
    /** 每页数量 */
    @SerialName("per_page")
    val perPage: Int = 20,
    /** 总页数 */
    @SerialName("total_page")
    val totalPage: Int = 1,
    /** 总数量 */
    val total: Int = 0,
    /** 资源列表 */
    val list: List<PlaylistResource> = emptyList(),
    /** 排序类型 */
    @SerialName("sorting_type")
    val sortingType: Int = 0,
    /** 排序方式 */
    val sorting: Int = 0
) {
    /** 是否有更多数据 */
    val hasMore: Boolean
        get() = nextPage != -1
}

/**
 * 播单资源项（音频）
 */
@Serializable
data class PlaylistResource(
    /** 播单ID */
    @SerialName("dir_id")
    val dirId: Long = 0,
    /** 资源ID */
    @SerialName("resource_id")
    val resourceId: Long = 0,
    /** 资源URL */
    @SerialName("resource_url")
    val resourceUrl: String = "",
    /** 资源大小（MB） */
    @SerialName("resource_size")
    val resourceSize: Double = 0.0,
    /** 资源时长（秒） */
    @SerialName("resource_duration")
    val resourceDuration: Int = 0,
    /** 资源名称 */
    @SerialName("resource_name")
    val resourceName: String = "",
    /** OSS 检查状态 */
    @SerialName("oss_check")
    val ossCheck: Int = 0,
    /** 创建时间 */
    @SerialName("created_at")
    val createdAt: String = ""
)
