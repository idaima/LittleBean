package app.idaima.littlebean.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import app.idaima.littlebean.transfer.model.TransferStatus
import app.idaima.littlebean.transfer.model.TransferTask
import app.idaima.littlebean.transfer.model.TransferType
import java.util.UUID

/**
 * 传输任务数据库实体
 */
@Entity(tableName = "transfer_tasks")
data class TransferTaskEntity(
    /** 任务唯一ID */
    @PrimaryKey
    val id: String,
    /** WorkManager 工作ID */
    val workId: String? = null,
    /** 任务类型 */
    val type: TransferType,
    /** 文件名称 */
    val fileName: String,
    /** 文件路径（本地路径） */
    val filePath: String,
    /** 远程URL */
    val remoteUrl: String,
    /** 文件总大小（字节） */
    val totalBytes: Long = 0L,
    /** 已传输大小（字节） */
    val transferredBytes: Long = 0L,
    /** 任务状态 */
    val status: TransferStatus = TransferStatus.PENDING,
    /** 错误信息 */
    val errorMessage: String? = null,
    /** 创建时间 */
    val createdAt: Long = System.currentTimeMillis(),
    /** 更新时间 */
    val updatedAt: Long = System.currentTimeMillis(),
    /** 资源ID（可选，用于关联业务数据） */
    val resourceId: Long? = null,
    /** 播单ID（可选） */
    val playlistId: Long? = null,
    /** 播单名称（可选） */
    val playlistName: String? = null,
    /** MediaStore Content URI（用于断点续传） */
    val contentUri: String? = null
) {
    /**
     * 转换为领域模型
     */
    fun toTransferTask(): TransferTask = TransferTask(
        id = id,
        workId = workId?.let { UUID.fromString(it) },
        type = type,
        fileName = fileName,
        filePath = filePath,
        remoteUrl = remoteUrl,
        totalBytes = totalBytes,
        transferredBytes = transferredBytes,
        status = status,
        errorMessage = errorMessage,
        createdAt = createdAt,
        updatedAt = updatedAt,
        resourceId = resourceId,
        playlistId = playlistId,
        playlistName = playlistName,
        contentUri = contentUri
    )
}

/**
 * TransferTask 扩展函数：转换为数据库实体
 */
fun TransferTask.toEntity(): TransferTaskEntity = TransferTaskEntity(
    id = id,
    workId = workId?.toString(),
    type = type,
    fileName = fileName,
    filePath = filePath,
    remoteUrl = remoteUrl,
    totalBytes = totalBytes,
    transferredBytes = transferredBytes,
    status = status,
    errorMessage = errorMessage,
    createdAt = createdAt,
    updatedAt = updatedAt,
    resourceId = resourceId,
    playlistId = playlistId,
    playlistName = playlistName,
    contentUri = contentUri
)
