package app.idaima.littlebean.ui.playlistdetail

import app.idaima.littlebean.mvi.UiEffect
import app.idaima.littlebean.mvi.UiEvent
import app.idaima.littlebean.mvi.UiState
import app.idaima.littlebean.network.dto.PlaylistResource

/**
 * 排序类型
 */
enum class SortType {
    /** 按音频名称排序 */
    NAME,

    /** 按上传时间排序 */
    UPLOAD_TIME
}

/**
 * 全选 Checkbox 状态
 */
enum class SelectAllState {
    /** 全部未选中 */
    NONE,

    /** 部分选中 */
    PARTIAL,

    /** 全部选中 */
    ALL
}

/**
 * 多选状态
 */
data class MultiSelectState(
    /** 是否处于多选模式 */
    val isMultiSelectMode: Boolean = false,
    /** 已选中的资源ID集合 */
    val selectedIds: Set<Long> = emptySet()
) {
    /** 获取全选状态 */
    fun getSelectAllState(totalCount: Int): SelectAllState {
        return when {
            selectedIds.isEmpty() -> SelectAllState.NONE
            selectedIds.size == totalCount -> SelectAllState.ALL
            else -> SelectAllState.PARTIAL
        }
    }
}

/**
 * 删除播单对话框状态
 */
data class DeletePlaylistDialogState(
    /** 是否显示对话框 */
    val isVisible: Boolean = false,
    /** 是否正在删除中 */
    val isDeleting: Boolean = false
)

/**
 * 删除资源对话框状态
 */
data class DeleteResourcesDialogState(
    /** 是否显示对话框 */
    val isVisible: Boolean = false,
    /** 是否正在删除中 */
    val isDeleting: Boolean = false
)

/**
 * 播单详情页面数据
 */
data class PlaylistDetailData(
    /** 播单ID */
    val playlistId: Long = 0,
    /** 播单标题 */
    val playlistTitle: String = "",
    /** 音频资源列表 */
    val resources: List<PlaylistResource> = emptyList(),
    /** 音频数量 */
    val resourceNum: Int = 0,
    /** 用户名 */
    val userName: String = "",
    /** 搜索关键字 */
    val searchQuery: String = "",
    /** 搜索结果（本地过滤） */
    val searchResults: List<PlaylistResource> = emptyList(),
    /** 搜索框是否展开 */
    val isSearchExpanded: Boolean = false,
    /** 当前页码 */
    val currentPage: Int = 1,
    /** 是否正在刷新 */
    val isRefreshing: Boolean = false,
    /** 是否已完成首次加载 */
    val isInitialLoaded: Boolean = false,
    /** 排序类型 */
    val sortType: SortType = SortType.NAME,
    /** 是否倒序 */
    val isDescending: Boolean = false,
    /** 是否显示菜单弹窗 */
    val isMenuVisible: Boolean = false,
    /** 是否显示排序子菜单 */
    val isSortMenuVisible: Boolean = false,
    /** 删除播单对话框状态 */
    val deleteDialogState: DeletePlaylistDialogState = DeletePlaylistDialogState(),
    /** 删除资源对话框状态 */
    val deleteResourcesDialogState: DeleteResourcesDialogState = DeleteResourcesDialogState(),
    /** 多选状态 */
    val multiSelectState: MultiSelectState = MultiSelectState()
)

/**
 * 播单详情页面 UI 状态别名
 */
typealias PlaylistDetailUiState = UiState<PlaylistDetailData>

/**
 * 播单详情页面用户事件
 */
sealed class PlaylistDetailEvent : UiEvent {
    /** 刷新数据 */
    data object Refresh : PlaylistDetailEvent()

    /** 搜索 */
    data class Search(val query: String) : PlaylistDetailEvent()

    /** 清除搜索 */
    data object ClearSearch : PlaylistDetailEvent()

    /** 展开/收起搜索框 */
    data class ToggleSearchExpanded(val expanded: Boolean) : PlaylistDetailEvent()

    /** 显示/隐藏菜单弹窗 */
    data class ToggleMenu(val visible: Boolean) : PlaylistDetailEvent()

    /** 显示/隐藏排序子菜单 */
    data class ToggleSortMenu(val visible: Boolean) : PlaylistDetailEvent()

    /** 切换排序类型 */
    data class ChangeSortType(val sortType: SortType) : PlaylistDetailEvent()

    /** 切换倒序 */
    data class ToggleDescending(val descending: Boolean) : PlaylistDetailEvent()

    /** 显示删除播单对话框 */
    data object ShowDeleteDialog : PlaylistDetailEvent()

    /** 隐藏删除播单对话框 */
    data object HideDeleteDialog : PlaylistDetailEvent()

    /** 确认删除播单 */
    data object ConfirmDeletePlaylist : PlaylistDetailEvent()

    /** 显示删除资源对话框 */
    data object ShowDeleteResourcesDialog : PlaylistDetailEvent()

    /** 隐藏删除资源对话框 */
    data object HideDeleteResourcesDialog : PlaylistDetailEvent()

    /** 确认删除选中的资源 */
    data object ConfirmDeleteResources : PlaylistDetailEvent()

    /** 进入多选模式（长按触发） */
    data class EnterMultiSelectMode(val resourceId: Long) : PlaylistDetailEvent()

    /** 退出多选模式 */
    data object ExitMultiSelectMode : PlaylistDetailEvent()

    /** 切换单个资源的选中状态 */
    data class ToggleResourceSelection(val resourceId: Long) : PlaylistDetailEvent()

    /** 全选/取消全选 */
    data object ToggleSelectAll : PlaylistDetailEvent()

    /** 下载单个资源 */
    data class DownloadResource(val resource: PlaylistResource) : PlaylistDetailEvent()

    /** 批量下载选中的资源 */
    data object DownloadSelectedResources : PlaylistDetailEvent()
}

/**
 * 播单详情页面副作用
 */
sealed class PlaylistDetailEffect : UiEffect {
    /** 显示 Toast */
    data class ShowToast(val message: String) : PlaylistDetailEffect()

    /** 导航返回 */
    data object NavigateBack : PlaylistDetailEffect()

    /** 显示下载开始的 Snack bar（带"去查看"按钮） */
    data class ShowDownloadStartedSnackBar(val message: String) : PlaylistDetailEffect()
}

