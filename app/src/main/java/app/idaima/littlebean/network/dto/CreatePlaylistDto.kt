package app.idaima.littlebean.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * 创建云盘播单请求
 * 接口：POST xiaobien-api/diandubi/v1/user/disk/dir
 */
@Serializable
data class CreatePlaylistRequest(
    /** 播单名称 */
    val title: String,
    /** 是否公开: 1-公开, 2-私密 */
    @SerialName("is_open")
    val isOpen: Int
)

/**
 * 创建云盘播单响应
 */
@Serializable
data class CreatePlaylistResponse(
    /** 创建的播单ID */
    val id: String
)

/**
 * 编辑云盘播单请求
 * 接口：PUT xiaobien-api/diandubi/v1/user/disk/dir
 */
@Serializable
data class UpdatePlaylistRequest(
    /** 播单ID */
    val id: Long,
    /** 播单名称 */
    val title: String,
    /** 是否公开: 1-私密, 2-公开 */
    @SerialName("is_open")
    val isOpen: Int
)

/**
 * 编辑云盘播单响应
 */
@Serializable
data class UpdatePlaylistResponse(
    /** 播单ID */
    val id: Long
)

/**
 * 删除云盘播单请求
 * 接口：DELETE xiaobien-api/diandubi/v1/user/disk/dirs
 */
@Serializable
data class DeletePlaylistRequest(
    /** 要删除的播单ID列表 */
    val ids: List<Long>
)

/**
 * 删除播单资源请求
 * 接口：DELETE xiaobien-api/diandubi/v1/user/disk/dir/resources
 */
@Serializable
data class DeleteResourcesRequest(
    /** 要删除的资源ID列表 */
    val ids: List<Long>
)
