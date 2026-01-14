package app.idaima.littlebean.transfer.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.work.ForegroundInfo
import app.idaima.littlebean.MainActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 下载通知管理器
 * 管理下载任务的通知渠道和通知构建
 */
@Singleton
class DownloadNotificationManager @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    companion object {
        const val CHANNEL_ID = "download_channel"
        const val CHANNEL_NAME = "下载任务"
        const val CHANNEL_DESCRIPTION = "显示音频文件下载进度"

        // 通知 ID 基础值，每个任务使用 taskId.hashCode() 作为唯一 ID
        const val NOTIFICATION_ID_BASE = 1000
    }

    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    /**
     * 创建通知渠道（在 Application 启动时调用）
     */
    fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_LOW  // 低优先级，不发出声音
        ).apply {
            description = CHANNEL_DESCRIPTION
            setShowBadge(false)  // 不显示角标
        }
        notificationManager.createNotificationChannel(channel)
    }

    /**
     * 为 WorkManager 前台服务创建 ForegroundInfo
     *
     * @param taskId 任务ID
     * @param fileName 文件名
     * @param progress 当前进度 (0-100)
     * @return ForegroundInfo 实例
     */
    fun createForegroundInfo(
        taskId: String,
        fileName: String,
        progress: Int = 0
    ): ForegroundInfo {
        val notification = createProgressNotification(taskId, fileName, progress)
        // Android 14+ 必须指定前台服务类型
        return ForegroundInfo(
            getNotificationId(taskId),
            notification,
            android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        )
    }

    /**
     * 创建下载进度通知
     */
    fun createProgressNotification(
        taskId: String,
        fileName: String,
        progress: Int
    ): android.app.Notification {
        // 点击通知打开应用
        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("navigate_to", "transfer")  // 可选：跳转到传输页面
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle("正在下载")
            .setContentText(fileName)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentIntent(contentIntent)
            .setOngoing(true)  // 持续通知，用户无法滑动删除
            .setOnlyAlertOnce(true)  // 只在第一次显示时提示
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)

        if (progress < 100) {
            builder.setProgress(100, progress, false)
        } else {
            builder.setProgress(0, 0, false)
            builder.setContentTitle("下载完成")
            builder.setOngoing(false)
            builder.setSmallIcon(android.R.drawable.stat_sys_download_done)
        }

        return builder.build()
    }

    /**
     * 更新下载进度通知
     */
    fun updateProgress(taskId: String, fileName: String, progress: Int) {
        val notification = createProgressNotification(taskId, fileName, progress)
        notificationManager.notify(getNotificationId(taskId), notification)
    }

    /**
     * 显示下载完成通知
     */
    fun showCompleteNotification(taskId: String, fileName: String) {
        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle("下载完成")
            .setContentText(fileName)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)  // 点击后自动消失
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        notificationManager.notify(getNotificationId(taskId), notification)
    }

    /**
     * 显示下载失败通知
     */
    fun showFailedNotification(taskId: String, fileName: String, errorMessage: String?) {
        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle("下载失败")
            .setContentText(fileName)
            .setSubText(errorMessage ?: "未知错误")
            .setSmallIcon(android.R.drawable.stat_notify_error)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        notificationManager.notify(getNotificationId(taskId), notification)
    }

    /**
     * 取消指定任务的通知
     */
    fun cancelNotification(taskId: String) {
        notificationManager.cancel(getNotificationId(taskId))
    }

    /**
     * 取消所有下载通知
     */
    fun cancelAllNotifications() {
        notificationManager.cancelAll()
    }

    /**
     * 根据任务ID生成唯一通知ID
     */
    private fun getNotificationId(taskId: String): Int {
        return NOTIFICATION_ID_BASE + taskId.hashCode().and(0x7FFFFFFF) % 10000
    }
}
