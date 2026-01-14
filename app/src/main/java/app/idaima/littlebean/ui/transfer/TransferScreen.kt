package app.idaima.littlebean.ui.transfer

import android.annotation.SuppressLint
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import app.idaima.littlebean.mvi.UiState
import app.idaima.littlebean.transfer.model.TransferStatus
import app.idaima.littlebean.transfer.model.TransferTask
import app.idaima.littlebean.ui.component.EmptyStateContent
import app.idaima.littlebean.ui.component.LoadingStateContent
import kotlinx.coroutines.flow.collectLatest

/**
 * 传输列表页面
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransferScreen() {
    val viewModel = hiltViewModel<TransferViewModel>()
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    // 监听副作用
    LaunchedEffect(Unit) {
        viewModel.effect.collectLatest { effect ->
            when (effect) {
                is TransferEffect.ShowToast -> {
                    Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // 每次进入时检查是否有待处理的传输子标签请求（如从选择音频页面跳转时选中上传标签）
    LaunchedEffect(Unit) {
        viewModel.checkPendingTransferTabRequest()
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // 获取多选模式状态
        val isMultiSelectMode =
            (uiState as? UiState.Success)?.data?.multiSelectState?.isMultiSelectMode == true

        TopAppBar(
            title = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.TopStart
                ) {
                    Text(
                        text = "传输列表",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            actions = {
                // 非多选模式时显示编辑按钮
                if (!isMultiSelectMode) {
                    IconButton(
                        onClick = { viewModel.onEvent(TransferEvent.EnterEditMode) }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "编辑"
                        )
                    }
                }
            },
            windowInsets = WindowInsets(0.dp)
        )

        // 内容区域
        when (val state = uiState) {
            is UiState.Initial, is UiState.Loading -> {
                LoadingStateContent()
            }

            is UiState.Error -> {
                EmptyStateContent(message = state.message)
            }

            is UiState.Empty -> {
                EmptyStateContent(message = "暂无传输任务")
            }

            is UiState.Success -> {
                val data = state.data

                // Tab 切换区域
                TransferTabRow(
                    currentTab = data.currentTab,
                    onTabSelected = { viewModel.onEvent(TransferEvent.SwitchTab(it)) }
                )

                HorizontalDivider(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                )

                // 多选操作栏（仅在多选模式下显示）
                if (data.multiSelectState.isMultiSelectMode) {
                    MultiSelectActionBar(
                        selectAllState = data.multiSelectState.getSelectAllState(data.displayTasks.size),
                        selectedCount = data.multiSelectState.selectedIds.size,
                        onSelectAllClick = { viewModel.onEvent(TransferEvent.ToggleSelectAll) },
                        onDeleteClick = { viewModel.onEvent(TransferEvent.ShowDeleteTasksDialog) },
                        onCancelClick = { viewModel.onEvent(TransferEvent.ExitEditMode) }
                    )
                } else {
                    // 筛选按钮区域（非多选模式）
                    FilterButtonRow(
                        currentFilter = data.currentFilter,
                        onFilterSelected = { viewModel.onEvent(TransferEvent.SetFilter(it)) }
                    )
                }

                // 任务列表
                if (data.displayTasks.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyStateContent(
                            message = when (data.currentFilter) {
                                TaskFilter.ALL -> "暂无${if (data.currentTab == TransferTab.DOWNLOAD) "下载" else "上传"}任务"
                                TaskFilter.COMPLETED -> "暂无已完成任务"
                                TaskFilter.IN_PROGRESS -> "暂无进行中任务"
                                TaskFilter.FAILED -> "暂无失败任务"
                            }
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(
                            items = data.displayTasks,
                            key = { it.id }
                        ) { task ->
                            TransferTaskCard(
                                task = task,
                                isMultiSelectMode = data.multiSelectState.isMultiSelectMode,
                                isSelected = data.multiSelectState.selectedIds.contains(task.id),
                                onSelectionChanged = {
                                    viewModel.onEvent(
                                        TransferEvent.ToggleTaskSelection(
                                            task.id
                                        )
                                    )
                                },
                                onPause = { viewModel.onEvent(TransferEvent.PauseTask(task.id)) },
                                onResume = { viewModel.onEvent(TransferEvent.ResumeTask(task.id)) },
                                onCancel = { viewModel.onEvent(TransferEvent.CancelTask(task.id)) },
                                onRetry = { viewModel.onEvent(TransferEvent.RetryTask(task.id)) },
                                onRemove = { viewModel.onEvent(TransferEvent.RemoveTask(task.id)) }
                            )
                        }
                    }
                }

                // 删除确认对话框
                if (data.deleteDialogState.isVisible) {
                    DeleteTasksDialog(
                        selectedCount = data.multiSelectState.selectedIds.size,
                        isDeleting = data.deleteDialogState.isDeleting,
                        deleteLocalFiles = data.deleteDialogState.deleteLocalFiles,
                        showDeleteLocalFilesOption = data.currentTab == TransferTab.DOWNLOAD,
                        onDeleteLocalFilesChange = {
                            viewModel.onEvent(
                                TransferEvent.SetDeleteLocalFiles(
                                    it
                                )
                            )
                        },
                        onConfirm = { viewModel.onEvent(TransferEvent.ConfirmDeleteTasks) },
                        onDismiss = { viewModel.onEvent(TransferEvent.HideDeleteTasksDialog) }
                    )
                }
            }
        }
    }
}

/**
 * 传输 Tab 切换栏
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransferTabRow(
    currentTab: TransferTab,
    onTabSelected: (TransferTab) -> Unit
) {
    val selectedIndex = if (currentTab == TransferTab.DOWNLOAD) 0 else 1

    SecondaryTabRow(
        selectedTabIndex = selectedIndex,
        modifier = Modifier.fillMaxWidth(),
        indicator = {
            Box(
                modifier = Modifier
                    .tabIndicatorOffset(selectedIndex)
                    .fillMaxWidth()
                    .height(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(32.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        },
        divider = {}
    ) {
        Tab(
            selected = currentTab == TransferTab.DOWNLOAD,
            onClick = { onTabSelected(TransferTab.DOWNLOAD) },
            text = {
                Text(
                    text = "下载",
                    fontWeight = if (currentTab == TransferTab.DOWNLOAD) FontWeight.Bold else FontWeight.Normal
                )
            }
        )
        Tab(
            selected = currentTab == TransferTab.UPLOAD,
            onClick = { onTabSelected(TransferTab.UPLOAD) },
            text = {
                Text(
                    text = "上传",
                    fontWeight = if (currentTab == TransferTab.UPLOAD) FontWeight.Bold else FontWeight.Normal
                )
            }
        )
    }
}

/**
 * 筛选按钮行 - 使用分段按钮实现
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterButtonRow(
    currentFilter: TaskFilter,
    onFilterSelected: (TaskFilter) -> Unit
) {
    val options = listOf(
        TaskFilter.ALL to "全部",
        TaskFilter.COMPLETED to "已完成",
        TaskFilter.IN_PROGRESS to "进行中",
        TaskFilter.FAILED to "失败"
    )

    SingleChoiceSegmentedButtonRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        options.forEachIndexed { index, (filter, label) ->
            SegmentedButton(
                selected = currentFilter == filter,
                onClick = { onFilterSelected(filter) },
                shape = SegmentedButtonDefaults.itemShape(
                    index = index,
                    count = options.size
                ),
                icon = {
                    if (currentFilter == filter) {
                        SegmentedButtonDefaults.ActiveIcon()
                    }
                }
            ) {
                Text(text = label)
            }
        }
    }
}

/**
 * 传输任务卡片
 */
