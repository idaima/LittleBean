package app.idaima.littlebean.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import app.idaima.littlebean.data.local.entity.TransferTaskEntity
import kotlinx.coroutines.flow.Flow

/**
 * 传输任务 DAO
 */
@Dao
interface TransferTaskDao {

    /**
     * 获取所有任务（响应式）
     */
    @Query("SELECT * FROM transfer_tasks ORDER BY createdAt DESC")
    fun getAllTasks(): Flow<List<TransferTaskEntity>>

    /**
     * 按类型获取任务
     */
    @Query("SELECT * FROM transfer_tasks WHERE type = :type ORDER BY createdAt DESC")
    fun getTasksByType(type: String): Flow<List<TransferTaskEntity>>

    /**
     * 按ID获取单个任务
     */
    @Query("SELECT * FROM transfer_tasks WHERE id = :id")
    suspend fun getTaskById(id: String): TransferTaskEntity?

    /**
     * 获取所有任务（一次性）
     */
    @Query("SELECT * FROM transfer_tasks ORDER BY createdAt DESC")
    suspend fun getAllTasksOnce(): List<TransferTaskEntity>

    /**
     * 插入任务（冲突时替换）
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: TransferTaskEntity)

    /**
     * 批量插入任务
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tasks: List<TransferTaskEntity>)

    /**
     * 更新任务
     */
    @Update
    suspend fun update(task: TransferTaskEntity)

    /**
     * 删除任务
     */
    @Delete
    suspend fun delete(task: TransferTaskEntity)

    /**
     * 按ID删除任务
     */
    @Query("DELETE FROM transfer_tasks WHERE id = :id")
    suspend fun deleteById(id: String)

    /**
     * 删除已完成的任务（完成、失败、取消）
     */
    @Query("DELETE FROM transfer_tasks WHERE status IN ('COMPLETED', 'FAILED', 'CANCELLED')")
    suspend fun deleteFinishedTasks()

    /**
     * 清空所有任务
     */
    @Query("DELETE FROM transfer_tasks")
    suspend fun deleteAll()
}
