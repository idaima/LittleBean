package app.idaima.littlebean.di

import app.idaima.littlebean.network.ApiService
import app.idaima.littlebean.network.AuthInterceptor
import app.idaima.littlebean.network.HeaderInterceptor
import app.idaima.littlebean.network.ResponseInterceptor
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

/**
 * 网络模块
 * 提供 OkHttp、Retrofit、ApiService 等网络相关依赖
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    /**
     * API Base URL
     */
    private const val BASE_URL = "https://cloud.xiaobien.com/"

    /**
     * 连接超时时间（秒）
     */
    private const val CONNECT_TIMEOUT = 30L

    /**
     * 读取超时时间（秒）
     */
    private const val READ_TIMEOUT = 30L

    /**
     * 写入超时时间（秒）
     */
    private const val WRITE_TIMEOUT = 30L

    /**
     * 提供 Json 序列化配置
     */
    @OptIn(ExperimentalSerializationApi::class)
    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        // 忽略未知字段
        ignoreUnknownKeys = true
        // 使用宽松模式解析
        isLenient = true
        // 允许特殊浮点值 (NaN, Infinity)
        allowSpecialFloatingPointValues = true
        // 编码默认值
        encodeDefaults = true
        // 美化输出（调试用，生产环境可关闭）
        prettyPrint = false
        // 允许尾随逗号
        allowTrailingComma = true
        // 允许注释
        allowComments = true
    }

    /**
     * 提供日志拦截器
     */
    @Provides
    @Singleton
    fun provideLoggingInterceptor(): HttpLoggingInterceptor {
        return HttpLoggingInterceptor().apply {
            // 设置日志级别
            // NONE: 不记录日志
            // BASIC: 记录请求类型、URL、响应状态码和响应时间
            // HEADERS: 记录请求和响应的头信息
            // BODY: 记录请求和响应的头信息和正文
            level = HttpLoggingInterceptor.Level.BODY
        }
    }

    /**
     * 提供 OkHttpClient
     */
    @Provides
    @Singleton
    fun provideOkHttpClient(
        loggingInterceptor: HttpLoggingInterceptor,
        headerInterceptor: HeaderInterceptor,
        authInterceptor: AuthInterceptor,
        responseInterceptor: ResponseInterceptor
    ): OkHttpClient {
        return OkHttpClient.Builder()
            // 设置超时时间
            .connectTimeout(CONNECT_TIMEOUT, TimeUnit.SECONDS)
            .readTimeout(READ_TIMEOUT, TimeUnit.SECONDS)
            .writeTimeout(WRITE_TIMEOUT, TimeUnit.SECONDS)
            // 添加拦截器（顺序很重要）
            .addInterceptor(headerInterceptor)       // 1. 添加通用请求头
            .addInterceptor(authInterceptor)         // 2. 添加认证 Token
            .addInterceptor(responseInterceptor)     // 3. 处理响应
            .addInterceptor(loggingInterceptor)      // 4. 日志（放最后记录完整请求）
            // 重试失败的连接
            .retryOnConnectionFailure(true)
            .build()
    }

    /**
     * 提供 Retrofit 实例
     */
    @Provides
    @Singleton
    fun provideRetrofit(
        okHttpClient: OkHttpClient,
        json: Json
    ): Retrofit {
        val contentType = "application/json".toMediaType()

        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
    }

    /**
     * 提供 ApiService 实例
     */
    @Provides
    @Singleton
    fun provideApiService(retrofit: Retrofit): ApiService {
        return retrofit.create(ApiService::class.java)
    }
}