@Composable
private fun TransferTaskCard(
    task: TransferTask,
    isMultiSelectMode: Boolean = false,
    isSelected: Boolean = false,
    onSelectionChanged: () -> Unit = {},
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onRemove: () -> Unit
) {
    val isFailed = task.status == TransferStatus.FAILED
    val isCompleted = task.status == TransferStatus.COMPLETED

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isMultiSelectMode) {
                    Modifier.clickable { onSelectionChanged() }
                } else {
                    Modifier
                }
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // 顶部信息区域
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 多选模式下显示 Checkbox
                if (isMultiSelectMode) {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = { onSelectionChanged() },
                        modifier = Modifier.padding(end = 8.dp)
                    )
                }

                // 图标
                TaskIcon(task = task)

                Spacer(modifier = Modifier.width(12.dp))

                // 文件信息
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = task.fileName,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // 副标题（播单名称）
                    Text(
                        text = getTaskSubtitle(task),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    // 文件大小（始终显示）
                    if (task.status == TransferStatus.COMPLETED && task.totalBytes > 0) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = formatFileSize(task.totalBytes),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            maxLines = 1
                        )
                    }

                    // 进度信息（进行中/暂停任务显示）
                    if (task.status == TransferStatus.RUNNING ||
                        task.status == TransferStatus.PENDING ||
                        task.status == TransferStatus.PAUSED ||
                        isFailed
                    ) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${formatFileSize(task.transferredBytes)}  /  ${
                                    formatFileSize(task.totalBytes)
                                }",
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (isFailed) "Error" else "${task.progress}%",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isFailed) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // 已完成标记
                if (isCompleted) {
                    Spacer(modifier = Modifier.width(8.dp))
                    CompletedBadge()
                }
            }

            // 进度条（进行中/暂停/失败状态）
            if (!isCompleted) {
                Spacer(modifier = Modifier.height(12.dp))

                val progress by animateFloatAsState(
                    targetValue = task.progress.toFloat() / 100f,
                    label = "progress"
                )

                val progressColor = when (task.status) {
                    TransferStatus.PAUSED -> MaterialTheme.colorScheme.outline
                    TransferStatus.FAILED, TransferStatus.CANCELLED -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.primary
                }

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = progressColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round
                )
            }

            // 底部操作区域（非已完成状态）
            if (!isCompleted) {
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 状态文本
                    StatusText(task = task)

                    // 操作按钮
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        when (task.status) {
                            TransferStatus.RUNNING, TransferStatus.PENDING -> {
                                // 暂停按钮
                                ActionIconButton(
                                    imageVector = Icons.Default.Pause,
                                    contentDescription = "暂停",
                                    onClick = onPause
                                )
                                // 取消按钮
                                ActionIconButton(
                                    imageVector = Icons.Default.Cancel,
                                    contentDescription = "移除",
                                    onClick = onCancel
                                )
                            }

                            TransferStatus.PAUSED -> {
                                // 恢复按钮
                                ActionIconButton(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "恢复",
                                    onClick = onResume
                                )
                                // 取消按钮
                                ActionIconButton(
                                    imageVector = Icons.Default.Cancel,
                                    contentDescription = "移除",
                                    onClick = onCancel
                                )
                            }

                            TransferStatus.FAILED, TransferStatus.CANCELLED -> {
                                // 重试按钮
                                ActionIconButton(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "重试",
                                    onClick = onRetry
                                )
                                // 移除按钮
                                ActionIconButton(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "移除",
                                    onClick = onRemove
                                )
                            }

                            TransferStatus.COMPLETED -> {
                                // 已完成状态：显示移除按钮，用于清除任务记录
                                ActionIconButton(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "移除",
                                    onClick = onRemove
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 操作图标按钮
 */
@Composable
private fun ActionIconButton(
    imageVector: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(36.dp)
    ) {
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            modifier = Modifier.size(22.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * 已完成标记 - 淡绿色背景圆润徽章
 */
@Composable
private fun CompletedBadge() {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.CheckCircle,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "已完成",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

/**
 * 任务图标 - 固定使用音乐图标和渐变背景
 */
@Composable
private fun TaskIcon(task: TransferTask) {
    // 所有状态都使用渐变色背景
    val gradientColors = when (task.status) {
        TransferStatus.FAILED, TransferStatus.CANCELLED -> {
            listOf(
                MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                MaterialTheme.colorScheme.errorContainer
            )
        }

        TransferStatus.COMPLETED -> {
            // 完成状态使用绿色渐变
            listOf(
                MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                MaterialTheme.colorScheme.primaryContainer
            )
        }

        TransferStatus.PAUSED -> {
            listOf(
                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f),
                MaterialTheme.colorScheme.tertiaryContainer
            )
        }

        else -> {
            // 进行中/等待中 - 主题渐变色
            listOf(
                MaterialTheme.colorScheme.primary,
                MaterialTheme.colorScheme.tertiary
            )
        }
    }

    val iconTint = when (task.status) {
        TransferStatus.FAILED, TransferStatus.CANCELLED ->
            MaterialTheme.colorScheme.onErrorContainer

        TransferStatus.COMPLETED -> MaterialTheme.colorScheme.primary
        TransferStatus.PAUSED -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.onPrimary
    }

    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.linearGradient(gradientColors)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.MusicNote,
            contentDescription = null,
            modifier = Modifier.size(26.dp),
            tint = iconTint
        )
    }
}

/**
 * 状态文本
 */
@Composable
private fun StatusText(task: TransferTask) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        when (task.status) {
            TransferStatus.RUNNING -> {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
                Text(
                    text = "传输中...",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            TransferStatus.PENDING -> {
                Text(
                    text = "连接中...",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            TransferStatus.PAUSED -> {
                Icon(
                    imageVector = Icons.Default.Pause,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "已暂停",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            TransferStatus.CANCELLED -> {
                Icon(
                    imageVector = Icons.Default.Cancel,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "已取消",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            TransferStatus.FAILED -> {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.error
                )
                Text(
                    text = task.errorMessage ?: "传输失败",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            else -> {}
        }
    }
}

/**
 * 获取任务副标题
 */
private fun getTaskSubtitle(task: TransferTask): String {
    return when {
        !task.playlistName.isNullOrBlank() -> "@${task.playlistName}"
        task.playlistId != null -> "#${task.playlistId}"
        else -> "未知"
    }
}

/**
 * 格式化文件大小
 */
@SuppressLint("DefaultLocale")
private fun formatFileSize(bytes: Long): String {
    if (bytes <= 0) return "0KB"
    val sizeMB = bytes / (1024.0 * 1024.0)
    return if (sizeMB >= 1.0) {
        String.format("%.1fMB", sizeMB)
    } else {
        String.format("%.0fKB", sizeMB * 1024)
    }
}

/**
 * 多选操作栏
 */
@Composable
private fun MultiSelectActionBar(
    selectAllState: SelectAllState,
    selectedCount: Int,
    onSelectAllClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onCancelClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val toggleableState = when (selectAllState) {
                SelectAllState.ALL -> ToggleableState.On
                SelectAllState.PARTIAL -> ToggleableState.Indeterminate
                SelectAllState.NONE -> ToggleableState.Off
            }
            TriStateCheckbox(
                state = toggleableState,
                onClick = onSelectAllClick
            )

            Text(
                text = "全选",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.clickable { onSelectAllClick() }
            )

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = "已选 $selectedCount 项",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.weight(1f))

            IconButton(
                onClick = onDeleteClick,
                enabled = selectedCount > 0
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "删除",
                    tint = if (selectedCount > 0) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(onClick = onCancelClick) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "取消",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * 删除任务确认对话框
 */
@Composable
private fun DeleteTasksDialog(
    selectedCount: Int,
    isDeleting: Boolean,
    deleteLocalFiles: Boolean,
    showDeleteLocalFilesOption: Boolean = true,
    onDeleteLocalFilesChange: (Boolean) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { },
        properties = DialogProperties(
            dismissOnBackPress = !isDeleting,
            dismissOnClickOutside = false
        ),
        title = {
            Text(
                text = "删除任务",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    text = "确认删除已选的 $selectedCount 个任务？",
                    style = MaterialTheme.typography.bodyMedium
                )

                // 仅下载任务显示删除本地文件选项
                if (showDeleteLocalFilesOption) {
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable(enabled = !isDeleting) {
                            onDeleteLocalFilesChange(!deleteLocalFiles)
                        }
                    ) {
                        Checkbox(
                            checked = deleteLocalFiles,
                            onCheckedChange = { onDeleteLocalFilesChange(it) },
                            enabled = !isDeleting
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "同时删除本地文件",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isDeleting) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row {
                TextButton(
                    onClick = onDismiss,
                    enabled = !isDeleting
                ) {
                    Text("取消")
                }

                Spacer(modifier = Modifier.width(8.dp))

                TextButton(
                    onClick = onConfirm,
                    enabled = !isDeleting
                ) {
                    if (isDeleting) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Text("删除中...")
                        }
                    } else {
                        Text(
                            text = "确定",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        },
        dismissButton = null
    )
}
