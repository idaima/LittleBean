package app.idaima.littlebean.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 网络请求仓库
 * 封装通用网络请求逻辑
 */
@Singleton
class NetworkRepository @Inject constructor(
    private val apiService: ApiService
) {

    /**
     * 安全执行网络请求
     * 自动处理异常并返回 NetworkResult
     */
    suspend fun <T> safeApiCall(
        apiCall: suspend () -> ApiResponse<T>
    ): NetworkResult<T> {
        return try {
            val response = apiCall()
            if (response.isSuccess && response.data != null) {
                NetworkResult.Success(response.data)
            } else {
                NetworkResult.Error(
                    code = response.code,
                    message = response.message
                )
            }
        } catch (e: HttpException) {
            NetworkResult.Error(
                code = e.code(),
                message = e.message ?: "网络请求失败",
                exception = e
            )
        } catch (e: IOException) {
            NetworkResult.Error(
                code = -1,
                message = "网络连接失败，请检查网络设置",
                exception = e
            )
        } catch (e: Exception) {
            NetworkResult.Error(
                code = -1,
                message = e.message ?: "未知错误",
                exception = e
            )
        }
    }

    /**
     * 将网络请求转换为 Flow
     * 自动发射 Loading -> Success/Error 状态
     */
    fun <T> asFlow(
        apiCall: suspend () -> ApiResponse<T>
    ): Flow<NetworkResult<T>> = flow {
        emit(NetworkResult.Loading)
        emit(safeApiCall(apiCall))
    }.flowOn(Dispatchers.IO)
}

