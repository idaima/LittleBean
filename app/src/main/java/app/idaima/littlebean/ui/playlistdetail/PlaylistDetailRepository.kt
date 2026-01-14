package app.idaima.littlebean.ui.playlistdetail

import app.idaima.littlebean.network.ApiService
import app.idaima.littlebean.network.dto.DeleteResourcesRequest
import app.idaima.littlebean.network.dto.PlaylistResourceListResponse
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 播单详情数据仓库
 */
@Singleton
class PlaylistDetailRepository @Inject constructor(
    private val apiService: ApiService
) {
    /**
     * 获取播单资源列表
     * @param playlistId 播单ID
     * @param page 页码
     * @param perPage 每页数量
     * @return 资源列表分页数据
     */
    suspend fun getPlaylistResources(
        playlistId: Long,
        page: Int = 1,
        perPage: Int = 200
    ): Result<PlaylistResourceListResponse> {
        return try {
            val response = apiService.getPlaylistResources(
                dirId = playlistId,
                id = playlistId,
                page = page,
                perPage = perPage
            )
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 删除播单
     * @param playlistId 播单ID
     */
    suspend fun deletePlaylist(playlistId: Long): Result<Unit> {
        return try {
            apiService.deleteCloudPlaylists(
                app.idaima.littlebean.network.dto.DeletePlaylistRequest(ids = listOf(playlistId))
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 删除播单资源（批量删除音频）
     * @param resourceIds 要删除的资源ID列表
     */
    suspend fun deleteResources(resourceIds: List<Long>): Result<Unit> {
        return try {
            apiService.deletePlaylistResources(DeleteResourcesRequest(ids = resourceIds))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
