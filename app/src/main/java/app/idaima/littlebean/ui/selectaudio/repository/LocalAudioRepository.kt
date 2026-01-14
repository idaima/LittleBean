package app.idaima.littlebean.ui.selectaudio.repository

import android.content.ContentResolver
import android.content.Context
import android.provider.MediaStore
import app.idaima.littlebean.ui.selectaudio.model.LocalAudioFile
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 本地音频仓库
 * 使用 MediaStore API 查询设备上的音频文件
 */
@Singleton
class LocalAudioRepository @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    companion object {
        // 最大文件大小：30MB
        private const val MAX_FILE_SIZE = 30L * 1024 * 1024

        // 支持的 MIME 类型：MP3
        private const val MIME_TYPE_MP3 = "audio/mpeg"
    }

    /**
     * 查询设备上的 MP3 音频文件
     * @return 符合条件的音频文件列表（MP3 格式，大小 ≤ 30MB）
     */
    suspend fun queryAudioFiles(): List<LocalAudioFile> = withContext(Dispatchers.IO) {
        val audioFiles = mutableListOf<LocalAudioFile>()

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATE_MODIFIED
        )

        // 查询条件：MP3 格式 且 大小 ≤ 30MB
        val selection =
            "${MediaStore.Audio.Media.MIME_TYPE} = ? AND ${MediaStore.Audio.Media.SIZE} <= ?"
        val selectionArgs = arrayOf(MIME_TYPE_MP3, MAX_FILE_SIZE.toString())

        // 按修改时间降序排列（最新的在前）
        val sortOrder = "${MediaStore.Audio.Media.DATE_MODIFIED} DESC"

        val contentResolver: ContentResolver = context.contentResolver

        contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            sortOrder
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val displayNameColumn =
                cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val dataColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
            val sizeColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val dateModifiedColumn =
                cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                val displayName = cursor.getString(displayNameColumn) ?: ""
                val title = cursor.getString(titleColumn) ?: displayName.substringBeforeLast(".")
                val filePath = cursor.getString(dataColumn) ?: ""
                val size = cursor.getLong(sizeColumn)
                val duration = cursor.getLong(durationColumn)
                val dateModified = cursor.getLong(dateModifiedColumn)

                // 确保文件路径有效
                if (filePath.isNotEmpty()) {
                    audioFiles.add(
                        LocalAudioFile(
                            id = id,
                            name = title,
                            displayName = displayName,
                            filePath = filePath,
                            size = size,
                            duration = duration,
                            dateModified = dateModified
                        )
                    )
                }
            }
        }

        audioFiles
    }
}
