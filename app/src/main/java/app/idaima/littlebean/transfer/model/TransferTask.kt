package app.idaima.littlebean.transfer.model

import java.util.UUID

/**
 * 传输任务类型
 */
enum class TransferType {
    DOWNLOAD,
    UPLOAD
}

/**
 * 传输任务状态
 */
enum class TransferStatus {
    /** 等待中 */
    PENDING,

    /** 传输中 */
    RUNNING,

    /** 已暂停 */
    PAUSED,

    /** 已完成 */
    COMPLETED,

    /** 失败 */
    FAILED,

    /** 已取消 */
    CANCELLED
}

/**
 * 传输任务数据模型
 */
data class TransferTask(
    /** 任务唯一ID */
    val id: String = UUID.randomUUID().toString(),
    /** WorkManager 工作ID */
    val workId: UUID? = null,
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
    /** 传输进度（0-100） */
    val progress: Int
        get() = if (totalBytes > 0) {
            ((transferredBytes * 100) / totalBytes).toInt().coerceIn(0, 100)
        } else 0

    /** 是否正在传输 */
    val isActive: Boolean
        get() = status == TransferStatus.RUNNING || status == TransferStatus.PENDING

    /** 是否已完成（成功或失败） */
    val isFinished: Boolean
        get() = status == TransferStatus.COMPLETED ||
                status == TransferStatus.FAILED ||
                status == TransferStatus.CANCELLED

    /** 是否可以恢复下载 */
    val isResumable: Boolean
        get() = status == TransferStatus.PAUSED &&
                contentUri != null &&
                transferredBytes > 0
}

/**
 * 批量传输请求
 */
data class BatchTransferRequest(
    /** 传输类型 */
    val type: TransferType,
    /** 任务列表 */
    val items: List<TransferItem>
)

/**
 * 单个传输项
 */
data class TransferItem(
    /** 文件名称 */
    val fileName: String,
    /** 本地文件路径 */
    val filePath: String,
    /** 远程URL */
    val remoteUrl: String,
    /** 资源ID（可选） */
    val resourceId: Long? = null,
    /** 播单ID（可选） */
    val playlistId: Long? = null,
    /** 播单名称（可选） */
    val playlistName: String? = null
)
