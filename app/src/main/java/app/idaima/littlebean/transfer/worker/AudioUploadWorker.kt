package app.idaima.littlebean.transfer.worker

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import app.idaima.littlebean.transfer.UploadEventManager
import app.idaima.littlebean.transfer.notification.UploadNotificationManager
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.Buffer
import okio.BufferedSink
import okio.ForwardingSink
import okio.buffer
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

/**
 * 音频上传 Worker
 * 使用 OkHttp5 执行文件上传，支持进度回调和前台服务模式
 *
 * 上传流程：
 * 1. 上传音频文件到 OSS -> 返回 { path, name, duration, size }
 * 2. 调用关联资源接口 -> 返回 204
 * 3. 显示完成通知
 */
@HiltWorker
class AudioUploadWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val okHttpClient: OkHttpClient,
    private val notificationManager: UploadNotificationManager,
    private val uploadEventManager: UploadEventManager
) : CoroutineWorker(context, params) {

    companion object {
        private const val TAG = "AudioUploadWorker"

        // 输入参数 Key
        const val KEY_TASK_ID = "task_id"
        const val KEY_UPLOAD_URL = "upload_url"
        const val KEY_FILE_PATH = "file_path"
        const val KEY_FILE_NAME = "file_name"
        const val KEY_PLAYLIST_ID = "playlist_id"

        // 输出/进度参数 Key
        const val KEY_PROGRESS = "progress"
        const val KEY_TRANSFERRED_BYTES = "transferred_bytes"
        const val KEY_TOTAL_BYTES = "total_bytes"
        const val KEY_ERROR_MESSAGE = "error_message"
        const val KEY_REMOTE_URL = "remote_url"  // 上传成功后的远程 URL

        // 进度更新间隔（毫秒）
        private const val PROGRESS_UPDATE_INTERVAL = 200L

        // 关联资源接口 URL 模板
        private const val ASSOCIATE_RESOURCE_URL_TEMPLATE =
            "https://cloud.xiaobien.com/xiaobien-api/diandubi/v1/disk/dir/resource/%d"

        /**
         * 创建输入数据
         */
        fun createInputData(
            taskId: String,
            uploadUrl: String,
            filePath: String,
            fileName: String,
            playlistId: Long? = null
        ): Data = workDataOf(
            KEY_TASK_ID to taskId,
            KEY_UPLOAD_URL to uploadUrl,
            KEY_FILE_PATH to filePath,
            KEY_FILE_NAME to fileName,
            KEY_PLAYLIST_ID to (playlistId ?: -1L)
        )
    }

    // 进度追踪
    private val transferredBytes = AtomicLong(0L)
    private var lastProgressUpdate = 0L
    private var lastNotificationUpdate = 0L

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val taskId = inputData.getString(KEY_TASK_ID) ?: return@withContext Result.failure()
        val uploadUrl = inputData.getString(KEY_UPLOAD_URL) ?: return@withContext Result.failure()
        val filePath = inputData.getString(KEY_FILE_PATH) ?: return@withContext Result.failure()
        val fileName = inputData.getString(KEY_FILE_NAME) ?: return@withContext Result.failure()
        val playlistId = inputData.getLong(KEY_PLAYLIST_ID, -1L)

        Log.d(TAG, "开始上传: $fileName to $uploadUrl, playlistId=$playlistId")

        // 启动前台服务模式
        try {
            setForeground(getForegroundInfo())
        } catch (e: Exception) {
            Log.w(TAG, "无法启动前台服务: ${e.message}")
        }

        try {
            val file = File(filePath)
            if (!file.exists()) {
                notificationManager.showFailedNotification(taskId, fileName, "文件不存在")
                return@withContext Result.failure(
                    workDataOf(KEY_ERROR_MESSAGE to "文件不存在")
                )
            }

            val totalBytes = file.length()
            transferredBytes.set(0L)

            // ========== Step 1: 上传音频文件到 OSS ==========

            // 创建带进度监听的 RequestBody
            val fileRequestBody = file.asRequestBody("audio/mpeg".toMediaType())
            val progressRequestBody = ProgressRequestBody(
                delegate = fileRequestBody,
                onProgress = { bytesWritten ->
                    transferredBytes.set(bytesWritten)

                    val currentTime = System.currentTimeMillis()

                    // 节流更新进度
                    if (currentTime - lastProgressUpdate > PROGRESS_UPDATE_INTERVAL) {
                        lastProgressUpdate = currentTime

                        val progress = ((bytesWritten * 100) / totalBytes).toInt().coerceIn(0, 100)

                        // 更新 WorkManager 进度（异步调用，避免阻塞上传线程）
                        CoroutineScope(Dispatchers.Default).launch {
                            setProgress(
                                workDataOf(
                                    KEY_TASK_ID to taskId,
                                    KEY_PROGRESS to progress,
                                    KEY_TRANSFERRED_BYTES to bytesWritten,
                                    KEY_TOTAL_BYTES to totalBytes
                                )
                            )
                        }

                        // 更新通知
                        if (currentTime - lastNotificationUpdate > PROGRESS_UPDATE_INTERVAL * 2) {
                            lastNotificationUpdate = currentTime
                            notificationManager.updateProgress(taskId, fileName, progress)
                        }
                    }
                },
                onStopped = { isStopped }
            )

            // 为大文件上传创建具有更长超时时间的客户端
            val uploadClient = okHttpClient.newBuilder()
                .writeTimeout(60, TimeUnit.MINUTES)
                .readTimeout(10, TimeUnit.MINUTES)
                .connectTimeout(10, TimeUnit.MINUTES)
                .build()

            // 构建 Multipart 请求
            val requestBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("file", fileName, progressRequestBody)
                .build()

            val uploadRequest = Request.Builder()
                .url(uploadUrl)
                .post(requestBody)
                .build()

            val uploadResponse = uploadClient.newCall(uploadRequest).execute()

            if (!uploadResponse.isSuccessful) {
                Log.e(TAG, "上传失败: HTTP ${uploadResponse.code}")
                notificationManager.showFailedNotification(
                    taskId,
                    fileName,
                    "HTTP ${uploadResponse.code}"
                )
                return@withContext Result.failure(
                    workDataOf(KEY_ERROR_MESSAGE to "HTTP ${uploadResponse.code}")
                )
            }

            // 文件上传完成，更新进度到 99%（等待关联资源完成后才显示100%）
            setProgress(
                workDataOf(
                    KEY_TASK_ID to taskId,
                    KEY_PROGRESS to 99,
                    KEY_TRANSFERRED_BYTES to totalBytes,
                    KEY_TOTAL_BYTES to totalBytes
                )
            )
            notificationManager.updateProgress(taskId, fileName, 99)

            // 解析上传响应
            val uploadResponseBody = uploadResponse.body.string()
            Log.d(TAG, "上传响应: $uploadResponseBody")

            val uploadResult = JSONObject(uploadResponseBody)
            val remotePath = uploadResult.getString("path")
            val remoteName = uploadResult.optString("name", fileName.substringBeforeLast("."))
            val remoteDuration = uploadResult.optDouble("duration", 0.0)
            val remoteSize = uploadResult.optDouble("size", totalBytes / 1024.0 / 1024.0)

            Log.d(
                TAG,
                "OSS上传成功: path=$remotePath, name=$remoteName, duration=$remoteDuration, size=$remoteSize"
            )

            // ========== Step 2: 调用关联资源接口 ==========
            if (playlistId > 0) {
                val associateUrl = ASSOCIATE_RESOURCE_URL_TEMPLATE.format(playlistId)

                val resourceJson = JSONObject().apply {
                    put("resource_url", remotePath)
                    put("resource_size", remoteSize)
                    put("resource_duration", remoteDuration.toInt())
                    put("resource_name", remoteName)
                }

                val requestJson = JSONObject().apply {
                    put("id", playlistId.toString())
                    put("resources", JSONArray().put(resourceJson))
                }

                Log.d(TAG, "关联资源请求: $requestJson")

                val associateRequestBody = requestJson.toString()
                    .toRequestBody("application/json".toMediaType())

                val associateRequest = Request.Builder()
                    .url(associateUrl)
                    .post(associateRequestBody)
                    .build()

                val associateResponse = okHttpClient.newCall(associateRequest).execute()

                // 204 表示成功
                if (associateResponse.code != 204 && !associateResponse.isSuccessful) {
                    Log.e(TAG, "关联资源失败: HTTP ${associateResponse.code}")
                    notificationManager.showFailedNotification(taskId, fileName, "关联资源失败")
                    return@withContext Result.failure(
                        workDataOf(KEY_ERROR_MESSAGE to "关联资源失败: HTTP ${associateResponse.code}")
                    )
                }

                Log.d(TAG, "关联资源成功: playlistId=$playlistId")
            }

            // ========== Step 3: 上传完成，显示完成通知 ==========
            Log.d(TAG, "上传完成: $fileName, 大小: $totalBytes bytes")
            notificationManager.showCompleteNotification(taskId, fileName)

            // 发送上传成功事件，通知云盘播单页面刷新数据
            uploadEventManager.sendUploadSuccessEvent(playlistId)

            Result.success(
                workDataOf(
                    KEY_TASK_ID to taskId,
                    KEY_PROGRESS to 100,
                    KEY_TRANSFERRED_BYTES to totalBytes,
                    KEY_TOTAL_BYTES to totalBytes,
                    KEY_REMOTE_URL to remotePath
                )
            )
        } catch (e: InterruptedException) {
            Log.d(TAG, "上传被中断: $fileName, e: ${e.message}")
            notificationManager.cancelNotification(taskId)
            Result.failure(workDataOf(KEY_ERROR_MESSAGE to "已取消"))
        } catch (e: Exception) {
            Log.e(TAG, "上传异常: ${e.message}", e)
            notificationManager.showFailedNotification(taskId, fileName, e.message)
            Result.failure(
                workDataOf(KEY_ERROR_MESSAGE to (e.message ?: "未知错误"))
            )
        }
    }


    /**
     * 提供前台服务信息
     */
    override suspend fun getForegroundInfo(): ForegroundInfo {
        val taskId = inputData.getString(KEY_TASK_ID) ?: "unknown"
        val fileName = inputData.getString(KEY_FILE_NAME) ?: "上传文件"
        return notificationManager.createForegroundInfo(taskId, fileName, 0)
    }

    /**
     * 带进度回调的 RequestBody 包装类
     * 通过包装 ForwardingSink 来追踪实际写入网络的字节数
     */
    private class ProgressRequestBody(
        private val delegate: RequestBody,
        private val onProgress: (bytesWritten: Long) -> Unit,
        private val onStopped: () -> Boolean
    ) : RequestBody() {

        override fun contentType(): MediaType? = delegate.contentType()

        override fun contentLength(): Long = delegate.contentLength()

        override fun writeTo(sink: BufferedSink) {
            val countingSink = CountingSink(sink)
            val bufferedSink = countingSink.buffer()

            delegate.writeTo(bufferedSink)

            bufferedSink.flush()
        }

        /**
         * 计数 Sink，追踪实际写入的字节数
         */
        private inner class CountingSink(delegate: okio.Sink) : ForwardingSink(delegate) {
            private var bytesWritten = 0L

            override fun write(source: Buffer, byteCount: Long) {
                // 检查是否已取消
                if (onStopped()) {
                    throw InterruptedException("上传已取消")
                }

                super.write(source, byteCount)
                bytesWritten += byteCount

                // 回调进度
                onProgress(bytesWritten)
            }
        }
    }
}
