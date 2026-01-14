package app.idaima.littlebean.transfer

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 上传事件
 */
sealed class UploadEvent {
    /**
     * 上传成功事件
     * @param playlistId 关联的播单 ID
     */
    data class UploadSuccess(val playlistId: Long) : UploadEvent()
}

/**
 * 上传事件管理器
 * 用于在 Worker 和 UI 层之间传递上传完成事件
 */
@Singleton
class UploadEventManager @Inject constructor() {

    private val _uploadEvents = MutableSharedFlow<UploadEvent>(
        replay = 0,
        extraBufferCapacity = 1
    )

    /**
     * 上传事件流
     */
    val uploadEvents = _uploadEvents.asSharedFlow()

    /**
     * 发送上传成功事件
     * @param playlistId 上传关联的播单 ID
     */
    fun sendUploadSuccessEvent(playlistId: Long) {
        _uploadEvents.tryEmit(UploadEvent.UploadSuccess(playlistId))
    }
}
