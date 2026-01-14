package app.idaima.littlebean.transfer

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import app.idaima.littlebean.data.SettingsPreferences
import app.idaima.littlebean.data.local.repository.TransferTaskRepository
import app.idaima.littlebean.transfer.model.TransferItem
import app.idaima.littlebean.transfer.model.TransferStatus
import app.idaima.littlebean.transfer.model.TransferTask
import app.idaima.littlebean.transfer.model.TransferType
import app.idaima.littlebean.transfer.worker.AudioDownloadWorker
import app.idaima.littlebean.transfer.worker.AudioUploadWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import app.idaima.littlebean.ui.settings.NetworkType as SettingsNetworkType

/**
 * 统一的传输任务管理器
 * 管理所有下载和上传任务，提供进度查询、暂停、恢复、取消等功能
 * 支持 Room 数据库持久化
 */
@Singleton
class TransferTaskManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val repository: TransferTaskRepository,
    private val settingsPreferences: SettingsPreferences
) {
    companion object {
        private const val TAG = "TransferTaskManager"
        private const val DOWNLOAD_WORK_NAME_PREFIX = "download_"
        private const val UPLOAD_WORK_NAME_PREFIX = "upload_"
    }

    private val workManager = WorkManager.getInstance(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    // 所有任务的状态（内存缓存）
    private val _tasks = MutableStateFlow<Map<String, TransferTask>>(emptyMap())
    val tasks: StateFlow<Map<String, TransferTask>> = _tasks.asStateFlow()

    // 正在暂停的任务 ID 集合（用于避免竞态条件）
    private val pausingTaskIds = mutableSetOf<String>()

    // 正在取消的任务 ID 集合（用于避免竞态条件）
    private val cancellingTaskIds = mutableSetOf<String>()

    // 是否已初始化
    private var initialized = false

    init {
        // 从数据库加载任务
        loadTasksFromDatabase()
    }

    /**
     * 从数据库加载任务到内存
     */
    private fun loadTasksFromDatabase() {
        scope.launch(Dispatchers.IO) {
            try {
                val savedTasks = repository.getAllTasksOnce()
                val tasksMap = savedTasks.associateBy { it.id }
                _tasks.value = tasksMap
                initialized = true
                Log.d(TAG, "从数据库加载了 ${savedTasks.size} 个任务")

                // 重新观察活跃任务的进度
                savedTasks.filter { it.isActive && it.workId != null }.forEach { task ->
                    task.workId?.let { workId ->
                        observeWorkProgress(task.id, workId)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "从数据库加载任务失败", e)
                initialized = true
            }
        }
    }

    /**
     * 保存任务到数据库
     */
    private fun saveTaskToDatabase(task: TransferTask) {
        scope.launch(Dispatchers.IO) {
            try {
                repository.insert(task)
            } catch (e: Exception) {
                Log.e(TAG, "保存任务到数据库失败: ${task.id}", e)
            }
        }
    }

    /**
     * 从数据库删除任务
     */
    private fun deleteTaskFromDatabase(taskId: String) {
        scope.launch(Dispatchers.IO) {
            try {
                repository.deleteById(taskId)
            } catch (e: Exception) {
                Log.e(TAG, "从数据库删除任务失败: $taskId", e)
            }
        }
    }

    // 下载任务列表
    val downloadTasks: StateFlow<List<TransferTask>>
        get() = MutableStateFlow(
            _tasks.value.values.filter { it.type == TransferType.DOWNLOAD }.toList()
        )

    // 上传任务列表
    val uploadTasks: StateFlow<List<TransferTask>>
        get() = MutableStateFlow(
            _tasks.value.values.filter { it.type == TransferType.UPLOAD }.toList()
        )

    /**
     * 获取所有任务列表
     */
    fun getAllTasks(): List<TransferTask> = _tasks.value.values.toList()

    /**
     * 获取下载任务列表
     */
    fun getDownloadTasks(): List<TransferTask> =
        _tasks.value.values.filter { it.type == TransferType.DOWNLOAD }

    /**
     * 获取上传任务列表
     */
    fun getUploadTasks(): List<TransferTask> =
        _tasks.value.values.filter { it.type == TransferType.UPLOAD }

    /**
     * 获取指定任务
     */
    fun getTask(taskId: String): TransferTask? = _tasks.value[taskId]

    /**
     * 获取活跃任务数量
     */
    fun getActiveTaskCount(): Int = _tasks.value.values.count { it.isActive }

    /**
     * 获取指定类型的活跃任务数量
     */
    fun getActiveTaskCount(type: TransferType): Int =
        _tasks.value.values.count { it.type == type && it.isActive }

    // ==================== 下载相关 ====================

    /**
     * 开始单个下载任务
     * @param downloadUrl 下载地址
     * @param fileName 文件名
     * @param savePath 保存路径（不含文件名）
     * @param resourceId 资源ID（可选）
     * @param playlistId 播单ID（可选）
     * @param playlistName 播单名称（可选）
     * @return 任务ID
     */
    fun startDownload(
        downloadUrl: String,
        fileName: String,
        savePath: String,
        resourceId: Long? = null,
        playlistId: Long? = null,
        playlistName: String? = null
    ): String {
        val taskId = UUID.randomUUID().toString()

        val task = TransferTask(
            id = taskId,
            type = TransferType.DOWNLOAD,
            fileName = fileName,
            filePath = savePath,
            remoteUrl = downloadUrl,
            status = TransferStatus.PENDING,
            resourceId = resourceId,
            playlistId = playlistId,
            playlistName = playlistName
        )

        // 添加到任务列表
        _tasks.update { it + (taskId to task) }

        // 保存到数据库
        saveTaskToDatabase(task)

        // 创建并启动 WorkManager 任务
        enqueueDownloadWork(task)

        return taskId
    }

    /**
     * 批量下载
     * @param items 下载项列表
     * @param savePath 保存路径
     * @param playlistName 播单名称（可选，用于所有下载项）
     * @return 任务ID列表
     */
    fun startBatchDownload(
        items: List<TransferItem>,
        savePath: String,
        playlistName: String? = null
    ): List<String> {
        return items.map { item ->
            startDownload(
                downloadUrl = item.remoteUrl,
                fileName = item.fileName,
                savePath = savePath,
                resourceId = item.resourceId,
                playlistId = item.playlistId,
                playlistName = item.playlistName ?: playlistName
            )
        }
    }

    private fun enqueueDownloadWork(task: TransferTask) {
        val inputData = AudioDownloadWorker.createInputData(
            taskId = task.id,
            downloadUrl = task.remoteUrl,
            filePath = task.filePath,
            fileName = task.fileName
        )

        // 根据设置获取网络类型约束
        scope.launch(Dispatchers.IO) {
            val networkType = try {
                settingsPreferences.getDownloadNetworkTypeOnce()
            } catch (e: Exception) {
                SettingsNetworkType.ALL
            }

            val workNetworkType = when (networkType) {
                SettingsNetworkType.WIFI_ONLY -> NetworkType.UNMETERED
                SettingsNetworkType.ALL -> NetworkType.CONNECTED
            }

            val constraints = Constraints.Builder()
                .setRequiredNetworkType(workNetworkType)
                .build()

            val workRequest = OneTimeWorkRequestBuilder<AudioDownloadWorker>()
                .setInputData(inputData)
                .setConstraints(constraints)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    10,
                    TimeUnit.SECONDS
                )
                .addTag(task.id)
                .addTag("download")
                .build()

            // 更新任务的 workId
            updateTaskAndSave(task.id) { it.copy(workId = workRequest.id) }

            // 使用唯一工作名称，避免重复任务
            workManager.enqueueUniqueWork(
                DOWNLOAD_WORK_NAME_PREFIX + task.id,
                ExistingWorkPolicy.KEEP,
                workRequest
            )

            // 观察工作状态
            observeWorkProgress(task.id, workRequest.id)

            Log.d(TAG, "下载任务已入队: ${task.fileName}, 网络类型: $networkType")
        }
    }

    /**
     * 断点续传的下载任务入队
     */
    private fun enqueueDownloadWorkWithResume(task: TransferTask) {
        val inputData = AudioDownloadWorker.createInputData(
            taskId = task.id,
            downloadUrl = task.remoteUrl,
            filePath = task.filePath,
            fileName = task.fileName,
            resumeBytes = task.transferredBytes,
            resumeUri = task.contentUri
        )

        // 根据设置获取网络类型约束
        scope.launch(Dispatchers.IO) {
            val networkType = try {
                settingsPreferences.getDownloadNetworkTypeOnce()
            } catch (e: Exception) {
                SettingsNetworkType.ALL
            }

            val workNetworkType = when (networkType) {
                SettingsNetworkType.WIFI_ONLY -> NetworkType.UNMETERED
                SettingsNetworkType.ALL -> NetworkType.CONNECTED
            }

            val constraints = Constraints.Builder()
                .setRequiredNetworkType(workNetworkType)
                .build()

            val workRequest = OneTimeWorkRequestBuilder<AudioDownloadWorker>()
                .setInputData(inputData)
                .setConstraints(constraints)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    10,
                    TimeUnit.SECONDS
                )
                .addTag(task.id)
                .addTag("download")
                .build()

            // 更新任务的 workId
            updateTaskAndSave(task.id) { it.copy(workId = workRequest.id) }

            // 使用 REPLACE 策略，替换旧的工作
            workManager.enqueueUniqueWork(
                DOWNLOAD_WORK_NAME_PREFIX + task.id,
                ExistingWorkPolicy.REPLACE,
                workRequest
            )

            observeWorkProgress(task.id, workRequest.id)

            Log.d(
                TAG,
                "断点续传任务已入队: ${task.fileName}, 从 ${task.transferredBytes} bytes 继续, 网络类型: $networkType"
            )
        }
    }

    // ==================== 上传相关 ====================

    /**
     * 开始单个上传任务
     * @param filePath 本地文件路径
     * @param uploadUrl 上传地址
     * @param playlistId 播单ID（可选）
     * @param playlistName 播单名称（可选）
     * @return 任务ID
     */
    fun startUpload(
        filePath: String,
        uploadUrl: String,
        playlistId: Long? = null,
        playlistName: String? = null
    ): String {
        val file = File(filePath)
        val taskId = UUID.randomUUID().toString()

        val task = TransferTask(
            id = taskId,
            type = TransferType.UPLOAD,
            fileName = file.name,
            filePath = filePath,
            remoteUrl = uploadUrl,
            totalBytes = file.length(),
            status = TransferStatus.PENDING,
            playlistId = playlistId,
            playlistName = playlistName
        )

        // 添加到任务列表
        _tasks.update { it + (taskId to task) }

        // 保存到数据库
        saveTaskToDatabase(task)

        // 创建并启动 WorkManager 任务
        enqueueUploadWork(task)

        return taskId
    }

    /**
     * 批量上传
     * @param items 上传项列表
     * @param uploadUrl 上传地址
     * @param playlistName 播单名称（可选，用于所有上传项）
     * @return 任务ID列表
     */
    fun startBatchUpload(
        items: List<TransferItem>,
        uploadUrl: String,
        playlistName: String? = null
    ): List<String> {
        return items.map { item ->
            startUpload(
                filePath = item.filePath,
                uploadUrl = uploadUrl,
                playlistId = item.playlistId,
                playlistName = item.playlistName ?: playlistName
            )
        }
    }

    private fun enqueueUploadWork(task: TransferTask) {
        val inputData = AudioUploadWorker.createInputData(
            taskId = task.id,
            uploadUrl = task.remoteUrl,
            filePath = task.filePath,
            fileName = task.fileName,
            playlistId = task.playlistId
        )

        // 根据设置获取网络类型约束
        scope.launch(Dispatchers.IO) {
            val networkType = try {
                settingsPreferences.getUploadNetworkTypeOnce()
            } catch (e: Exception) {
                SettingsNetworkType.ALL
            }

            val workNetworkType = when (networkType) {
                SettingsNetworkType.WIFI_ONLY -> NetworkType.UNMETERED
                SettingsNetworkType.ALL -> NetworkType.CONNECTED
            }

            val constraints = Constraints.Builder()
                .setRequiredNetworkType(workNetworkType)
                .build()

            val workRequest = OneTimeWorkRequestBuilder<AudioUploadWorker>()
                .setInputData(inputData)
                .setConstraints(constraints)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    10,
                    TimeUnit.SECONDS
                )
                .addTag(task.id)
                .addTag("upload")
                .build()

            // 更新任务的 workId
            updateTaskAndSave(task.id) { it.copy(workId = workRequest.id) }

            workManager.enqueueUniqueWork(
                UPLOAD_WORK_NAME_PREFIX + task.id,
                ExistingWorkPolicy.KEEP,
                workRequest
            )

            observeWorkProgress(task.id, workRequest.id)

            Log.d(TAG, "上传任务已入队: ${task.fileName}, 网络类型: $networkType")
        }
    }

    // ==================== 任务控制 ====================

    /**
     * 暂停指定任务
     */
    fun pauseTask(taskId: String) {
        val task = _tasks.value[taskId] ?: return

        if (task.status != TransferStatus.RUNNING && task.status != TransferStatus.PENDING) {
            Log.w(TAG, "只能暂停运行中或等待中的任务")
            return
        }

        // 【重要】先将任务加入暂停集合，防止后续的 WorkManager 状态更新覆盖
        synchronized(pausingTaskIds) {
            pausingTaskIds.add(taskId)
        }

        // 直接设置状态为 PAUSED，保留当前进度
        updateTaskAndSave(taskId) {
            it.copy(
                status = TransferStatus.PAUSED,
                updatedAt = System.currentTimeMillis()
            )
        }

        // 取消 WorkManager 任务
        task.workId?.let { workId ->
            workManager.cancelWorkById(workId)
        }
        workManager.cancelAllWorkByTag(taskId)

        Log.d(TAG, "任务已暂停: $taskId, 已下载: ${task.transferredBytes} bytes")
    }

    /**
     * 恢复暂停的任务（断点续传）
     */
    fun resumeTask(taskId: String) {
        val task = _tasks.value[taskId] ?: return

        if (task.status != TransferStatus.PAUSED) {
            Log.w(TAG, "只能恢复暂停的任务，当前状态: ${task.status}")
            return
        }

        // 更新状态为等待中
        updateTaskAndSave(taskId) {
            it.copy(
                status = TransferStatus.PENDING,
                workId = null,
                errorMessage = null,
                updatedAt = System.currentTimeMillis()
            )
        }

        // 使用保存的进度和 URI 重新入队（断点续传）
        val updatedTask = _tasks.value[taskId]!!
        when (updatedTask.type) {
            TransferType.DOWNLOAD -> enqueueDownloadWorkWithResume(updatedTask)
            TransferType.UPLOAD -> enqueueUploadWork(updatedTask)  // 上传暂不支持断点续传
        }

        Log.d(TAG, "任务恢复: ${task.fileName}, 从 ${task.transferredBytes} bytes 继续")
    }

    /**
     * 取消指定任务
     */
    fun cancelTask(taskId: String) {
        val task = _tasks.value[taskId] ?: return

        // 【重要】先将任务加入取消集合，防止后续的 WorkManager 状态更新覆盖
        synchronized(cancellingTaskIds) {
            cancellingTaskIds.add(taskId)
        }

        // 直接设置状态为 CANCELLED
        updateTaskAndSave(taskId) {
            it.copy(
                status = TransferStatus.CANCELLED,
                updatedAt = System.currentTimeMillis()
            )
        }

        // 取消 WorkManager 任务
        task.workId?.let { workId ->
            workManager.cancelWorkById(workId)
        }
        workManager.cancelAllWorkByTag(taskId)

        Log.d(TAG, "任务已取消: $taskId")
    }

    /**
     * 取消所有下载任务
     */
    fun cancelAllDownloads() {
        workManager.cancelAllWorkByTag("download")

        _tasks.update { map ->
            map.mapValues { (_, task) ->
                if (task.type == TransferType.DOWNLOAD && task.isActive) {
                    val updatedTask = task.copy(
                        status = TransferStatus.CANCELLED,
                        updatedAt = System.currentTimeMillis()
                    )
                    saveTaskToDatabase(updatedTask)
                    updatedTask
                } else {
                    task
                }
            }
        }

        Log.d(TAG, "所有下载任务已取消")
    }

    /**
     * 取消所有上传任务
     */
    fun cancelAllUploads() {
        workManager.cancelAllWorkByTag("upload")

        _tasks.update { map ->
            map.mapValues { (_, task) ->
                if (task.type == TransferType.UPLOAD && task.isActive) {
                    val updatedTask = task.copy(
                        status = TransferStatus.CANCELLED,
                        updatedAt = System.currentTimeMillis()
                    )
                    saveTaskToDatabase(updatedTask)
                    updatedTask
                } else {
                    task
                }
            }
        }

        Log.d(TAG, "所有上传任务已取消")
    }

    /**
     * 取消所有任务
     */
    fun cancelAllTasks() {
        workManager.cancelAllWorkByTag("download")
        workManager.cancelAllWorkByTag("upload")

        _tasks.update { map ->
            map.mapValues { (_, task) ->
                if (task.isActive) {
                    val updatedTask = task.copy(
                        status = TransferStatus.CANCELLED,
                        updatedAt = System.currentTimeMillis()
                    )
                    saveTaskToDatabase(updatedTask)
                    updatedTask
                } else {
                    task
                }
            }
        }

        Log.d(TAG, "所有任务已取消")
    }

    /**
     * 重试失败的任务
     */
    fun retryTask(taskId: String) {
        val task = _tasks.value[taskId] ?: return

        when (task.status) {
            TransferStatus.PAUSED -> {
                // 暂停的任务使用恢复功能（断点续传）
                resumeTask(taskId)
            }

            TransferStatus.FAILED, TransferStatus.CANCELLED -> {
                // 检查是否可以断点续传
                if (task.contentUri != null && task.transferredBytes > 0) {
                    // 尝试断点续传
                    updateTaskAndSave(taskId) {
                        it.copy(
                            status = TransferStatus.PENDING,
                            workId = null,
                            errorMessage = null,
                            updatedAt = System.currentTimeMillis()
                        )
                    }
                    enqueueDownloadWorkWithResume(_tasks.value[taskId]!!)
                } else {
                    // 没有可恢复的进度，重新开始
                    val newTask = task.copy(
                        id = UUID.randomUUID().toString(),
                        workId = null,
                        status = TransferStatus.PENDING,
                        transferredBytes = 0,
                        contentUri = null,
                        errorMessage = null,
                        createdAt = System.currentTimeMillis(),
                        updatedAt = System.currentTimeMillis()
                    )

                    // 更新内存和数据库
                    _tasks.update { map ->
                        (map - taskId) + (newTask.id to newTask)
                    }
                    deleteTaskFromDatabase(taskId)
                    saveTaskToDatabase(newTask)

                    when (newTask.type) {
                        TransferType.DOWNLOAD -> enqueueDownloadWork(newTask)
                        TransferType.UPLOAD -> enqueueUploadWork(newTask)
                    }
                }
            }

            else -> {
                Log.w(TAG, "只能重试失败、已取消或暂停的任务")
            }
        }

        Log.d(TAG, "任务重试: ${task.fileName}")
    }

    /**
     * 清除已完成的任务
     */
    fun clearCompletedTasks() {
        _tasks.update { map ->
            map.filterValues { !it.isFinished }
        }

        // 从数据库中删除已完成任务
        scope.launch(Dispatchers.IO) {
            try {
                repository.deleteFinishedTasks()
            } catch (e: Exception) {
                Log.e(TAG, "从数据库删除已完成任务失败", e)
            }
        }

        Log.d(TAG, "已清除完成的任务")
    }

    /**
     * 清除指定任务记录
     */
    fun removeTask(taskId: String) {
        val task = _tasks.value[taskId]

        // 如果任务还在运行，先取消
        if (task?.isActive == true) {
            cancelTask(taskId)
        }

        _tasks.update { it - taskId }

        // 从数据库删除
        deleteTaskFromDatabase(taskId)

        Log.d(TAG, "任务已移除: $taskId")
    }

    /**
     * 批量删除任务
     * @param taskIds 任务ID列表
     * @param deleteLocalFiles 是否删除本地文件
     */
    fun removeTasks(taskIds: List<String>, deleteLocalFiles: Boolean) {
        taskIds.forEach { taskId ->
            val task = _tasks.value[taskId]
            if (task != null) {
                // 如果任务还在运行，先取消
                if (task.isActive) {
                    cancelTask(taskId)
                }

                // 删除本地文件（仅下载任务且用户选择删除）
                if (deleteLocalFiles && task.type == TransferType.DOWNLOAD) {
                    deleteLocalFile(task)
                }

                // 移除任务记录
                _tasks.update { it - taskId }
                deleteTaskFromDatabase(taskId)
            }
        }
        Log.d(TAG, "批量删除任务: ${taskIds.size} 个, 删除本地文件: $deleteLocalFiles")
    }

    /**
     * 删除本地文件
     */
    private fun deleteLocalFile(task: TransferTask) {
        try {
            // 优先尝试通过 ContentUri 删除 (MediaStore)
            task.contentUri?.let { uri ->
                context.contentResolver.delete(android.net.Uri.parse(uri), null, null)
                Log.d(TAG, "已通过 ContentUri 删除本地文件: ${task.fileName}")
                return
            }
            // 回退到直接删除文件路径
            val file = File(task.filePath, task.fileName)
            if (file.exists()) {
                if (file.delete()) {
                    Log.d(TAG, "已删除本地文件: ${task.fileName}")
                } else {
                    Log.w(TAG, "删除本地文件失败: ${task.fileName}")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "删除本地文件失败: ${task.fileName}", e)
        }
    }

    // ==================== 进度观察 ====================

    private fun observeWorkProgress(taskId: String, workId: UUID) {
        scope.launch {
            workManager.getWorkInfoByIdFlow(workId).collect { workInfo ->
                workInfo?.let { info ->
                    updateTaskFromWorkInfo(taskId, info)
                }
            }
        }
    }

    private fun updateTaskFromWorkInfo(taskId: String, workInfo: WorkInfo) {
        val currentTask = _tasks.value[taskId] ?: return

        // 检查任务是否正在被暂停（使用 pausingTaskIds 同步标志）
        val isPausingNow = synchronized(pausingTaskIds) { taskId in pausingTaskIds }

        // 检查任务是否正在被取消（使用 cancellingTaskIds 同步标志）
        val isCancellingNow = synchronized(cancellingTaskIds) { taskId in cancellingTaskIds }

        // 如果任务正在被暂停，忽略所有状态更新
        if (isPausingNow) {
            when (workInfo.state) {
                WorkInfo.State.CANCELLED, WorkInfo.State.FAILED -> {
                    // 最终状态，从暂停集合中移除
                    Log.d(TAG, "任务暂停完成，忽略 ${workInfo.state}: $taskId")
                    synchronized(pausingTaskIds) { pausingTaskIds.remove(taskId) }
                }

                else -> {
                    Log.d(TAG, "任务正在暂停，忽略 ${workInfo.state}: $taskId")
                }
            }
            return  // 忽略所有状态更新，保持 PAUSED 状态
        }

        // 如果任务正在被取消，忽略所有状态更新
        if (isCancellingNow) {
            when (workInfo.state) {
                WorkInfo.State.CANCELLED, WorkInfo.State.FAILED -> {
                    // 最终状态，从取消集合中移除
                    Log.d(TAG, "任务取消完成，忽略 ${workInfo.state}: $taskId")
                    synchronized(cancellingTaskIds) { cancellingTaskIds.remove(taskId) }
                }

                else -> {
                    Log.d(TAG, "任务正在取消，忽略 ${workInfo.state}: $taskId")
                }
            }
            return  // 忽略所有状态更新，保持 CANCELLED 状态
        }

        // 如果任务已经是 PAUSED 状态，忽略终止状态更新
        if (currentTask.status == TransferStatus.PAUSED) {
            when (workInfo.state) {
                WorkInfo.State.CANCELLED, WorkInfo.State.FAILED -> {
                    Log.d(TAG, "忽略 ${workInfo.state} 状态更新，任务已暂停: $taskId")
                    return
                }

                else -> { /* 继续处理其他状态（如恢复后的 RUNNING） */
                }
            }
        }

        // 如果任务已经是 CANCELLED 状态，忽略终止状态更新
        if (currentTask.status == TransferStatus.CANCELLED) {
            when (workInfo.state) {
                WorkInfo.State.CANCELLED, WorkInfo.State.FAILED -> {
                    Log.d(TAG, "忽略 ${workInfo.state} 状态更新，任务已取消: $taskId")
                    return
                }

                else -> { /* 继续处理其他状态 */
                }
            }
        }

        // 从输出数据中获取结果
        val outputData = workInfo.outputData
        val isPaused = outputData.getBoolean(AudioDownloadWorker.KEY_IS_PAUSED, false)
        val errorMessage = outputData.getString(AudioDownloadWorker.KEY_ERROR_MESSAGE)
        val outputContentUri = outputData.getString(AudioDownloadWorker.KEY_CONTENT_URI)

        val newStatus = when (workInfo.state) {
            WorkInfo.State.ENQUEUED -> TransferStatus.PENDING
            WorkInfo.State.RUNNING -> TransferStatus.RUNNING
            WorkInfo.State.SUCCEEDED -> TransferStatus.COMPLETED
            WorkInfo.State.FAILED -> {
                // 区分暂停和真正的失败
                if (isPaused) TransferStatus.PAUSED else TransferStatus.FAILED
            }

            WorkInfo.State.BLOCKED -> TransferStatus.PENDING
            WorkInfo.State.CANCELLED -> TransferStatus.CANCELLED
        }

        // 从进度数据或输出数据中获取传输信息
        val progressData = workInfo.progress
        val transferredBytes = progressData.getLong(
            AudioDownloadWorker.KEY_TRANSFERRED_BYTES,
            outputData.getLong(
                AudioDownloadWorker.KEY_TRANSFERRED_BYTES,
                currentTask.transferredBytes
            )
        )
        val totalBytes = progressData.getLong(
            AudioDownloadWorker.KEY_TOTAL_BYTES,
            outputData.getLong(AudioDownloadWorker.KEY_TOTAL_BYTES, currentTask.totalBytes)
        )

        // 获取 contentUri（优先使用进度数据）
        val progressContentUri = progressData.getString(AudioDownloadWorker.KEY_CONTENT_URI)
        val finalContentUri = progressContentUri ?: outputContentUri ?: currentTask.contentUri

        // 更新任务状态并保存到数据库
        updateTaskAndSave(taskId) { task ->
            task.copy(
                status = newStatus,
                transferredBytes = transferredBytes,
                totalBytes = if (totalBytes > 0) totalBytes else task.totalBytes,
                contentUri = finalContentUri,
                errorMessage = if (isPaused) null else errorMessage,
                updatedAt = System.currentTimeMillis()
            )
        }
    }

    /**
     * 更新任务并保存到数据库
     */
    private fun updateTaskAndSave(taskId: String, update: (TransferTask) -> TransferTask) {
        _tasks.update { map ->
            map[taskId]?.let { task ->
                val updatedTask = update(task)
                saveTaskToDatabase(updatedTask)
                map + (taskId to updatedTask)
            } ?: map
        }
    }

    // ==================== 辅助方法 ====================

    /**
     * 获取默认下载保存路径
     */
    fun getDefaultDownloadPath(): String {
        val downloadDir = File(context.getExternalFilesDir(null), "downloads/audio")
        if (!downloadDir.exists()) {
            downloadDir.mkdirs()
        }
        return downloadDir.absolutePath
    }

    /**
     * 获取任务统计信息
     */
    fun getTaskStatistics(): TaskStatistics {
        val allTasks = _tasks.value.values
        return TaskStatistics(
            totalTasks = allTasks.size,
            pendingTasks = allTasks.count { it.status == TransferStatus.PENDING },
            runningTasks = allTasks.count { it.status == TransferStatus.RUNNING },
            pausedTasks = allTasks.count { it.status == TransferStatus.PAUSED },
            completedTasks = allTasks.count { it.status == TransferStatus.COMPLETED },
            failedTasks = allTasks.count { it.status == TransferStatus.FAILED },
            cancelledTasks = allTasks.count { it.status == TransferStatus.CANCELLED },
            downloadTasks = allTasks.count { it.type == TransferType.DOWNLOAD },
            uploadTasks = allTasks.count { it.type == TransferType.UPLOAD }
        )
    }
}

/**
 * 任务统计信息
 */
data class TaskStatistics(
    val totalTasks: Int,
    val pendingTasks: Int,
    val runningTasks: Int,
    val pausedTasks: Int,
    val completedTasks: Int,
    val failedTasks: Int,
    val cancelledTasks: Int,
    val downloadTasks: Int,
    val uploadTasks: Int
)
