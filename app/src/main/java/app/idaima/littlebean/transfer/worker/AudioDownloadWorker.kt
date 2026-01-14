package app.idaima.littlebean.transfer.worker

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import app.idaima.littlebean.transfer.notification.DownloadNotificationManager
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * 音频下载 Worker
 * 使用 OkHttp5 执行文件下载，通过 MediaStore API 写入公共 Audiobooks 目录
 * 支持断点续传和前台服务模式显示下载进度通知
 */
@HiltWorker
class AudioDownloadWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val okHttpClient: OkHttpClient,
    private val notificationManager: DownloadNotificationManager
) : CoroutineWorker(context, params) {

    companion object {
        private const val TAG = "AudioDownloadWorker"

        // 输入参数 Key
        const val KEY_TASK_ID = "task_id"
        const val KEY_DOWNLOAD_URL = "download_url"
        const val KEY_FILE_PATH = "file_path"  // 相对路径，如 "LittleBean/播单名称"
        const val KEY_FILE_NAME = "file_name"
        const val KEY_RESUME_BYTES = "resume_bytes"  // 断点续传：已下载的字节数
        const val KEY_RESUME_URI = "resume_uri"      // 断点续传：已存在的文件 URI

        // 输出/进度参数 Key
        const val KEY_PROGRESS = "progress"
        const val KEY_TRANSFERRED_BYTES = "transferred_bytes"
        const val KEY_TOTAL_BYTES = "total_bytes"
        const val KEY_ERROR_MESSAGE = "error_message"
        const val KEY_CONTENT_URI = "content_uri"  // 下载完成后的 MediaStore URI
        const val KEY_IS_PAUSED = "is_paused"      // 是否是暂停状态

        // 进度更新间隔（毫秒）
        private const val PROGRESS_UPDATE_INTERVAL = 500L

        /**
         * 创建输入数据
         */
        fun createInputData(
            taskId: String,
            downloadUrl: String,
            filePath: String,
            fileName: String,
            resumeBytes: Long = 0L,
            resumeUri: String? = null
        ): Data = workDataOf(
            KEY_TASK_ID to taskId,
            KEY_DOWNLOAD_URL to downloadUrl,
            KEY_FILE_PATH to filePath,
            KEY_FILE_NAME to fileName,
            KEY_RESUME_BYTES to resumeBytes,
            KEY_RESUME_URI to resumeUri
        )
    }

    // 上次更新通知的时间
    private var lastNotificationUpdate = 0L

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val taskId = inputData.getString(KEY_TASK_ID) ?: return@withContext Result.failure()
        val downloadUrl =
            inputData.getString(KEY_DOWNLOAD_URL) ?: return@withContext Result.failure()
        val relativePath = inputData.getString(KEY_FILE_PATH) ?: return@withContext Result.failure()
        val fileName = inputData.getString(KEY_FILE_NAME) ?: return@withContext Result.failure()

        // 断点续传参数
        val resumeBytes = inputData.getLong(KEY_RESUME_BYTES, 0L)
        val resumeUriString = inputData.getString(KEY_RESUME_URI)

        Log.d(TAG, "开始下载: $fileName from $downloadUrl")
        Log.d(TAG, "保存路径: Audiobooks/$relativePath/$fileName")
        Log.d(TAG, "断点续传: resumeBytes=$resumeBytes, resumeUri=$resumeUriString")

        // 启动前台服务模式
        try {
            setForeground(getForegroundInfo())
        } catch (e: Exception) {
            Log.w(TAG, "无法启动前台服务: ${e.message}")
            // 继续执行，即使无法启动前台服务
        }

        var contentUri: Uri? = resumeUriString?.let { Uri.parse(it) }
        var startBytes = resumeBytes

        try {
            // 如果有恢复 URI，验证文件是否存在并获取实际大小
            if (contentUri != null) {
                val actualSize = getFileSize(contentUri)
                if (actualSize <= 0) {
                    // 文件不存在或已被删除，需要重新创建
                    Log.w(TAG, "恢复的文件不存在，将重新下载")
                    contentUri = null
                    startBytes = 0L
                } else if (actualSize != resumeBytes) {
                    // 文件大小与预期不同，使用实际大小
                    Log.w(TAG, "文件大小不匹配: expected=$resumeBytes, actual=$actualSize")
                    startBytes = actualSize
                }
            }

            // 构建请求，支持 Range 请求头（断点续传）
            val requestBuilder = Request.Builder().url(downloadUrl)
            if (startBytes > 0) {
                requestBuilder.addHeader("Range", "bytes=$startBytes-")
                Log.d(TAG, "发送 Range 请求: bytes=$startBytes-")
            }
            val request = requestBuilder.build()

            val response = okHttpClient.newCall(request).execute()

            // 检查响应状态
            when (response.code) {
                200 -> {
                    // 服务器不支持断点续传，需要重新下载
                    if (startBytes > 0) {
                        Log.w(TAG, "服务器不支持断点续传（返回 200），将重新下载")
                        contentUri?.let { deleteMediaStoreFile(it) }
                        contentUri = null
                        startBytes = 0L
                    }
                }

                206 -> {
                    // 服务器支持断点续传
                    Log.d(TAG, "服务器支持断点续传（返回 206）")
                }

                416 -> {
                    // Range 不满足，可能文件已完成下载
                    Log.d(TAG, "Range 不满足（416），文件可能已完成")
                    contentUri?.let { markFileAsComplete(it) }
                    notificationManager.showCompleteNotification(taskId, fileName)
                    return@withContext Result.success(
                        workDataOf(
                            KEY_TASK_ID to taskId,
                            KEY_PROGRESS to 100,
                            KEY_TRANSFERRED_BYTES to startBytes,
                            KEY_TOTAL_BYTES to startBytes,
                            KEY_CONTENT_URI to contentUri?.toString()
                        )
                    )
                }

                else -> {
                    Log.e(TAG, "下载失败: HTTP ${response.code}")
                    notificationManager.showFailedNotification(
                        taskId,
                        fileName,
                        "HTTP ${response.code}"
                    )
                    return@withContext Result.failure(
                        workDataOf(KEY_ERROR_MESSAGE to "HTTP ${response.code}")
                    )
                }
            }

            val body = response.body

            // 计算总大小
            val contentLength = body.contentLength()
            val totalBytes = if (startBytes > 0 && response.code == 206) {
                // 断点续传：从 Content-Range 头获取总大小或计算
                val contentRange = response.header("Content-Range")
                if (contentRange != null) {
                    // Content-Range: bytes 1000-9999/10000
                    contentRange.substringAfterLast('/').toLongOrNull()
                        ?: (startBytes + contentLength)
                } else {
                    startBytes + contentLength
                }
            } else {
                contentLength
            }

            var transferredBytes = startBytes

            // 如果没有 contentUri，创建新文件
            if (contentUri == null) {
                contentUri = createMediaStoreFile(relativePath, fileName, getMimeType(downloadUrl))
                if (contentUri == null) {
                    Log.e(TAG, "无法创建 MediaStore 文件")
                    notificationManager.showFailedNotification(taskId, fileName, "无法创建文件")
                    return@withContext Result.failure(
                        workDataOf(KEY_ERROR_MESSAGE to "无法创建文件")
                    )
                }
            }

            // 通过 ContentResolver 写入文件（追加模式用于断点续传）
            val openMode = if (startBytes > 0) "wa" else "w"  // "wa" = write + append
            applicationContext.contentResolver.openOutputStream(contentUri, openMode)
                ?.use { output ->
                    body.byteStream().use { input ->
                        val buffer = ByteArray(8192)
                        var bytesRead: Int

                        while (input.read(buffer).also { bytesRead = it } != -1) {
                            // 检查是否被取消/暂停
                            if (isStopped) {
                                Log.d(TAG, "下载已暂停: $fileName, 已下载: $transferredBytes bytes")
                                notificationManager.cancelNotification(taskId)
                                // 返回暂停状态，保留文件和进度信息供恢复使用
                                return@withContext Result.failure(
                                    workDataOf(
                                        KEY_TASK_ID to taskId,
                                        KEY_IS_PAUSED to true,
                                        KEY_TRANSFERRED_BYTES to transferredBytes,
                                        KEY_TOTAL_BYTES to totalBytes,
                                        KEY_CONTENT_URI to contentUri.toString(),
                                        KEY_ERROR_MESSAGE to "已暂停"
                                    )
                                )
                            }

                            output.write(buffer, 0, bytesRead)
                            transferredBytes += bytesRead

                            // 更新进度
                            val progress = if (totalBytes > 0) {
                                ((transferredBytes * 100) / totalBytes).toInt()
                            } else 0

                            // 更新 WorkManager 进度
                            setProgress(
                                workDataOf(
                                    KEY_TASK_ID to taskId,
                                    KEY_PROGRESS to progress,
                                    KEY_TRANSFERRED_BYTES to transferredBytes,
                                    KEY_TOTAL_BYTES to totalBytes,
                                    KEY_CONTENT_URI to contentUri.toString()
                                )
                            )

                            // 节流更新通知（避免频繁更新导致性能问题）
                            val currentTime = System.currentTimeMillis()
                            if (currentTime - lastNotificationUpdate > PROGRESS_UPDATE_INTERVAL) {
                                lastNotificationUpdate = currentTime
                                notificationManager.updateProgress(taskId, fileName, progress)
                            }
                        }
                    }
                } ?: run {
                Log.e(TAG, "无法打开输出流")
                notificationManager.showFailedNotification(taskId, fileName, "无法打开输出流")
                return@withContext Result.failure(
                    workDataOf(KEY_ERROR_MESSAGE to "无法打开输出流")
                )
            }

            // 标记文件下载完成（移除 IS_PENDING 标记）
            markFileAsComplete(contentUri)

            Log.d(TAG, "下载完成: $fileName, 大小: $transferredBytes bytes, URI: $contentUri")

            // 显示下载完成通知
            notificationManager.showCompleteNotification(taskId, fileName)

            Result.success(
                workDataOf(
                    KEY_TASK_ID to taskId,
                    KEY_PROGRESS to 100,
                    KEY_TRANSFERRED_BYTES to transferredBytes,
                    KEY_TOTAL_BYTES to totalBytes,
                    KEY_CONTENT_URI to contentUri.toString()
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "下载异常: ${e.message}", e)

            // 获取当前已下载的字节数
            val currentBytes = contentUri?.let { getFileSize(it) } ?: 0L

            // 如果是取消异常（暂停操作），标记为暂停状态
            if (isCancellationException(e)) {
                Log.d(TAG, "下载已暂停: $fileName, 已下载: $currentBytes bytes")
                notificationManager.cancelNotification(taskId)
                return@withContext Result.failure(
                    workDataOf(
                        KEY_TASK_ID to taskId,
                        KEY_IS_PAUSED to true,
                        KEY_TRANSFERRED_BYTES to currentBytes,
                        KEY_CONTENT_URI to contentUri?.toString(),
                        KEY_ERROR_MESSAGE to "已暂停"
                    )
                )
            }

            // 如果是网络错误，不删除文件，保留进度供恢复
            if (isNetworkError(e)) {
                notificationManager.showFailedNotification(
                    taskId,
                    fileName,
                    e.message ?: "网络错误"
                )
                return@withContext Result.failure(
                    workDataOf(
                        KEY_TASK_ID to taskId,
                        KEY_IS_PAUSED to true,  // 网络错误也标记为可恢复
                        KEY_TRANSFERRED_BYTES to currentBytes,
                        KEY_CONTENT_URI to contentUri?.toString(),
                        KEY_ERROR_MESSAGE to (e.message ?: "网络错误")
                    )
                )
            }

            // 其他错误，删除未完成的文件
            contentUri?.let { deleteMediaStoreFile(it) }
            notificationManager.showFailedNotification(taskId, fileName, e.message ?: "未知错误")
            Result.failure(
                workDataOf(KEY_ERROR_MESSAGE to (e.message ?: "未知错误"))
            )
        }
    }

    /**
     * 提供前台服务信息
     * WorkManager 在需要时会调用此方法获取通知信息
     */
    override suspend fun getForegroundInfo(): ForegroundInfo {
        val taskId = inputData.getString(KEY_TASK_ID) ?: "unknown"
        val fileName = inputData.getString(KEY_FILE_NAME) ?: "下载文件"
        return notificationManager.createForegroundInfo(taskId, fileName, 0)
    }

    /**
     * 判断是否为取消异常（暂停操作）
     */
    private fun isCancellationException(e: Exception): Boolean {
        return e is kotlinx.coroutines.CancellationException ||
                e is java.util.concurrent.CancellationException ||
                e.cause is kotlinx.coroutines.CancellationException ||
                e.cause is java.util.concurrent.CancellationException ||
                e.message?.contains("cancel", ignoreCase = true) == true ||
                e.message?.contains("Job was cancelled", ignoreCase = true) == true
    }

    /**
     * 判断是否为网络错误
     */
    private fun isNetworkError(e: Exception): Boolean {
        return e is java.net.SocketException ||
                e is java.net.SocketTimeoutException ||
                e is java.net.UnknownHostException ||
                e is java.io.InterruptedIOException ||
                e.message?.contains("network", ignoreCase = true) == true
    }

    /**
     * 获取文件大小
     */
    private fun getFileSize(uri: Uri): Long {
        return try {
            applicationContext.contentResolver.openFileDescriptor(uri, "r")?.use {
                it.statSize
            } ?: 0L
        } catch (e: Exception) {
            Log.e(TAG, "获取文件大小失败: ${e.message}")
            0L
        }
    }

    /**
     * 使用 MediaStore API 在公共 Audiobooks 目录创建文件
     *
     * @param relativePath 相对路径，如 "LittleBean/播单名称"
     * @param fileName 文件名
     * @param mimeType MIME 类型
     * @return 创建的文件 Uri，失败返回 null
     */
    private fun createMediaStoreFile(
        relativePath: String,
        fileName: String,
        mimeType: String
    ): Uri? {
        val contentValues = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Audio.Media.MIME_TYPE, mimeType)
            put(
                MediaStore.Audio.Media.RELATIVE_PATH,
                "${Environment.DIRECTORY_AUDIOBOOKS}/$relativePath"
            )
            // IS_PENDING = 1 表示文件正在写入中，其他应用看不到
            put(MediaStore.Audio.Media.IS_PENDING, 1)
        }

        return applicationContext.contentResolver.insert(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            contentValues
        )
    }

    /**
     * 标记文件下载完成
     * 移除 IS_PENDING 标记，让其他应用可以访问
     */
    private fun markFileAsComplete(uri: Uri) {
        val contentValues = ContentValues().apply {
            put(MediaStore.Audio.Media.IS_PENDING, 0)
        }
        applicationContext.contentResolver.update(uri, contentValues, null, null)
    }

    /**
     * 删除 MediaStore 文件
     */
    private fun deleteMediaStoreFile(uri: Uri) {
        try {
            applicationContext.contentResolver.delete(uri, null, null)
            Log.d(TAG, "已删除未完成的文件: $uri")
        } catch (e: Exception) {
            Log.e(TAG, "删除文件失败: ${e.message}")
        }
    }

    /**
     * 根据文件名获取 MIME 类型
     */
    private fun getMimeType(fileName: String): String {
        val extension = fileName.substringAfterLast('.', "").lowercase()
        return when (extension) {
            "mp3" -> "audio/mpeg"
            "m4a" -> "audio/mp4"
            "aac" -> "audio/aac"
            "wav" -> "audio/wav"
            "flac" -> "audio/flac"
            "ogg" -> "audio/ogg"
            "wma" -> "audio/x-ms-wma"
            else -> "audio/*"
        }
    }
}
