package app.idaima.littlebean.ui.transfer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.idaima.littlebean.mvi.UiState
import app.idaima.littlebean.navigation.TabNavigationManager
import app.idaima.littlebean.transfer.TransferTaskManager
import app.idaima.littlebean.transfer.model.TransferType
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
 * 传输页面 ViewModel
 * 使用 MVI 架构管理状态
 */
@HiltViewModel
class TransferViewModel @Inject constructor(
    private val transferTaskManager: TransferTaskManager,
    private val tabNavigationManager: TabNavigationManager
) : ViewModel() {

    private val _uiState = MutableStateFlow<TransferUiState>(UiState.Initial)
    val uiState: StateFlow<TransferUiState> = _uiState.asStateFlow()

    private val _effect = MutableSharedFlow<TransferEffect>()
    val effect: SharedFlow<TransferEffect> = _effect.asSharedFlow()

    init {
        observeTasks()
        onEvent(TransferEvent.LoadTasks)
    }

    /**
     * 检查是否有待处理的传输子标签请求
     * 应在 TransferScreen 每次进入时调用
     */
    fun checkPendingTransferTabRequest() {
        tabNavigationManager.consumeTransferTabRequest()?.let { requestedTab ->
            onEvent(TransferEvent.SwitchTab(requestedTab))
        }
    }

    /**
     * 处理用户事件
     */
    fun onEvent(event: TransferEvent) {
        when (event) {
            is TransferEvent.LoadTasks -> loadTasks()
            is TransferEvent.SwitchTab -> switchTab(event.tab)
            is TransferEvent.SetFilter -> setFilter(event.filter)
            is TransferEvent.PauseTask -> pauseTask(event.taskId)
            is TransferEvent.ResumeTask -> resumeTask(event.taskId)
            is TransferEvent.CancelTask -> cancelTask(event.taskId)
            is TransferEvent.RetryTask -> retryTask(event.taskId)
            is TransferEvent.RemoveTask -> removeTask(event.taskId)
            is TransferEvent.ClearCompleted -> clearCompleted()
            // 编辑模式相关事件
            is TransferEvent.EnterEditMode -> enterEditMode()
            is TransferEvent.ExitEditMode -> exitEditMode()
            is TransferEvent.ToggleTaskSelection -> toggleTaskSelection(event.taskId)
            is TransferEvent.ToggleSelectAll -> toggleSelectAll()
            is TransferEvent.ShowDeleteTasksDialog -> showDeleteTasksDialog()
            is TransferEvent.HideDeleteTasksDialog -> hideDeleteTasksDialog()
            is TransferEvent.SetDeleteLocalFiles -> setDeleteLocalFiles(event.delete)
            is TransferEvent.ConfirmDeleteTasks -> confirmDeleteTasks()
        }
    }

    private fun observeTasks() {
        viewModelScope.launch {
            transferTaskManager.tasks.collect { tasksMap ->
                val allTasks = tasksMap.values.toList()
                val downloadTasks = allTasks.filter { it.type == TransferType.DOWNLOAD }
                val uploadTasks = allTasks.filter { it.type == TransferType.UPLOAD }

                val currentState = _uiState.value
                if (currentState is UiState.Success) {
                    _uiState.update {
                        UiState.Success(
                            currentState.data.copy(
                                downloadTasks = downloadTasks,
                                uploadTasks = uploadTasks
                            )
                        )
                    }
                } else {
                    _uiState.value = UiState.Success(
                        TransferData(
                            downloadTasks = downloadTasks,
                            uploadTasks = uploadTasks
                        )
                    )
                }
            }
        }
    }

    private fun loadTasks() {
        val allTasks = transferTaskManager.getAllTasks()
        val downloadTasks = allTasks.filter { it.type == TransferType.DOWNLOAD }
        val uploadTasks = allTasks.filter { it.type == TransferType.UPLOAD }

        _uiState.value = UiState.Success(
            TransferData(
                downloadTasks = downloadTasks,
                uploadTasks = uploadTasks
            )
        )
    }

    private fun switchTab(tab: TransferTab) {
        val currentState = _uiState.value
        if (currentState is UiState.Success) {
            _uiState.update {
                UiState.Success(currentState.data.copy(currentTab = tab))
            }
        }
    }

    private fun setFilter(filter: TaskFilter) {
        val currentState = _uiState.value
        if (currentState is UiState.Success) {
            _uiState.update {
                UiState.Success(currentState.data.copy(currentFilter = filter))
            }
        }
    }

    private fun pauseTask(taskId: String) {
        transferTaskManager.pauseTask(taskId)
        viewModelScope.launch {
            _effect.emit(TransferEffect.ShowToast("任务已暂停"))
        }
    }

    private fun resumeTask(taskId: String) {
        transferTaskManager.resumeTask(taskId)
        viewModelScope.launch {
            _effect.emit(TransferEffect.ShowToast("任务已恢复"))
        }
    }

    private fun cancelTask(taskId: String) {
        transferTaskManager.cancelTask(taskId)
        viewModelScope.launch {
            _effect.emit(TransferEffect.ShowToast("任务已取消"))
        }
    }

    private fun retryTask(taskId: String) {
        transferTaskManager.retryTask(taskId)
        viewModelScope.launch {
            _effect.emit(TransferEffect.ShowToast("正在重试..."))
        }
    }

    private fun removeTask(taskId: String) {
        transferTaskManager.removeTask(taskId)
        viewModelScope.launch {
            _effect.emit(TransferEffect.ShowToast("任务已移除"))
        }
    }

    private fun clearCompleted() {
        transferTaskManager.clearCompletedTasks()
        viewModelScope.launch {
            _effect.emit(TransferEffect.ShowToast("已清除完成的任务"))
        }
    }

    // ==================== 编辑模式相关方法 ====================

    /**
     * 进入编辑模式
     */
    private fun enterEditMode() {
        val currentState = _uiState.value
        if (currentState is UiState.Success) {
            _uiState.update {
                UiState.Success(
                    currentState.data.copy(
                        multiSelectState = currentState.data.multiSelectState.copy(
                            isMultiSelectMode = true,
                            selectedIds = emptySet()
                        )
                    )
                )
            }
        }
    }

    /**
     * 退出编辑模式
     */
    private fun exitEditMode() {
        val currentState = _uiState.value
        if (currentState is UiState.Success) {
            _uiState.update {
                UiState.Success(
                    currentState.data.copy(
                        multiSelectState = MultiSelectState(
                            isMultiSelectMode = false,
                            selectedIds = emptySet()
                        )
                    )
                )
            }
        }
    }

    /**
     * 切换任务选中状态
     */
    private fun toggleTaskSelection(taskId: String) {
        val currentState = _uiState.value
        if (currentState is UiState.Success) {
            val currentSelected = currentState.data.multiSelectState.selectedIds
            val newSelected = if (currentSelected.contains(taskId)) {
                currentSelected - taskId
            } else {
                currentSelected + taskId
            }
            _uiState.update {
                UiState.Success(
                    currentState.data.copy(
                        multiSelectState = currentState.data.multiSelectState.copy(
                            selectedIds = newSelected
                        )
                    )
                )
            }
        }
    }

    /**
     * 全选/取消全选
     */
    private fun toggleSelectAll() {
        val currentState = _uiState.value
        if (currentState is UiState.Success) {
            val displayTasks = currentState.data.displayTasks
            val currentSelected = currentState.data.multiSelectState.selectedIds
            val allIds = displayTasks.map { it.id }.toSet()

            val newSelected = if (currentSelected.containsAll(allIds)) {
                // 已全选，取消全选
                emptySet()
            } else {
                // 未全选，全选
                allIds
            }

            _uiState.update {
                UiState.Success(
                    currentState.data.copy(
                        multiSelectState = currentState.data.multiSelectState.copy(
                            selectedIds = newSelected
                        )
                    )
                )
            }
        }
    }

    /**
     * 显示删除确认对话框
     */
    private fun showDeleteTasksDialog() {
        val currentState = _uiState.value
        if (currentState is UiState.Success) {
            _uiState.update {
                UiState.Success(
                    currentState.data.copy(
                        deleteDialogState = DeleteTasksDialogState(
                            isVisible = true,
                            isDeleting = false,
                            deleteLocalFiles = false
                        )
                    )
                )
            }
        }
    }

    /**
     * 隐藏删除确认对话框
     */
    private fun hideDeleteTasksDialog() {
        val currentState = _uiState.value
        if (currentState is UiState.Success) {
            _uiState.update {
                UiState.Success(
                    currentState.data.copy(
                        deleteDialogState = DeleteTasksDialogState()
                    )
                )
            }
        }
    }

    /**
     * 设置是否删除本地文件
     */
    private fun setDeleteLocalFiles(delete: Boolean) {
        val currentState = _uiState.value
        if (currentState is UiState.Success) {
            _uiState.update {
                UiState.Success(
                    currentState.data.copy(
                        deleteDialogState = currentState.data.deleteDialogState.copy(
                            deleteLocalFiles = delete
                        )
                    )
                )
            }
        }
    }

    /**
     * 确认批量删除任务
     */
    private fun confirmDeleteTasks() {
        val currentState = _uiState.value
        if (currentState !is UiState.Success) return

        val selectedIds = currentState.data.multiSelectState.selectedIds.toList()
        val deleteLocalFiles = currentState.data.deleteDialogState.deleteLocalFiles

        if (selectedIds.isEmpty()) {
            hideDeleteTasksDialog()
            return
        }

        // 设置删除中状态
        _uiState.update {
            UiState.Success(
                currentState.data.copy(
                    deleteDialogState = currentState.data.deleteDialogState.copy(
                        isDeleting = true
                    )
                )
            )
        }

        viewModelScope.launch {
            // 执行批量删除
            transferTaskManager.removeTasks(selectedIds, deleteLocalFiles)

            // 隐藏对话框并退出编辑模式
            val latestState = _uiState.value
            if (latestState is UiState.Success) {
                _uiState.update {
                    UiState.Success(
                        latestState.data.copy(
                            multiSelectState = MultiSelectState(),
                            deleteDialogState = DeleteTasksDialogState()
                        )
                    )
                }
            }

            _effect.emit(TransferEffect.ShowToast("已删除 ${selectedIds.size} 个任务"))
        }
    }
}
