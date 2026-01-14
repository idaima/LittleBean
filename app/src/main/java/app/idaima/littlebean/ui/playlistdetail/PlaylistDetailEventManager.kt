package app.idaima.littlebean.ui.playlistdetail

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 播单详情事件
 */
sealed class PlaylistDetailBroadcastEvent {
    /**
     * 删除资源成功事件
     * @param playlistId 所属播单 ID
     * @param deletedCount 删除的资源数量
     */
    data class ResourcesDeleted(val playlistId: Long, val deletedCount: Int) :
        PlaylistDetailBroadcastEvent()
}

/**
 * 播单详情事件管理器
 * 用于在播单详情页和其他页面之间传递事件
 */
@Singleton
class PlaylistDetailEventManager @Inject constructor() {

    private val _events = MutableSharedFlow<PlaylistDetailBroadcastEvent>(
        replay = 0,
        extraBufferCapacity = 1
    )

    /**
     * 事件流
     */
    val events = _events.asSharedFlow()

    /**
     * 发送删除资源成功事件
     * @param playlistId 所属播单 ID
     * @param deletedCount 删除的资源数量
     */
    fun sendResourcesDeletedEvent(playlistId: Long, deletedCount: Int) {
        _events.tryEmit(PlaylistDetailBroadcastEvent.ResourcesDeleted(playlistId, deletedCount))
    }
}
