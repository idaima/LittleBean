package app.idaima.littlebean.ui.cloudplaylist

import app.idaima.littlebean.mvi.UiEffect
import app.idaima.littlebean.mvi.UiEvent
import app.idaima.littlebean.mvi.UiState
import app.idaima.littlebean.network.dto.CloudDiskInfoResponse
import app.idaima.littlebean.network.dto.CloudPlaylist

/**
 * 多选状态枚举
 */
enum class SelectionState {
    /** 全部未选中 */
    NONE,

    /** 部分选中 */
    PARTIAL,

    /** 全部选中 */
    ALL
}

/**
 * 创建播单对话框状态
 */
data class CreatePlaylistDialogState(
    /** 是否显示对话框 */
    val isVisible: Boolean = false,
    /** 播单名称 */
    val title: String = "",
    /** 是否公开（true-公开/2，false-私密/1） */
    val isOpen: Boolean = true,
    /** 是否正在创建中 */
    val isCreating: Boolean = false,
    /** 输入错误信息 */
    val titleError: String? = null
)

/**
 * 编辑播单对话框状态
 */
data class EditPlaylistDialogState(
    /** 是否显示对话框 */
    val isVisible: Boolean = false,
    /** 播单ID */
    val playlistId: Long = 0,
    /** 播单名称 */
    val title: String = "",
    /** 是否公开（true-公开/2，false-私密/1） */
    val isOpen: Boolean = true,
    /** 是否正在编辑中 */
    val isUpdating: Boolean = false,
    /** 输入错误信息 */
    val titleError: String? = null
)

/**
 * 删除确认对话框状态
 */
data class DeleteConfirmDialogState(
    /** 是否显示对话框 */
    val isVisible: Boolean = false,
    /** 是否正在删除中 */
    val isDeleting: Boolean = false
)

/**
 * 云盘播单页面数据
 */
data class CloudPlaylistData(
    /** 云空间信息 */
    val diskInfo: CloudDiskInfoResponse? = null,
    /** 播单列表 */
    val playlists: List<CloudPlaylist> = emptyList(),
    /** 搜索关键字 */
    val searchQuery: String = "",
    /** 搜索结果（本地过滤） */
    val searchResults: List<CloudPlaylist> = emptyList(),
    /** 搜索是否激活 */
    val isSearchActive: Boolean = false,
    /** 当前页码 */
    val currentPage: Int = 1,
    /** 是否有更多数据 */
    val hasMoreData: Boolean = true,
    /** 是否正在加载更多 */
    val isLoadingMore: Boolean = false,
    /** 是否正在刷新 */
    val isRefreshing: Boolean = false,
    /** 加载更多失败的错误信息 */
    val loadMoreError: String? = null,
    /** 是否处于多选模式 */
    val isMultiSelectMode: Boolean = false,
    /** 已选中的播单ID集合 */
    val selectedIds: Set<Long> = emptySet(),
    /** 创建播单对话框状态 */
    val createDialogState: CreatePlaylistDialogState = CreatePlaylistDialogState(),
    /** 编辑播单对话框状态 */
    val editDialogState: EditPlaylistDialogState = EditPlaylistDialogState(),
    /** 删除确认对话框状态 */
    val deleteDialogState: DeleteConfirmDialogState = DeleteConfirmDialogState()
) {
    /**
     * 获取用于显示的列表数据
     * 如果搜索激活且有搜索关键字，返回搜索结果
     * 否则返回完整的播单列表
     */
    val displayList: List<CloudPlaylist>
        get() = if (isSearchActive && searchQuery.isNotBlank()) {
            searchResults
        } else {
            playlists
        }

    /**
     * 获取当前选中状态
     */
    val selectionState: SelectionState
        get() = when {
            selectedIds.isEmpty() -> SelectionState.NONE
            selectedIds.size == playlists.size -> SelectionState.ALL
            else -> SelectionState.PARTIAL
        }

    /**
     * 已选中的数量
     */
    val selectedCount: Int
        get() = selectedIds.size
}

/**
 * 云盘播单页面 UI 状态别名
 */
typealias CloudPlaylistUiState = UiState<CloudPlaylistData>

/**
 * 云盘播单页面用户事件
 */
sealed class CloudPlaylistEvent : UiEvent {
    /** 刷新数据 */
    data object Refresh : CloudPlaylistEvent()

    /** 加载更多 */
    data object LoadMore : CloudPlaylistEvent()

    /** 搜索 */
    data class Search(val query: String) : CloudPlaylistEvent()

    /** 清除搜索 */
    data object ClearSearch : CloudPlaylistEvent()

    /** 搜索激活状态改变 */
    data class SearchActiveChange(val active: Boolean) : CloudPlaylistEvent()

    /** 软键盘可见状态改变 */
    data class KeyboardVisibilityChange(val isHide: Boolean) : CloudPlaylistEvent()

    // ==================== 多选相关事件 ====================

    /** 进入多选模式（长按触发） */
    data class EnterMultiSelectMode(val playlistId: Long) : CloudPlaylistEvent()

    /** 退出多选模式 */
    data object ExitMultiSelectMode : CloudPlaylistEvent()

    /** 切换选中状态 */
    data class ToggleSelection(val playlistId: Long) : CloudPlaylistEvent()

    /** 全选/取消全选 */
    data object ToggleSelectAll : CloudPlaylistEvent()

    /** 删除选中的播单（显示确认对话框） */
    data object DeleteSelected : CloudPlaylistEvent()

    /** 编辑选中的播单（仅当选中1个时可用） */
    data object EditSelected : CloudPlaylistEvent()

    // ==================== 创建播单相关事件 ====================

    /** 显示创建播单对话框 */
    data object ShowCreateDialog : CloudPlaylistEvent()

    /** 隐藏创建播单对话框 */
    data object HideCreateDialog : CloudPlaylistEvent()

    /** 更新播单名称输入 */
    data class UpdateCreateTitle(val title: String) : CloudPlaylistEvent()

    /** 切换是否公开 */
    data class UpdateCreateIsOpen(val isOpen: Boolean) : CloudPlaylistEvent()

    /** 确认创建播单 */
    data object ConfirmCreatePlaylist : CloudPlaylistEvent()

    // ==================== 编辑播单相关事件 ====================

    /** 隐藏编辑播单对话框 */
    data object HideEditDialog : CloudPlaylistEvent()

    /** 更新编辑播单名称输入 */
    data class UpdateEditTitle(val title: String) : CloudPlaylistEvent()

    /** 切换编辑是否公开 */
    data class UpdateEditIsOpen(val isOpen: Boolean) : CloudPlaylistEvent()

    /** 确认编辑播单 */
    data object ConfirmEditPlaylist : CloudPlaylistEvent()

    // ==================== 删除播单相关事件 ====================

    /** 隐藏删除确认对话框 */
    data object HideDeleteDialog : CloudPlaylistEvent()

    /** 确认删除播单 */
    data object ConfirmDeletePlaylist : CloudPlaylistEvent()
}

/**
 * 云盘播单页面副作用
 */
sealed class CloudPlaylistEffect : UiEffect {
    /** 显示 Toast */
    data class ShowToast(val message: String) : CloudPlaylistEffect()

    /** 隐藏软键盘 */
    data object HideKeyboard : CloudPlaylistEffect()
}
