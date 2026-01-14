package app.idaima.littlebean

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import app.idaima.littlebean.transfer.notification.DownloadNotificationManager
import app.idaima.littlebean.transfer.notification.UploadNotificationManager
import coil3.ImageLoader
import coil3.SingletonImageLoader
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * 应用程序入口
 * 使用 @HiltAndroidApp 注解启用 Hilt 依赖注入
 * 实现 Configuration.Provider 以支持 Hilt Worker 注入
 */
@HiltAndroidApp
class LittleBeanApplication : Application(),
    SingletonImageLoader.Factory,
    Configuration.Provider {

    /**
     * Hilt 注入的 ImageLoader
     */
    @Inject
    lateinit var imageLoader: ImageLoader

    /**
     * Hilt Worker 工厂
     */
    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    /**
     * 下载通知管理器
     */
    @Inject
    lateinit var downloadNotificationManager: DownloadNotificationManager

    /**
     * 上传通知管理器
     */
    @Inject
    lateinit var uploadNotificationManager: UploadNotificationManager

    override fun onCreate() {
        super.onCreate()
        // 创建通知渠道
        downloadNotificationManager.createNotificationChannel()
        uploadNotificationManager.createNotificationChannel()
    }

    /**
     * 提供 Coil ImageLoader 单例
     * 实现 SingletonImageLoader.Factory 接口
     */
    override fun newImageLoader(context: android.content.Context): ImageLoader {
        return imageLoader
    }

    /**
     * 提供 WorkManager 配置
     * 使用 HiltWorkerFactory 支持 Worker 依赖注入
     */
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()
}
