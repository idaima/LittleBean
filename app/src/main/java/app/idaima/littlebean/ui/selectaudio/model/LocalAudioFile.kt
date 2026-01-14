package app.idaima.littlebean.ui.selectaudio.model

/**
 * 本地音频文件数据模型
 * 用于表示从 MediaStore 查询到的设备音频文件
 */
data class LocalAudioFile(
    /** MediaStore ID */
    val id: Long,
    /** 文件名（不含扩展名） */
    val name: String,
    /** 完整文件名（含扩展名） */
    val displayName: String,
    /** 文件绝对路径 */
    val filePath: String,
    /** 文件大小（字节） */
    val size: Long,
    /** 音频时长（毫秒） */
    val duration: Long,
    /** 修改时间（时间戳，秒） */
    val dateModified: Long
) {
    /** 格式化的文件大小（MB） */
    val formattedSize: String
        get() {
            val sizeMB = size / (1024.0 * 1024.0)
            return "%.1fMB".format(sizeMB)
        }

    /** 格式化的时长（mm:ss） */
    val formattedDuration: String
        get() {
            val totalSeconds = duration / 1000
            val minutes = totalSeconds / 60
            val seconds = totalSeconds % 60
            return "%02d:%02d".format(minutes, seconds)
        }

    /** 格式化的修改日期（yyyy-MM-dd） */
    val formattedDate: String
        get() {
            val formatter = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
            return formatter.format(java.util.Date(dateModified * 1000))
        }
}
