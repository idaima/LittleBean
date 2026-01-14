package app.idaima.littlebean.ui.cloudplaylist

import app.idaima.littlebean.network.ApiService
import app.idaima.littlebean.network.dto.CloudDiskInfoResponse
import app.idaima.littlebean.network.dto.CloudPlaylistPageData
import app.idaima.littlebean.network.dto.CreatePlaylistRequest
import app.idaima.littlebean.network.dto.CreatePlaylistResponse
import app.idaima.littlebean.network.dto.DeletePlaylistRequest
import app.idaima.littlebean.network.dto.UpdatePlaylistRequest
import app.idaima.littlebean.network.dto.UpdatePlaylistResponse
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 云盘播单数据仓库
 * 封装云盘相关的网络请求
 */
@Singleton
class CloudPlaylistRepository @Inject constructor(
    private val apiService: ApiService
) {

    /**
     * 获取云空间信息
     * @return 云空间使用情况
     */
    suspend fun getCloudDiskInfo(): Result<CloudDiskInfoResponse> {
        return try {
            val response = apiService.getCloudDiskInfo()
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 获取云盘播单列表
     * @param page 页码，从1开始
     * @param perPage 每页数量
     * @return 播单列表分页数据
     */
    suspend fun getCloudPlaylists(
        page: Int = 1,
        perPage: Int = 10
    ): Result<CloudPlaylistPageData> {
        return try {
            val response = apiService.getCloudPlaylists(page, perPage)
            val data = response.data
            if (data != null) {
                Result.success(data)
            } else {
                Result.failure(IllegalStateException("播单数据为空"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 创建云盘播单
     * @param title 播单名称
     * @param isOpen 是否公开: 2-公开, 1-私密
     * @return 创建结果
     */
    suspend fun createCloudPlaylist(
        title: String,
        isOpen: Int
    ): Result<CreatePlaylistResponse> {
        return try {
            val response = apiService.createCloudPlaylist(
                CreatePlaylistRequest(title = title, isOpen = isOpen)
            )
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 编辑云盘播单
     * @param id 播单ID
     * @param title 播单名称
     * @param isOpen 是否公开: 2-公开, 1-私密
     * @return 编辑结果
     */
    suspend fun updateCloudPlaylist(
        id: Long,
        title: String,
        isOpen: Int
    ): Result<UpdatePlaylistResponse> {
        return try {
            val response = apiService.updateCloudPlaylist(
                UpdatePlaylistRequest(id = id, title = title, isOpen = isOpen)
            )
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 删除云盘播单
     * @param ids 要删除的播单ID列表
     * @return 删除结果
     */
    suspend fun deleteCloudPlaylists(ids: List<Long>): Result<Unit> {
        return try {
            apiService.deleteCloudPlaylists(DeletePlaylistRequest(ids = ids))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
