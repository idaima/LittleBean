package app.idaima.littlebean.di

import android.content.Context
import coil3.ImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.CachePolicy
import coil3.request.crossfade
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import javax.inject.Singleton

/**
 * Coil 图片加载模块
 * 提供 ImageLoader 配置
 */
@Module
@InstallIn(SingletonComponent::class)
object CoilModule {

    /**
     * 内存缓存最大百分比（占可用内存）
     */
    private const val MEMORY_CACHE_PERCENT = 0.25

    /**
     * 磁盘缓存最大大小（字节）：100MB
     */
    private const val DISK_CACHE_MAX_SIZE = 100L * 1024 * 1024

    /**
     * 磁盘缓存目录名
     */
    private const val DISK_CACHE_DIR = "image_cache"

    /**
     * 提供 Coil ImageLoader
     */
    @Provides
    @Singleton
    fun provideImageLoader(
        @ApplicationContext context: Context,
        okHttpClient: OkHttpClient
    ): ImageLoader {
        return ImageLoader.Builder(context)
            // 使用 OkHttp 作为网络引擎
            .components {
                add(OkHttpNetworkFetcherFactory(okHttpClient))
            }
            // 配置内存缓存
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, MEMORY_CACHE_PERCENT)
                    .build()
            }
            // 配置磁盘缓存
            .diskCache {
                DiskCache.Builder()
                    .directory(context.cacheDir.resolve(DISK_CACHE_DIR))
                    .maxSizeBytes(DISK_CACHE_MAX_SIZE)
                    .build()
            }
            // 开启淡入淡出动画
            .crossfade(true)
            // 缓存策略
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .networkCachePolicy(CachePolicy.ENABLED)
            .build()
    }
}
