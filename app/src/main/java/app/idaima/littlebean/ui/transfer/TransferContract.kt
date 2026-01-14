package app.idaima.littlebean.ui.transfer

import app.idaima.littlebean.mvi.UiEffect
import app.idaima.littlebean.mvi.UiEvent
import app.idaima.littlebean.mvi.UiState
import app.idaima.littlebean.transfer.model.TransferStatus
import app.idaima.littlebean.transfer.model.TransferTask

/**
 * 传输页面 Tab 类型
 */
enum class TransferTab {
    DOWNLOAD,
    UPLOAD
}

/**
 * 任务筛选类型
 */
enum class TaskFilter {
    ALL,        // 全部
    COMPLETED,  // 已完成
    IN_PROGRESS, // 进行中
    FAILED      // 失败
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
    /** 已选中的任务ID集合 */
    val selectedIds: Set<String> = emptySet()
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
 * 删除任务对话框状态
 */
data class DeleteTasksDialogState(
    /** 是否显示对话框 */
    val isVisible: Boolean = false,
    /** 是否正在删除中 */
    val isDeleting: Boolean = false,
    /** 是否同步删除本地文件 */
    val deleteLocalFiles: Boolean = false
)

/**
 * 传输页面数据
 */
data class TransferData(
    val currentTab: TransferTab = TransferTab.DOWNLOAD,
    val currentFilter: TaskFilter = TaskFilter.ALL,
    val downloadTasks: List<TransferTask> = emptyList(),
    val uploadTasks: List<TransferTask> = emptyList(),
    val isRefreshing: Boolean = false,
    /** 多选状态 */
    val multiSelectState: MultiSelectState = MultiSelectState(),
    /** 删除对话框状态 */
    val deleteDialogState: DeleteTasksDialogState = DeleteTasksDialogState()
) {
    /**
     * 根据当前 Tab 和筛选条件获取显示的任务列表
     */
    val displayTasks: List<TransferTask>
        get() {
            val tasks = when (currentTab) {
                TransferTab.DOWNLOAD -> downloadTasks
                TransferTab.UPLOAD -> uploadTasks
            }
            return when (currentFilter) {
                TaskFilter.ALL -> tasks
                TaskFilter.COMPLETED -> tasks.filter {
                    it.status == TransferStatus.COMPLETED
                }

                TaskFilter.IN_PROGRESS -> tasks.filter {
                    it.status == TransferStatus.RUNNING ||
                            it.status == TransferStatus.PENDING ||
                            it.status == TransferStatus.PAUSED
                }

                TaskFilter.FAILED -> tasks.filter {
                    it.status == TransferStatus.FAILED ||
                            it.status == TransferStatus.CANCELLED
                }
            }
        }
}

/**
 * 传输页面 UI 状态别名
 */
typealias TransferUiState = UiState<TransferData>

/**
 * 传输页面用户事件
 */
sealed class TransferEvent : UiEvent {
    data object LoadTasks : TransferEvent()
    data class SwitchTab(val tab: TransferTab) : TransferEvent()
    data class SetFilter(val filter: TaskFilter) : TransferEvent()
    data class PauseTask(val taskId: String) : TransferEvent()
    data class ResumeTask(val taskId: String) : TransferEvent()
    data class CancelTask(val taskId: String) : TransferEvent()
    data class RetryTask(val taskId: String) : TransferEvent()
    data class RemoveTask(val taskId: String) : TransferEvent()
    data object ClearCompleted : TransferEvent()

    // 编辑模式相关事件
    /** 进入编辑模式 */
    data object EnterEditMode : TransferEvent()

    /** 退出编辑模式 */
    data object ExitEditMode : TransferEvent()

    /** 切换任务选中状态 */
    data class ToggleTaskSelection(val taskId: String) : TransferEvent()

    /** 全选/取消全选 */
    data object ToggleSelectAll : TransferEvent()

    /** 显示删除确认对话框 */
    data object ShowDeleteTasksDialog : TransferEvent()

    /** 隐藏删除确认对话框 */
    data object HideDeleteTasksDialog : TransferEvent()

    /** 设置是否删除本地文件 */
    data class SetDeleteLocalFiles(val delete: Boolean) : TransferEvent()

    /** 确认批量删除 */
    data object ConfirmDeleteTasks : TransferEvent()
}

/**
 * 传输页面副作用
 */
sealed class TransferEffect : UiEffect {
    data class ShowToast(val message: String) : TransferEffect()
}
