package app.idaima.littlebean.ui.selectaudio

import app.idaima.littlebean.mvi.UiEffect
import app.idaima.littlebean.mvi.UiEvent
import app.idaima.littlebean.mvi.UiState
import app.idaima.littlebean.ui.selectaudio.model.LocalAudioFile

/**
 * 全选状态
 */
enum class SelectAllState {
    /** 全部未选 */
    NONE,

    /** 部分选中 */
    PARTIAL,

    /** 全部选中 */
    ALL
}

/**
 * 选择音频页面数据
 */
data class SelectAudioData(
    /** 音频文件列表 */
    val audioFiles: List<LocalAudioFile> = emptyList(),
    /** 选中的音频 ID 集合 */
    val selectedIds: Set<Long> = emptySet(),
    /** 是否正在加载 */
    val isLoading: Boolean = false,
    /** 是否已获得权限 */
    val hasPermission: Boolean = false,
    /** 播单ID */
    val playlistId: Long = 0,
    /** 播单名称 */
    val playlistName: String = "",
    /** 播单当前资源数量 */
    val playlistResourceNum: Int = 0
) {
    /** 选中数量 */
    val selectedCount: Int
        get() = selectedIds.size

    /** 获取全选状态 */
    fun getSelectAllState(): SelectAllState {
        return when {
            selectedIds.isEmpty() -> SelectAllState.NONE
            selectedIds.size == audioFiles.size -> SelectAllState.ALL
            else -> SelectAllState.PARTIAL
        }
    }

    /** 获取选中的音频文件列表 */
    fun getSelectedAudioFiles(): List<LocalAudioFile> {
        return audioFiles.filter { it.id in selectedIds }
    }
}

/**
 * 选择音频页面 UI 状态别名
 */
typealias SelectAudioUiState = UiState<SelectAudioData>

/**
 * 选择音频页面用户事件
 */
sealed class SelectAudioEvent : UiEvent {
    /** 权限已授予 */
    data object PermissionGranted : SelectAudioEvent()

    /** 权限被拒绝 */
    data object PermissionDenied : SelectAudioEvent()

    /** 加载音频列表 */
    data object LoadAudioFiles : SelectAudioEvent()

    /** 切换单个音频的选中状态 */
    data class ToggleSelection(val audioId: Long) : SelectAudioEvent()

    /** 全选/取消全选 */
    data object ToggleSelectAll : SelectAudioEvent()

    /** 确认上传 */
    data object ConfirmUpload : SelectAudioEvent()
}

/**
 * 选择音频页面副作用
 */
sealed class SelectAudioEffect : UiEffect {
    /** 显示 Toast */
    data class ShowToast(val message: String) : SelectAudioEffect()

    /** 导航返回 */
    data object NavigateBack : SelectAudioEffect()

    /** 跳转到传输页面 */
    data object NavigateToTransfer : SelectAudioEffect()

    /** 请求权限 */
    data object RequestPermission : SelectAudioEffect()

    /** 显示上传开始的 SnackBar（支持点击跳转） */
    data class ShowUploadStartedSnackBar(val message: String) : SelectAudioEffect()
}
