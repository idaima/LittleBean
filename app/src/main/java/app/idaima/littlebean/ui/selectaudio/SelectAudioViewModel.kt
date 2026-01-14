package app.idaima.littlebean.ui.selectaudio

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.idaima.littlebean.mvi.UiState
import app.idaima.littlebean.transfer.TransferTaskManager
import app.idaima.littlebean.transfer.model.TransferItem
import app.idaima.littlebean.ui.selectaudio.model.LocalAudioFile
import app.idaima.littlebean.ui.selectaudio.repository.LocalAudioRepository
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
 * 选择音频页面 ViewModel
 */
@HiltViewModel
class SelectAudioViewModel @Inject constructor(
    private val localAudioRepository: LocalAudioRepository,
    private val transferTaskManager: TransferTaskManager,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    companion object {
        /** 单次最多上传数量 */
        private const val MAX_UPLOAD_COUNT_PER_BATCH = 30

        /** 播单最多资源数量 */
        private const val MAX_PLAYLIST_RESOURCE_COUNT = 200

        /** 上传接口 URL */
        private const val UPLOAD_URL =
            "https://cloud.xiaobien.com/xiaobien-api/content/v1/dir/upload/audio"
    }

    private val _uiState = MutableStateFlow<SelectAudioUiState>(UiState.Initial)
    val uiState: StateFlow<SelectAudioUiState> = _uiState.asStateFlow()

    private val _effect = MutableSharedFlow<SelectAudioEffect>()
    val effect: SharedFlow<SelectAudioEffect> = _effect.asSharedFlow()

    /**
     * 初始化页面参数
     */
    fun initialize(playlistId: Long, playlistName: String, playlistResourceNum: Int) {
        _uiState.value = UiState.Success(
            SelectAudioData(
                playlistId = playlistId,
                playlistName = playlistName,
                playlistResourceNum = playlistResourceNum
            )
        )
    }

    /**
     * 处理用户事件
     */
    fun onEvent(event: SelectAudioEvent) {
        when (event) {
            is SelectAudioEvent.PermissionGranted -> handlePermissionGranted()
            is SelectAudioEvent.PermissionDenied -> handlePermissionDenied()
            is SelectAudioEvent.LoadAudioFiles -> loadAudioFiles()
            is SelectAudioEvent.ToggleSelection -> toggleSelection(event.audioId)
            is SelectAudioEvent.ToggleSelectAll -> toggleSelectAll()
            is SelectAudioEvent.ConfirmUpload -> confirmUpload()
        }
    }

    private fun handlePermissionGranted() {
        updateData { it.copy(hasPermission = true) }
        loadAudioFiles()
    }

    private fun handlePermissionDenied() {
        viewModelScope.launch {
            _effect.emit(SelectAudioEffect.ShowToast("需要存储权限才能读取音频文件"))
        }
    }

    private fun loadAudioFiles() {
        viewModelScope.launch {
            updateData { it.copy(isLoading = true) }

            try {
                val audioFiles = localAudioRepository.queryAudioFiles()
                updateData {
                    it.copy(
                        audioFiles = audioFiles,
                        isLoading = false
                    )
                }
            } catch (e: Exception) {
                updateData { it.copy(isLoading = false) }
                _effect.emit(SelectAudioEffect.ShowToast("加载音频失败：${e.message}"))
            }
        }
    }

    private fun toggleSelection(audioId: Long) {
        updateData { data ->
            val newSelectedIds = if (audioId in data.selectedIds) {
                data.selectedIds - audioId
            } else {
                data.selectedIds + audioId
            }
            data.copy(selectedIds = newSelectedIds)
        }
    }

    private fun toggleSelectAll() {
        updateData { data ->
            val newSelectedIds = when (data.getSelectAllState()) {
                SelectAllState.ALL -> emptySet()
                else -> data.audioFiles.map { it.id }.toSet()
            }
            data.copy(selectedIds = newSelectedIds)
        }
    }

    private fun confirmUpload() {
        val currentData = (uiState.value as? UiState.Success)?.data ?: return
        val selectedFiles = currentData.getSelectedAudioFiles()

        viewModelScope.launch {
            // 校验：选中数量
            if (selectedFiles.isEmpty()) {
                _effect.emit(SelectAudioEffect.ShowToast("请选择要上传的音频"))
                return@launch
            }

            // 校验：单次最多上传数量
            if (selectedFiles.size > MAX_UPLOAD_COUNT_PER_BATCH) {
                _effect.emit(SelectAudioEffect.ShowToast("单次最多上传${MAX_UPLOAD_COUNT_PER_BATCH}首音频"))
                return@launch
            }

            // 校验：播单最多资源数量
            val totalAfterUpload = currentData.playlistResourceNum + selectedFiles.size
            if (totalAfterUpload > MAX_PLAYLIST_RESOURCE_COUNT) {
                val canUpload = MAX_PLAYLIST_RESOURCE_COUNT - currentData.playlistResourceNum
                _effect.emit(
                    SelectAudioEffect.ShowToast(
                        "超出播单容量限制，当前播单还可上传${canUpload}首音频"
                    )
                )
                return@launch
            }

            // 创建上传任务
            createUploadTasks(selectedFiles, currentData.playlistId, currentData.playlistName)

            // 显示 SnackBar 提示，支持点击跳转到传输页面
            _effect.emit(
                SelectAudioEffect.ShowUploadStartedSnackBar(
                    "已添加 ${selectedFiles.size} 个上传任务，请到传输查看"
                )
            )
        }
    }

    private fun createUploadTasks(
        audioFiles: List<LocalAudioFile>,
        playlistId: Long,
        playlistName: String
    ) {
        val uploadItems = audioFiles.map { audio ->
            TransferItem(
                fileName = audio.displayName,
                filePath = audio.filePath,
                remoteUrl = UPLOAD_URL,
                playlistId = playlistId,
                playlistName = playlistName
            )
        }

        transferTaskManager.startBatchUpload(
            items = uploadItems,
            uploadUrl = UPLOAD_URL,
            playlistName = playlistName
        )
    }

    private fun updateData(transform: (SelectAudioData) -> SelectAudioData) {
        _uiState.update { state ->
            when (state) {
                is UiState.Success -> UiState.Success(transform(state.data))
                else -> state
            }
        }
    }
}
