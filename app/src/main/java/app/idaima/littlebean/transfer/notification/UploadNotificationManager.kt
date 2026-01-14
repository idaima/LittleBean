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
 * 上传通知管理器
 * 管理上传任务的通知渠道和通知构建
 */
@Singleton
class UploadNotificationManager @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    companion object {
        const val CHANNEL_ID = "upload_channel"
        const val CHANNEL_NAME = "上传任务"
        const val CHANNEL_DESCRIPTION = "显示音频文件上传进度"

        // 通知 ID 基础值
        const val NOTIFICATION_ID_BASE = 2000
    }

    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    /**
     * 创建通知渠道
     */
    fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = CHANNEL_DESCRIPTION
            setShowBadge(false)
        }
        notificationManager.createNotificationChannel(channel)
    }

    /**
     * 为 WorkManager 前台服务创建 ForegroundInfo
     */
    fun createForegroundInfo(
        taskId: String,
        fileName: String,
        progress: Int = 0
    ): ForegroundInfo {
        val notification = createProgressNotification(taskId, fileName, progress)
        return ForegroundInfo(
            getNotificationId(taskId),
            notification,
            android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        )
    }

    /**
     * 创建上传进度通知
     */
    fun createProgressNotification(
        taskId: String,
        fileName: String,
        progress: Int
    ): android.app.Notification {
        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("navigate_to", "transfer")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle("正在上传")
            .setContentText(fileName)
            .setSmallIcon(android.R.drawable.stat_sys_upload)
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)

        if (progress < 100) {
            builder.setProgress(100, progress, false)
        } else {
            builder.setProgress(0, 0, false)
            builder.setContentTitle("上传完成")
            builder.setOngoing(false)
            builder.setSmallIcon(android.R.drawable.stat_sys_upload_done)
        }

        return builder.build()
    }

    /**
     * 更新上传进度通知
     */
    fun updateProgress(taskId: String, fileName: String, progress: Int) {
        val notification = createProgressNotification(taskId, fileName, progress)
        notificationManager.notify(getNotificationId(taskId), notification)
    }

    /**
     * 显示上传完成通知
     */
    fun showCompleteNotification(taskId: String, fileName: String) {
        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle("上传完成")
            .setContentText(fileName)
            .setSmallIcon(android.R.drawable.stat_sys_upload_done)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        notificationManager.notify(getNotificationId(taskId), notification)
    }

    /**
     * 显示上传失败通知
     */
    fun showFailedNotification(taskId: String, fileName: String, errorMessage: String?) {
        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle("上传失败")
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

    private fun getNotificationId(taskId: String): Int {
        return NOTIFICATION_ID_BASE + taskId.hashCode().and(0x7FFFFFFF) % 10000
    }
}
