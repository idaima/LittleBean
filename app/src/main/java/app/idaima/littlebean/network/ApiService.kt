package app.idaima.littlebean.network

import app.idaima.littlebean.network.dto.CloudDiskInfoResponse
import app.idaima.littlebean.network.dto.CloudPlaylistListResponse
import app.idaima.littlebean.network.dto.CreatePlaylistRequest
import app.idaima.littlebean.network.dto.CreatePlaylistResponse
import app.idaima.littlebean.network.dto.DeletePlaylistRequest
import app.idaima.littlebean.network.dto.DeleteResourcesRequest
import app.idaima.littlebean.network.dto.GenSignResponse
import app.idaima.littlebean.network.dto.MobileLoginRequest
import app.idaima.littlebean.network.dto.MobileLoginResponse
import app.idaima.littlebean.network.dto.PasswordLoginRequest
import app.idaima.littlebean.network.dto.PasswordLoginResponse
import app.idaima.littlebean.network.dto.PlaylistResourceListResponse
import app.idaima.littlebean.network.dto.SendCodeRequest
import app.idaima.littlebean.network.dto.SendCodeResponse
import app.idaima.littlebean.network.dto.UpdatePlaylistRequest
import app.idaima.littlebean.network.dto.UpdatePlaylistResponse
import app.idaima.littlebean.network.dto.UserInfoResponse
import app.idaima.littlebean.network.dto.VerifyCodeRequest
import app.idaima.littlebean.network.dto.VerifyCodeResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * API 服务接口
 * 定义所有网络请求接口
 */
interface ApiService {

    // ==================== 云盘相关接口 ====================

    /**
     * 获取云空间信息
     * @return 云空间使用情况
     */
    @GET("xiaobien-api/diandubi/v1/disk/info")
    suspend fun getCloudDiskInfo(): CloudDiskInfoResponse

    /**
     * 获取云盘播单列表
     * @param page 页码，从1开始
     * @param perPage 每页数量
     * @return 播单列表分页数据
     */
    @GET("xiaobien-api/diandubi/v1/user/disk/dirs")
    suspend fun getCloudPlaylists(
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 10
    ): CloudPlaylistListResponse

    /**
     * 创建云盘播单
     * @param request 创建播单请求
     * @return 创建的播单ID
     */
    @POST("xiaobien-api/diandubi/v1/user/disk/dir")
    suspend fun createCloudPlaylist(@Body request: CreatePlaylistRequest): CreatePlaylistResponse

    /**
     * 编辑云盘播单
     * @param request 编辑播单请求
     * @return 编辑的播单ID
     */
    @PUT("xiaobien-api/diandubi/v1/user/disk/dir")
    suspend fun updateCloudPlaylist(@Body request: UpdatePlaylistRequest): UpdatePlaylistResponse

    /**
     * 删除云盘播单
     * @param request 删除播单请求（包含要删除的播单ID列表）
     * 注意：使用 @HTTP 注解来支持带 Body 的 DELETE 请求
     */
    @HTTP(method = "DELETE", path = "xiaobien-api/diandubi/v1/user/disk/dirs", hasBody = true)
    suspend fun deleteCloudPlaylists(@Body request: DeletePlaylistRequest)

    /**
     * 删除播单资源（音频）
     * @param request 删除资源请求（包含要删除的资源ID列表）
     * 成功返回 204 无内容
     */
    @HTTP(
        method = "DELETE",
        path = "xiaobien-api/diandubi/v1/user/disk/dir/resources",
        hasBody = true
    )
    suspend fun deletePlaylistResources(@Body request: DeleteResourcesRequest)

    /**
     * 获取播单资源列表（音频列表）
     * @param dirId 播单ID（路径参数）
     * @param id 播单ID（查询参数）
     * @param page 页码，从1开始
     * @param perPage 每页数量
     * @return 资源列表分页数据
     */
    @GET("xiaobien-api/diandubi/v1/disk/dir/resources/{dirId}")
    suspend fun getPlaylistResources(
        @Path("dirId") dirId: Long,
        @Query("id") id: Long,
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 20
    ): PlaylistResourceListResponse

    // ==================== 密码登录接口 ====================

    /**
     * 手机号 + 密码登录
     * @param request 密码登录请求
     * @return 登录结果
     */
    @POST("api/account/v1/login")
    suspend fun loginByPassword(@Body request: PasswordLoginRequest): PasswordLoginResponse

    // ==================== 用户信息接口 ====================

    /**
     * 获取当前登录用户信息
     * @return 用户信息
     */
    @GET("api/account/v1/user")
    suspend fun getUserInfo(): UserInfoResponse

    // ==================== 短信验证码登录接口 ====================

    /**
     * 生成签名
     * @param type 类型，固定为 "login"
     * @param mobile 手机号
     * @param countryCode 国家代码，固定为 "+86"
     * @return 签名信息
     */
    @GET("api/sms/v1/gen_sign")
    suspend fun genSign(
        @Query("type") type: String = "login",
        @Query("mobile") mobile: String,
        @Query("country_code") countryCode: String = "+86"
    ): GenSignResponse

    /**
     * 发送短信验证码
     * @param request 发送验证码请求
     * @return 倒计时信息
     */
    @POST("api/sms/v1/codes")
    suspend fun sendSmsCode(@Body request: SendCodeRequest): SendCodeResponse

    /**
     * 校验短信验证码
     * @param request 校验验证码请求
     * @return 校验结果
     */
    @POST("api/sms/v1/verify_code")
    suspend fun verifySmsCode(@Body request: VerifyCodeRequest): VerifyCodeResponse

    /**
     * 手机号登录
     * @param request 手机号登录请求
     * @return 登录结果
     */
    @POST("api/account/v1/login/mobile")
    suspend fun loginByMobile(@Body request: MobileLoginRequest): MobileLoginResponse
}

