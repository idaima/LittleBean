package app.idaima.littlebean.data.local.repository

import app.idaima.littlebean.data.local.dao.TransferTaskDao
import app.idaima.littlebean.data.local.entity.toEntity
import app.idaima.littlebean.transfer.model.TransferTask
import app.idaima.littlebean.transfer.model.TransferType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 传输任务仓库
 * 封装数据库操作，提供领域模型
 */
@Singleton
class TransferTaskRepository @Inject constructor(
    private val transferTaskDao: TransferTaskDao
) {

    /**
     * 获取所有任务（响应式）
     */
    val allTasks: Flow<List<TransferTask>> = transferTaskDao.getAllTasks()
        .map { entities -> entities.map { it.toTransferTask() } }

    /**
     * 获取下载任务
     */
    val downloadTasks: Flow<List<TransferTask>> = transferTaskDao
        .getTasksByType(TransferType.DOWNLOAD.name)
        .map { entities -> entities.map { it.toTransferTask() } }

    /**
     * 获取上传任务
     */
    val uploadTasks: Flow<List<TransferTask>> = transferTaskDao
        .getTasksByType(TransferType.UPLOAD.name)
        .map { entities -> entities.map { it.toTransferTask() } }

    /**
     * 获取所有任务（一次性）
     */
    suspend fun getAllTasksOnce(): List<TransferTask> {
        return transferTaskDao.getAllTasksOnce().map { it.toTransferTask() }
    }

    /**
     * 按ID获取任务
     */
    suspend fun getTaskById(id: String): TransferTask? {
        return transferTaskDao.getTaskById(id)?.toTransferTask()
    }

    /**
     * 插入任务
     */
    suspend fun insert(task: TransferTask) {
        transferTaskDao.insert(task.toEntity())
    }

    /**
     * 批量插入任务
     */
    suspend fun insertAll(tasks: List<TransferTask>) {
        transferTaskDao.insertAll(tasks.map { it.toEntity() })
    }

    /**
     * 更新任务
     */
    suspend fun update(task: TransferTask) {
        transferTaskDao.update(task.toEntity())
    }

    /**
     * 删除任务
     */
    suspend fun delete(task: TransferTask) {
        transferTaskDao.delete(task.toEntity())
    }

    /**
     * 按ID删除任务
     */
    suspend fun deleteById(id: String) {
        transferTaskDao.deleteById(id)
    }

    /**
     * 删除已完成的任务
     */
    suspend fun deleteFinishedTasks() {
        transferTaskDao.deleteFinishedTasks()
    }

    /**
     * 清空所有任务
     */
    suspend fun deleteAll() {
        transferTaskDao.deleteAll()
    }
}
