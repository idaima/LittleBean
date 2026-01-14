package app.idaima.littlebean.ui.playlistdetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.idaima.littlebean.data.UserManager
import app.idaima.littlebean.mvi.UiState
import app.idaima.littlebean.network.dto.PlaylistResource
import app.idaima.littlebean.transfer.TransferTaskManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 播单详情页面 ViewModel
 * 使用 MVI 架构管理状态
 */
@HiltViewModel
class PlaylistDetailViewModel @Inject constructor(
    private val repository: PlaylistDetailRepository,
    private val transferTaskManager: TransferTaskManager,
    private val userManager: UserManager,
    private val playlistDetailEventManager: PlaylistDetailEventManager
) : ViewModel() {

    private val _uiState = MutableStateFlow<PlaylistDetailUiState>(UiState.Initial)
    val uiState: StateFlow<PlaylistDetailUiState> = _uiState.asStateFlow()

    private val _effect = MutableSharedFlow<PlaylistDetailEffect>()
    val effect: SharedFlow<PlaylistDetailEffect> = _effect.asSharedFlow()

    /** 是否已初始化，避免重复初始化 */
    private var isInitialized = false

    /** 当前播单ID */
    private var currentPlaylistId: Long = 0L

    /** 当前播单标题 */
    private var currentPlaylistTitle: String = ""

    /**
     * 初始化页面数据（供外部调用）
     * 每次进入页面都会刷新数据
     */
    fun initialize(id: Long, title: String) {
        // 每次进入页面时退出多选模式
        exitMultiSelectMode()

        // 如果是同一个播单，直接刷新数据
        if (isInitialized && currentPlaylistId == id) {
            onEvent(PlaylistDetailEvent.Refresh)
            return
        }

        // 首次加载或切换播单，重新初始化
        currentPlaylistId = id
        currentPlaylistTitle = title
        isInitialized = true

        viewModelScope.launch {
            val userName = userManager.userName.first() ?: ""
            _uiState.value = UiState.Success(
                PlaylistDetailData(
                    playlistId = id,
                    playlistTitle = title,
                    userName = userName
                )
            )
            onEvent(PlaylistDetailEvent.Refresh)
        }
    }

    /**
     * 处理用户事件
     */
    fun onEvent(event: PlaylistDetailEvent) {
        when (event) {
            is PlaylistDetailEvent.Refresh -> refresh()
            is PlaylistDetailEvent.Search -> search(event.query)
            is PlaylistDetailEvent.ClearSearch -> clearSearch()
            is PlaylistDetailEvent.ToggleSearchExpanded -> toggleSearchExpanded(event.expanded)
            is PlaylistDetailEvent.ToggleMenu -> toggleMenu(event.visible)
            is PlaylistDetailEvent.ToggleSortMenu -> toggleSortMenu(event.visible)
            is PlaylistDetailEvent.ChangeSortType -> changeSortType(event.sortType)
            is PlaylistDetailEvent.ToggleDescending -> toggleDescending(event.descending)
            is PlaylistDetailEvent.ShowDeleteDialog -> showDeleteDialog()
            is PlaylistDetailEvent.HideDeleteDialog -> hideDeleteDialog()
            is PlaylistDetailEvent.ConfirmDeletePlaylist -> confirmDeletePlaylist()
            is PlaylistDetailEvent.ShowDeleteResourcesDialog -> showDeleteResourcesDialog()
            is PlaylistDetailEvent.HideDeleteResourcesDialog -> hideDeleteResourcesDialog()
            is PlaylistDetailEvent.ConfirmDeleteResources -> confirmDeleteResources()
            is PlaylistDetailEvent.EnterMultiSelectMode -> enterMultiSelectMode(event.resourceId)
            is PlaylistDetailEvent.ExitMultiSelectMode -> exitMultiSelectMode()
            is PlaylistDetailEvent.ToggleResourceSelection -> toggleResourceSelection(event.resourceId)
            is PlaylistDetailEvent.ToggleSelectAll -> toggleSelectAll()
            is PlaylistDetailEvent.DownloadResource -> downloadResource(event.resource)
            is PlaylistDetailEvent.DownloadSelectedResources -> downloadSelectedResources()
        }
    }

    /**
     * 刷新数据（首次加载或下拉刷新）
     */
    private fun refresh() {
        viewModelScope.launch {
            val currentState = _uiState.value as? UiState.Success
            val currentData = currentState?.data ?: PlaylistDetailData(
                playlistId = currentPlaylistId,
                playlistTitle = currentPlaylistTitle
            )

            // 标记为刷新中
            _uiState.value = UiState.Success(currentData.copy(isRefreshing = true))

            try {
                val result = repository.getPlaylistResources(playlistId = currentData.playlistId)

                result.fold(
                    onSuccess = { response ->
                        val sortedList = sortResources(
                            response.list,
                            currentData.sortType,
                            currentData.isDescending
                        )

                        _uiState.value = UiState.Success(
                            currentData.copy(
                                resources = sortedList,
                                resourceNum = response.total,
                                isRefreshing = false,
                                isInitialLoaded = true
                            )
                        )
                    },
                    onFailure = { error ->
                        _uiState.value = UiState.Error(error.message ?: "加载失败", error)
                        _effect.emit(PlaylistDetailEffect.ShowToast("加载失败：${error.message}"))
                    }
                )
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "加载失败", e)
                _effect.emit(PlaylistDetailEffect.ShowToast("加载失败：${e.message}"))
            }
        }
    }

    /**
     * 本地搜索
     */
    private fun search(query: String) {
        val currentState = _uiState.value as? UiState.Success ?: return
        val currentData = currentState.data
        val searchQuery = query.trim()

        if (searchQuery.isEmpty()) {
            _uiState.value = UiState.Success(
                currentData.copy(
                    searchQuery = "",
                    searchResults = emptyList()
                )
            )
        } else {
            val results = currentData.resources.filter { resource ->
                resource.resourceName.contains(searchQuery, ignoreCase = true)
            }
            _uiState.value = UiState.Success(
                currentData.copy(
                    searchQuery = searchQuery,
                    searchResults = results
                )
            )
        }
    }

    /**
     * 清除搜索
     */
    private fun clearSearch() {
        val currentState = _uiState.value as? UiState.Success ?: return
        _uiState.value = UiState.Success(
            currentState.data.copy(
                searchQuery = "",
                searchResults = emptyList(),
                isSearchExpanded = false
            )
        )
    }

    /**
     * 展开/收起搜索框
     */
    private fun toggleSearchExpanded(expanded: Boolean) {
        val currentState = _uiState.value as? UiState.Success ?: return
        _uiState.value = UiState.Success(
            currentState.data.copy(
                isSearchExpanded = expanded,
                searchQuery = if (!expanded) "" else currentState.data.searchQuery,
                searchResults = if (!expanded) emptyList() else currentState.data.searchResults
            )
        )
    }

    /**
     * 显示/隐藏菜单弹窗
     */
    private fun toggleMenu(visible: Boolean) {
        val currentState = _uiState.value as? UiState.Success ?: return
        _uiState.value = UiState.Success(
            currentState.data.copy(
                isMenuVisible = visible,
                isSortMenuVisible = if (!visible) false else currentState.data.isSortMenuVisible
            )
        )
    }

    /**
     * 显示/隐藏排序子菜单
     */
    private fun toggleSortMenu(visible: Boolean) {
        val currentState = _uiState.value as? UiState.Success ?: return
        _uiState.value = UiState.Success(
            currentState.data.copy(isSortMenuVisible = visible)
        )
    }

    /**
     * 切换排序类型
     */
    private fun changeSortType(sortType: SortType) {
        val currentState = _uiState.value as? UiState.Success ?: return
        val currentData = currentState.data

        val sortedList = sortResources(currentData.resources, sortType, currentData.isDescending)
        val sortedSearchResults = if (currentData.searchQuery.isNotBlank()) {
            sortResources(currentData.searchResults, sortType, currentData.isDescending)
        } else emptyList()

        _uiState.value = UiState.Success(
            currentData.copy(
                sortType = sortType,
                resources = sortedList,
                searchResults = sortedSearchResults
            )
        )
    }

    /**
     * 切换倒序
     */
    private fun toggleDescending(descending: Boolean) {
        val currentState = _uiState.value as? UiState.Success ?: return
        val currentData = currentState.data

        val sortedList = sortResources(currentData.resources, currentData.sortType, descending)
        val sortedSearchResults = if (currentData.searchQuery.isNotBlank()) {
            sortResources(currentData.searchResults, currentData.sortType, descending)
        } else emptyList()

        _uiState.value = UiState.Success(
            currentData.copy(
                isDescending = descending,
                resources = sortedList,
                searchResults = sortedSearchResults
            )
        )
    }

    /**
     * 显示删除播单对话框
     */
    private fun showDeleteDialog() {
        val currentState = _uiState.value as? UiState.Success ?: return
        _uiState.value = UiState.Success(
            currentState.data.copy(
                isMenuVisible = false,
                deleteDialogState = DeletePlaylistDialogState(isVisible = true)
            )
        )
    }

    /**
     * 隐藏删除播单对话框
     */
    private fun hideDeleteDialog() {
        val currentState = _uiState.value as? UiState.Success ?: return
        _uiState.value = UiState.Success(
            currentState.data.copy(
                deleteDialogState = DeletePlaylistDialogState(isVisible = false)
            )
        )
    }

    /**
     * 确认删除播单
     */
    private fun confirmDeletePlaylist() {
        val currentState = _uiState.value as? UiState.Success ?: return
        val currentData = currentState.data

        // 更新状态为"删除中"
        _uiState.value = UiState.Success(
            currentData.copy(
                deleteDialogState = currentData.deleteDialogState.copy(isDeleting = true)
            )
        )

        viewModelScope.launch {
            val result = repository.deletePlaylist(currentData.playlistId)

            result.fold(
                onSuccess = {
                    hideDeleteDialog()
                    _effect.emit(PlaylistDetailEffect.ShowToast("删除成功"))
                    _effect.emit(PlaylistDetailEffect.NavigateBack)
                },
                onFailure = { error ->
                    hideDeleteDialog()
                    _effect.emit(PlaylistDetailEffect.ShowToast(error.message ?: "删除失败"))
                }
            )
        }
    }

    /**
     * 显示删除资源对话框
     */
    private fun showDeleteResourcesDialog() {
        val currentState = _uiState.value as? UiState.Success ?: return
        val selectedCount = currentState.data.multiSelectState.selectedIds.size

        if (selectedCount == 0) {
            viewModelScope.launch {
                _effect.emit(PlaylistDetailEffect.ShowToast("请先选择要删除的音频"))
            }
            return
        }

        _uiState.value = UiState.Success(
            currentState.data.copy(
                deleteResourcesDialogState = DeleteResourcesDialogState(isVisible = true)
            )
        )
    }

    /**
     * 隐藏删除资源对话框
     */
    private fun hideDeleteResourcesDialog() {
        val currentState = _uiState.value as? UiState.Success ?: return
        _uiState.value = UiState.Success(
            currentState.data.copy(
                deleteResourcesDialogState = DeleteResourcesDialogState(isVisible = false)
            )
        )
    }

    /**
     * 确认删除选中的资源
     */
    private fun confirmDeleteResources() {
        val currentState = _uiState.value as? UiState.Success ?: return
        val currentData = currentState.data
        val selectedIds = currentData.multiSelectState.selectedIds.toList()

        if (selectedIds.isEmpty()) {
            viewModelScope.launch {
                _effect.emit(PlaylistDetailEffect.ShowToast("请先选择要删除的音频"))
            }
            return
        }

        // 更新状态为"删除中"
        _uiState.value = UiState.Success(
            currentData.copy(
                deleteResourcesDialogState = currentData.deleteResourcesDialogState.copy(isDeleting = true)
            )
        )

        viewModelScope.launch {
            val result = repository.deleteResources(selectedIds)

            result.fold(
                onSuccess = {
                    val deletedCount = selectedIds.size
                    hideDeleteResourcesDialog()
                    exitMultiSelectMode()
                    _effect.emit(PlaylistDetailEffect.ShowToast("成功删除 $deletedCount 个音频"))

                    // 通知云盘播单 tab 刷新数据
                    playlistDetailEventManager.sendResourcesDeletedEvent(
                        playlistId = currentPlaylistId,
                        deletedCount = deletedCount
                    )

                    // 刷新列表
                    refresh()
                },
                onFailure = { error ->
                    hideDeleteResourcesDialog()
                    _effect.emit(PlaylistDetailEffect.ShowToast(error.message ?: "删除失败"))
                }
            )
        }
    }

    /**
     * 排序资源列表
     */
    private fun sortResources(
        resources: List<PlaylistResource>,
        sortType: SortType,
        isDescending: Boolean
    ): List<PlaylistResource> {
        val comparator: Comparator<PlaylistResource> = when (sortType) {
            SortType.NAME -> compareBy { it.resourceName }
            SortType.UPLOAD_TIME -> compareBy { it.createdAt }
        }
        return if (isDescending) {
            resources.sortedWith(comparator.reversed())
        } else {
            resources.sortedWith(comparator)
        }
    }

    /**
     * 进入多选模式
     */
    private fun enterMultiSelectMode(resourceId: Long) {
        val currentState = _uiState.value as? UiState.Success ?: return
        _uiState.value = UiState.Success(
            currentState.data.copy(
                multiSelectState = MultiSelectState(
                    isMultiSelectMode = true,
                    selectedIds = setOf(resourceId)
                )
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
                multiSelectState = MultiSelectState(
                    isMultiSelectMode = false,
                    selectedIds = emptySet()
                )
            )
        )
    }

    /**
     * 切换单个资源的选中状态
     */
    private fun toggleResourceSelection(resourceId: Long) {
        val currentState = _uiState.value as? UiState.Success ?: return
        val currentData = currentState.data
        val currentSelected = currentData.multiSelectState.selectedIds

        val newSelected = if (currentSelected.contains(resourceId)) {
            currentSelected - resourceId
        } else {
            currentSelected + resourceId
        }

        _uiState.value = UiState.Success(
            currentData.copy(
                multiSelectState = currentData.multiSelectState.copy(
                    selectedIds = newSelected
                )
            )
        )
    }

    /**
     * 全选/取消全选
     */
    private fun toggleSelectAll() {
        val currentState = _uiState.value as? UiState.Success ?: return
        val currentData = currentState.data
        val allResourceIds = currentData.resources.map { it.resourceId }.toSet()
        val currentSelectState =
            currentData.multiSelectState.getSelectAllState(currentData.resources.size)

        val newSelected = when (currentSelectState) {
            SelectAllState.ALL -> emptySet()
            else -> allResourceIds
        }

        _uiState.value = UiState.Success(
            currentData.copy(
                multiSelectState = currentData.multiSelectState.copy(
                    selectedIds = newSelected
                )
            )
        )
    }

    // ==================== 下载功能 ====================

    /**
     * 下载单个资源
     */
    private fun downloadResource(resource: PlaylistResource) {
        viewModelScope.launch {
            // 检查是否已存在下载任务
            if (isResourceInDownloadQueue(resource.resourceId)) {
                _effect.emit(PlaylistDetailEffect.ShowToast("该文件已在下载队列中，请勿重复下载"))
                return@launch
            }

            // 获取下载保存路径（MediaStore 相对路径）
            val savePath = getAudiobooksSavePath()

            // 开始下载任务
            transferTaskManager.startDownload(
                downloadUrl = resource.resourceUrl,
                fileName = resource.resourceName,
                savePath = savePath,
                resourceId = resource.resourceId,
                playlistId = currentPlaylistId,
                playlistName = currentPlaylistTitle
            )

            _effect.emit(PlaylistDetailEffect.ShowDownloadStartedSnackBar("已开始下载: ${resource.resourceName}"))
        }
    }

    /**
     * 批量下载选中的资源
     */
    private fun downloadSelectedResources() {
        val currentState = _uiState.value as? UiState.Success ?: return
        val currentData = currentState.data
        val selectedIds = currentData.multiSelectState.selectedIds

        if (selectedIds.isEmpty()) {
            viewModelScope.launch {
                _effect.emit(PlaylistDetailEffect.ShowToast("请先选择要下载的音频"))
            }
            return
        }

        viewModelScope.launch {
            // 获取选中的资源
            val selectedResources = currentData.resources.filter {
                selectedIds.contains(it.resourceId)
            }

            // 检查已存在下载队列的资源
            val existingInQueue = selectedResources.filter {
                isResourceInDownloadQueue(it.resourceId)
            }
            val newResources = selectedResources.filter {
                !isResourceInDownloadQueue(it.resourceId)
            }

            if (newResources.isEmpty()) {
                _effect.emit(PlaylistDetailEffect.ShowToast("所选文件均已在下载队列中"))
                return@launch
            }

            // 获取下载保存路径（MediaStore 相对路径）
            val savePath = getAudiobooksSavePath()

            // 开始下载新任务
            newResources.forEach { resource ->
                transferTaskManager.startDownload(
                    downloadUrl = resource.resourceUrl,
                    fileName = resource.resourceName,
                    savePath = savePath,
                    resourceId = resource.resourceId,
                    playlistId = currentPlaylistId,
                    playlistName = currentPlaylistTitle
                )
            }

            val message = if (existingInQueue.isNotEmpty()) {
                "已开始下载 ${newResources.size} 个文件，${existingInQueue.size} 个文件已在队列中"
            } else {
                "已开始下载 ${newResources.size} 个文件"
            }
            _effect.emit(PlaylistDetailEffect.ShowDownloadStartedSnackBar(message))

            // 退出多选模式
            exitMultiSelectMode()
        }
    }

    /**
     * 检查资源是否已在下载队列中
     */
    private fun isResourceInDownloadQueue(resourceId: Long): Boolean {
        val downloadTasks = transferTaskManager.getDownloadTasks()
        return downloadTasks.any { it.resourceId == resourceId && !it.isFinished }
    }

    /**
     * 获取 MediaStore 相对路径
     *
     * MediaStore API 使用相对路径，会自动放入 Audiobooks 目录下
     * 返回格式如: "LittleBean/播单名称"
     * 最终路径: /storage/emulated/0/Audiobooks/LittleBean/播单名称/
     */
    private fun getAudiobooksSavePath(): String {
        return "LittleBean/${currentPlaylistTitle.sanitizeFileName()}"
    }

    /**
     * 清理文件名，移除非法字符
     */
    private fun String.sanitizeFileName(): String {
        // 替换文件名中的非法字符
        return this.replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .trim()
            .take(100) // 限制长度
    }
}


