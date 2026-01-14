package app.idaima.littlebean.di

import android.content.Context
import androidx.room.Room
import app.idaima.littlebean.data.local.AppDatabase
import app.idaima.littlebean.data.local.dao.TransferTaskDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * 数据库模块
 * 提供 Room 数据库相关依赖
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    /**
     * 提供 AppDatabase 单例
     */
    @Provides
    @Singleton
    fun provideAppDatabase(
        @ApplicationContext context: Context
    ): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "littlebean_database"
        ).build()
    }

    /**
     * 提供 TransferTaskDao
     */
    @Provides
    @Singleton
    fun provideTransferTaskDao(database: AppDatabase): TransferTaskDao {
        return database.transferTaskDao()
    }
}
