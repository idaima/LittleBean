package app.idaima.littlebean.ui.cloudplaylist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.idaima.littlebean.mvi.UiState
import app.idaima.littlebean.transfer.UploadEvent
import app.idaima.littlebean.transfer.UploadEventManager
import app.idaima.littlebean.ui.playlistdetail.PlaylistDetailBroadcastEvent
import app.idaima.littlebean.ui.playlistdetail.PlaylistDetailEventManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 云盘播单页面 ViewModel
 * 使用 MVI 架构管理状态
 */
@HiltViewModel
class CloudPlaylistViewModel @Inject constructor(
    private val repository: CloudPlaylistRepository,
    private val uploadEventManager: UploadEventManager,
    private val playlistDetailEventManager: PlaylistDetailEventManager
) : ViewModel() {

    private val _uiState = MutableStateFlow<CloudPlaylistUiState>(UiState.Initial)
    val uiState: StateFlow<CloudPlaylistUiState> = _uiState.asStateFlow()

    private val _effect = MutableSharedFlow<CloudPlaylistEffect>()
    val effect: SharedFlow<CloudPlaylistEffect> = _effect.asSharedFlow()

    /** 每页加载数量 */
    private val pageSize = 10

    init {
        onEvent(CloudPlaylistEvent.Refresh)

        // 订阅上传成功事件，自动刷新数据
        viewModelScope.launch {
            uploadEventManager.uploadEvents.collect { event ->
                when (event) {
                    is UploadEvent.UploadSuccess -> {
                        // 上传成功，刷新播单列表和云空间信息
                        onEvent(CloudPlaylistEvent.Refresh)
                    }
                }
            }
        }

        // 订阅播单详情事件，自动刷新数据
        viewModelScope.launch {
            playlistDetailEventManager.events.collect { event ->
                when (event) {
                    is PlaylistDetailBroadcastEvent.ResourcesDeleted -> {
                        // 播单详情页删除资源成功，刷新播单列表和云空间信息
                        onEvent(CloudPlaylistEvent.Refresh)
                    }
                }
            }
        }
    }

    /**
     * 处理用户事件
     */
    fun onEvent(event: CloudPlaylistEvent) {
        when (event) {
            is CloudPlaylistEvent.Refresh -> refresh()
            is CloudPlaylistEvent.LoadMore -> loadMore()
            is CloudPlaylistEvent.Search -> search(event.query)
            is CloudPlaylistEvent.ClearSearch -> clearSearch()
            is CloudPlaylistEvent.SearchActiveChange -> updateSearchActive(event.active)
            is CloudPlaylistEvent.KeyboardVisibilityChange -> keyboardChange(event.isHide)
            // 多选相关事件
            is CloudPlaylistEvent.EnterMultiSelectMode -> enterMultiSelectMode(event.playlistId)
            is CloudPlaylistEvent.ExitMultiSelectMode -> exitMultiSelectMode()
            is CloudPlaylistEvent.ToggleSelection -> toggleSelection(event.playlistId)
            is CloudPlaylistEvent.ToggleSelectAll -> toggleSelectAll()
            is CloudPlaylistEvent.DeleteSelected -> deleteSelected()
            is CloudPlaylistEvent.EditSelected -> editSelected()
            // 创建播单相关事件
            is CloudPlaylistEvent.ShowCreateDialog -> showCreateDialog()
            is CloudPlaylistEvent.HideCreateDialog -> hideCreateDialog()
            is CloudPlaylistEvent.UpdateCreateTitle -> updateCreateTitle(event.title)
            is CloudPlaylistEvent.UpdateCreateIsOpen -> updateCreateIsOpen(event.isOpen)
            is CloudPlaylistEvent.ConfirmCreatePlaylist -> confirmCreatePlaylist()
            // 编辑播单相关事件
            is CloudPlaylistEvent.HideEditDialog -> hideEditDialog()
            is CloudPlaylistEvent.UpdateEditTitle -> updateEditTitle(event.title)
            is CloudPlaylistEvent.UpdateEditIsOpen -> updateEditIsOpen(event.isOpen)
            is CloudPlaylistEvent.ConfirmEditPlaylist -> confirmEditPlaylist()
            // 删除播单相关事件
            is CloudPlaylistEvent.HideDeleteDialog -> hideDeleteDialog()
            is CloudPlaylistEvent.ConfirmDeletePlaylist -> confirmDeletePlaylist()
        }
    }

    private fun keyboardChange(isHide: Boolean) {
        viewModelScope.launch {
            if (isHide) {
                _effect.emit(CloudPlaylistEffect.HideKeyboard)
            }
        }
    }

    /**
     * 刷新数据（首次加载或下拉刷新）
     */
    private fun refresh() {
        viewModelScope.launch {
            // 如果当前是成功状态，标记为刷新中
            val currentData = (_uiState.value as? UiState.Success)?.data
            if (currentData != null) {
                _uiState.value = UiState.Success(currentData.copy(isRefreshing = true))
            } else {
                _uiState.value = UiState.Loading
            }

            try {
                // 并行加载云空间信息和播单列表
                val diskInfoResult = repository.getCloudDiskInfo()
                val playlistsResult = repository.getCloudPlaylists(page = 1, perPage = pageSize)

                val diskInfo = diskInfoResult.getOrNull()
                val pageData = playlistsResult.getOrNull()

                if (pageData != null) {
                    val newData = CloudPlaylistData(
                        diskInfo = diskInfo,
                        playlists = pageData.list,
                        currentPage = 1,
                        hasMoreData = pageData.hasMore,
                        isRefreshing = false,
                        loadMoreError = null
                    )

                    if (pageData.list.isEmpty()) {
                        _uiState.value = UiState.Empty
                    } else {
                        _uiState.value = UiState.Success(newData)
                    }
                } else {
                    val errorMessage = playlistsResult.exceptionOrNull()?.message ?: "加载失败"
                    _uiState.value = UiState.Error(errorMessage, playlistsResult.exceptionOrNull())
                    _effect.emit(CloudPlaylistEffect.ShowToast(errorMessage))
                }
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "加载失败", e)
                _effect.emit(CloudPlaylistEffect.ShowToast("加载失败：${e.message}"))
            }
        }
    }

    /**
     * 加载更多数据
     */
    private fun loadMore() {
        val currentState = _uiState.value as? UiState.Success ?: return
        val currentData = currentState.data

        // 如果处于多选模式，不加载更多
        if (currentData.isMultiSelectMode) return

        // 如果没有更多数据或正在加载，直接返回
        if (!currentData.hasMoreData || currentData.isLoadingMore) return

        viewModelScope.launch {
            // 标记正在加载更多
            _uiState.update { state ->
                if (state is UiState.Success) {
                    UiState.Success(state.data.copy(isLoadingMore = true, loadMoreError = null))
                } else state
            }

            try {
                val nextPage = currentData.currentPage + 1
                val result = repository.getCloudPlaylists(page = nextPage, perPage = pageSize)

                result.fold(
                    onSuccess = { pageData ->
                        _uiState.update { state ->
                            if (state is UiState.Success) {
                                val newPlaylists = state.data.playlists + pageData.list
                                UiState.Success(
                                    state.data.copy(
                                        playlists = newPlaylists,
                                        currentPage = nextPage,
                                        hasMoreData = pageData.hasMore,
                                        isLoadingMore = false,
                                        loadMoreError = null
                                    )
                                )
                            } else state
                        }
                    },
                    onFailure = { error ->
                        _uiState.update { state ->
                            if (state is UiState.Success) {
                                UiState.Success(
                                    state.data.copy(
                                        isLoadingMore = false,
                                        loadMoreError = error.message ?: "加载失败"
                                    )
                                )
                            } else state
                        }
                    }
                )
            } catch (e: Exception) {
                _uiState.update { state ->
                    if (state is UiState.Success) {
                        UiState.Success(
                            state.data.copy(
                                isLoadingMore = false,
                                loadMoreError = e.message ?: "加载失败"
                            )
                        )
                    } else state
                }
            }
        }
    }

    /**
     * 本地搜索
     * @param query 搜索关键字
     */
    private fun search(query: String) {
        val currentState = _uiState.value as? UiState.Success ?: return
        val currentData = currentState.data

        viewModelScope.launch {
            val searchQuery = query.trim()

            if (searchQuery.isEmpty()) {
                // 搜索关键字为空，清除搜索结果
                _uiState.value = UiState.Success(
                    currentData.copy(
                        searchQuery = "",
                        searchResults = emptyList()
                    )
                )
            } else {
                // 本地过滤播单列表
                val results = currentData.playlists.filter { playlist ->
                    playlist.title.contains(searchQuery, ignoreCase = true)
                }

                _uiState.value = UiState.Success(
                    currentData.copy(
                        searchQuery = searchQuery,
                        searchResults = results
                    )
                )
            }
        }
    }

    /**
     * 清除搜索
     */
    private fun clearSearch() {
        val currentState = _uiState.value as? UiState.Success ?: return

        viewModelScope.launch {
            _uiState.value = UiState.Success(
                currentState.data.copy(
                    searchQuery = "",
                    searchResults = emptyList(),
                    isSearchActive = false
                )
            )
        }
    }

    /**
     * 更新搜索激活状态
     */
    private fun updateSearchActive(active: Boolean) {
        val currentState = _uiState.value as? UiState.Success ?: return

        _uiState.value = UiState.Success(
            currentState.data.copy(isSearchActive = active)
        )

        // 如果取消搜索，清除搜索关键字和结果
        if (!active && currentState.data.searchQuery.isNotBlank()) {
            viewModelScope.launch {
                _uiState.update { state ->
                    if (state is UiState.Success) {
                        UiState.Success(
                            state.data.copy(
                                searchQuery = "",
                                searchResults = emptyList()
                            )
                        )
                    } else state
                }
                _effect.emit(CloudPlaylistEffect.HideKeyboard)
            }
        }
    }

    // ==================== 多选相关逻辑 ====================

    /**
     * 进入多选模式
     * @param playlistId 长按的播单ID，自动选中
     */
    private fun enterMultiSelectMode(playlistId: Long) {
        val currentState = _uiState.value as? UiState.Success ?: return

        _uiState.value = UiState.Success(
            currentState.data.copy(
                isMultiSelectMode = true,
                selectedIds = setOf(playlistId)
            )
        )
    }

    /**
     * 退出多选模式
     */
    private fun exitMultiSelectMode() {
        val currentState = _uiState.value as? UiState.Success ?: return

        _uiState.value = UiState.Success(
            currentState.data.copy(
                isMultiSelectMode = false,
                selectedIds = emptySet()
            )
        )
    }

    /**
     * 切换选中状态
     * @param playlistId 播单ID
     */
    private fun toggleSelection(playlistId: Long) {
        val currentState = _uiState.value as? UiState.Success ?: return
        val currentData = currentState.data

        // 必须在多选模式下
        if (!currentData.isMultiSelectMode) return

        val newSelectedIds = if (currentData.selectedIds.contains(playlistId)) {
            currentData.selectedIds - playlistId
        } else {
            currentData.selectedIds + playlistId
        }

        _uiState.value = UiState.Success(
            currentData.copy(selectedIds = newSelectedIds)
        )
    }

    /**
     * 全选/取消全选
     */
    private fun toggleSelectAll() {
        val currentState = _uiState.value as? UiState.Success ?: return
        val currentData = currentState.data

        // 必须在多选模式下
        if (!currentData.isMultiSelectMode) return

        val newSelectedIds = if (currentData.selectionState == SelectionState.ALL) {
            // 当前是全选状态，取消全选
            emptySet()
        } else {
            // 当前是部分选中或未选中，全选
            currentData.playlists.map { it.id }.toSet()
        }

        _uiState.value = UiState.Success(
            currentData.copy(selectedIds = newSelectedIds)
        )
    }

    /**
     * 删除选中的播单（显示确认对话框）
     */
    private fun deleteSelected() {
        val currentState = _uiState.value as? UiState.Success ?: return
        val currentData = currentState.data

        if (currentData.selectedIds.isEmpty()) return

        // 显示删除确认对话框
        _uiState.value = UiState.Success(
            currentData.copy(
                deleteDialogState = DeleteConfirmDialogState(isVisible = true)
            )
        )
    }

    /**
     * 隐藏删除确认对话框
     */
    private fun hideDeleteDialog() {
        val currentState = _uiState.value as? UiState.Success ?: return

        _uiState.value = UiState.Success(
            currentState.data.copy(
                deleteDialogState = DeleteConfirmDialogState(isVisible = false)
            )
        )
    }

    /**
     * 确认删除播单
     */
    private fun confirmDeletePlaylist() {
        val currentState = _uiState.value as? UiState.Success ?: return
        val currentData = currentState.data

        if (currentData.selectedIds.isEmpty()) return

        // 更新状态为"删除中"
        _uiState.value = UiState.Success(
            currentData.copy(
                deleteDialogState = currentData.deleteDialogState.copy(isDeleting = true)
            )
        )

        viewModelScope.launch {
            val result = repository.deleteCloudPlaylists(currentData.selectedIds.toList())

            result.fold(
                onSuccess = {
                    // 关闭删除对话框
                    hideDeleteDialog()
                    // 退出多选模式
                    exitMultiSelectMode()
                    // 刷新列表和云空间信息
                    refresh()
                },
                onFailure = { error ->
                    // 关闭删除对话框
                    hideDeleteDialog()
                    // 显示错误提示
                    _effect.emit(CloudPlaylistEffect.ShowToast(error.message ?: "删除失败"))
                }
            )
        }
    }

    /**
     * 编辑选中的播单（仅当选中1个时可用）
     */
    private fun editSelected() {
        val currentState = _uiState.value as? UiState.Success ?: return
        val currentData = currentState.data

        if (currentData.selectedCount != 1) return

        val selectedId = currentData.selectedIds.first()
        val selectedPlaylist = currentData.playlists.find { it.id == selectedId } ?: return

        // 显示编辑对话框，并填充当前播单数据
        _uiState.value = UiState.Success(
            currentData.copy(
                editDialogState = EditPlaylistDialogState(
                    isVisible = true,
                    playlistId = selectedPlaylist.id,
                    title = selectedPlaylist.title,
                    isOpen = selectedPlaylist.isOpen == 2 // 2为公开
                )
            )
        )
    }

    // ==================== 创建播单相关逻辑 ====================

    /**
     * 显示创建播单对话框
     */
    private fun showCreateDialog() {
        val currentState = _uiState.value as? UiState.Success ?: return

        _uiState.value = UiState.Success(
            currentState.data.copy(
                createDialogState = CreatePlaylistDialogState(isVisible = true)
            )
        )
    }

    /**
     * 隐藏创建播单对话框
     */
    private fun hideCreateDialog() {
        val currentState = _uiState.value as? UiState.Success ?: return

        _uiState.value = UiState.Success(
            currentState.data.copy(
                createDialogState = CreatePlaylistDialogState(isVisible = false)
            )
        )
    }

    /**
     * 更新创建播单的标题输入
     */
    private fun updateCreateTitle(title: String) {
        val currentState = _uiState.value as? UiState.Success ?: return

        _uiState.value = UiState.Success(
            currentState.data.copy(
                createDialogState = currentState.data.createDialogState.copy(
                    title = title,
                    titleError = null // 清除错误提示
                )
            )
        )
    }

    /**
     * 更新是否公开
     */
    private fun updateCreateIsOpen(isOpen: Boolean) {
        val currentState = _uiState.value as? UiState.Success ?: return

        _uiState.value = UiState.Success(
            currentState.data.copy(
                createDialogState = currentState.data.createDialogState.copy(isOpen = isOpen)
            )
        )
    }

    /**
     * 确认创建播单
     */
    private fun confirmCreatePlaylist() {
        val currentState = _uiState.value as? UiState.Success ?: return
        val dialogState = currentState.data.createDialogState

        // 校验输入
        if (dialogState.title.isBlank()) {
            _uiState.value = UiState.Success(
                currentState.data.copy(
                    createDialogState = dialogState.copy(titleError = "请输入播单名称")
                )
            )
            return
        }

        // 开始创建，更新状态为"创建中"
        _uiState.value = UiState.Success(
            currentState.data.copy(
                createDialogState = dialogState.copy(isCreating = true)
            )
        )

        viewModelScope.launch {
            val result = repository.createCloudPlaylist(
                title = dialogState.title,
                isOpen = if (dialogState.isOpen) 2 else 1
            )

            result.fold(
                onSuccess = {
                    // 关闭对话框
                    hideCreateDialog()
                    // 刷新列表
                    refresh()
                },
                onFailure = { error ->
                    // 关闭对话框
                    hideCreateDialog()
                    // 显示错误提示
                    _effect.emit(CloudPlaylistEffect.ShowToast(error.message ?: "创建失败"))
                }
            )
        }
    }

    // ==================== 编辑播单相关逻辑 ====================

    /**
     * 隐藏编辑播单对话框
     */
    private fun hideEditDialog() {
        val currentState = _uiState.value as? UiState.Success ?: return

        _uiState.value = UiState.Success(
            currentState.data.copy(
                editDialogState = EditPlaylistDialogState(isVisible = false)
            )
        )
    }

    /**
     * 更新编辑播单的标题输入
     */
    private fun updateEditTitle(title: String) {
        val currentState = _uiState.value as? UiState.Success ?: return

        _uiState.value = UiState.Success(
            currentState.data.copy(
                editDialogState = currentState.data.editDialogState.copy(
                    title = title,
                    titleError = null // 清除错误提示
                )
            )
        )
    }

    /**
     * 更新编辑是否公开
     */
    private fun updateEditIsOpen(isOpen: Boolean) {
        val currentState = _uiState.value as? UiState.Success ?: return

        _uiState.value = UiState.Success(
            currentState.data.copy(
                editDialogState = currentState.data.editDialogState.copy(isOpen = isOpen)
            )
        )
    }

    /**
     * 确认编辑播单
     */
    private fun confirmEditPlaylist() {
        val currentState = _uiState.value as? UiState.Success ?: return
        val dialogState = currentState.data.editDialogState

        // 校验输入
        if (dialogState.title.isBlank()) {
            _uiState.value = UiState.Success(
                currentState.data.copy(
                    editDialogState = dialogState.copy(titleError = "请输入播单名称")
                )
            )
            return
        }

        // 开始编辑，更新状态为"编辑中"
        _uiState.value = UiState.Success(
            currentState.data.copy(
                editDialogState = dialogState.copy(isUpdating = true)
            )
        )

        viewModelScope.launch {
            val result = repository.updateCloudPlaylist(
                id = dialogState.playlistId,
                title = dialogState.title,
                isOpen = if (dialogState.isOpen) 2 else 1
            )

            result.fold(
                onSuccess = {
                    // 关闭编辑对话框
                    hideEditDialog()
                    // 退出多选模式
                    exitMultiSelectMode()
                    // 刷新列表以获取最新数据
                    refresh()
                },
                onFailure = { error ->
                    // 关闭编辑对话框
                    hideEditDialog()
                    // 显示错误提示
                    _effect.emit(CloudPlaylistEffect.ShowToast(error.message ?: "编辑失败"))
                }
            )
        }
    }
}
