package app.idaima.littlebean.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import app.idaima.littlebean.data.local.dao.TransferTaskDao
import app.idaima.littlebean.data.local.entity.TransferTaskEntity

/**
 * 应用数据库
 */
@Database(
    entities = [TransferTaskEntity::class],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    /**
     * 获取传输任务 DAO
     */
    abstract fun transferTaskDao(): TransferTaskDao
}
