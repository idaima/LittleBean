package app.idaima.littlebean.ui.cloudplaylist

import android.annotation.SuppressLint
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import app.idaima.littlebean.mvi.UiState
import app.idaima.littlebean.network.dto.CloudDiskInfoResponse
import app.idaima.littlebean.network.dto.CloudPlaylist
import app.idaima.littlebean.ui.component.EmptyStateContent
import app.idaima.littlebean.ui.component.ErrorStateContent
import app.idaima.littlebean.ui.component.ListLoadState
import app.idaima.littlebean.ui.component.ListLoadStateFooter
import app.idaima.littlebean.ui.component.LoadingStateContent
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * 云盘播单页面
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloudPlaylistScreen(
    onNavigateToDetail: (id: Long, title: String, cover: String) -> Unit = { _, _, _ -> }
) {
    val viewModel = hiltViewModel<CloudPlaylistViewModel>()
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current

    // 搜索状态
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var isSearchActive by rememberSaveable { mutableStateOf(false) }

    // 列表滚动状态
    val listState = rememberLazyListState()

    // 获取多选模式状态
    val isMultiSelectMode = (uiState as? UiState.Success)?.data?.isMultiSelectMode == true

    var isFabVisible by remember { mutableStateOf(true) }

    val isScrolling by remember {
        derivedStateOf { listState.isScrollInProgress }
    }

    val imeBottomPadding = with(LocalDensity.current) { WindowInsets.ime.getBottom(this).toDp() }

    // 监听副作用
    LaunchedEffect(Unit) {
        viewModel.effect.collectLatest { effect ->
            when (effect) {
                is CloudPlaylistEffect.ShowToast -> {
                    Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                }

                is CloudPlaylistEffect.HideKeyboard -> {
                    keyboardController?.hide()
                    // 软键盘关闭时，如果搜索关键词为空且无搜索结果，则收起搜索框
                    val currentState = uiState
                    if (searchQuery.isBlank() &&
                        (currentState !is UiState.Success || currentState.data.searchResults.isEmpty())
                    ) {
                        isSearchActive = false
                        viewModel.onEvent(CloudPlaylistEvent.SearchActiveChange(false))
                    }
                }
            }
        }
    }

    // 监听滚动到底部
    LaunchedEffect(listState) {
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val lastVisibleItem = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisibleItem >= totalItems - 3 && totalItems > 0
        }
            .distinctUntilChanged()
            .collect { shouldLoadMore ->
                if (shouldLoadMore) {
                    viewModel.onEvent(CloudPlaylistEvent.LoadMore)
                }
            }
    }

    LaunchedEffect(imeBottomPadding) {
        val isKeyboardVisible = imeBottomPadding.value > 0

        if (!isKeyboardVisible) {
            viewModel.onEvent(CloudPlaylistEvent.KeyboardVisibilityChange(true))
        }
    }

    // FAB 显示/隐藏逻辑
    LaunchedEffect(isScrolling) {
        if (isScrolling) {
            isFabVisible = false
        } else {
            delay(300)
            isFabVisible = true
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 主内容区域
        Column(modifier = Modifier.fillMaxSize()) {
            // 搜索栏（多选模式下隐藏）
            if (!isMultiSelectMode) {
                SearchBar(
                    inputField = {
                        SearchBarDefaults.InputField(
                            query = searchQuery,
                            onQueryChange = { query ->
                                searchQuery = query
                                viewModel.onEvent(CloudPlaylistEvent.Search(query))
                            },
                            onSearch = { keyboardController?.hide() },
                            expanded = isSearchActive,
                            onExpandedChange = { active ->
                                isSearchActive = active
                                viewModel.onEvent(CloudPlaylistEvent.SearchActiveChange(active))
                            },
                            placeholder = { Text("搜索播单名称") },
                            leadingIcon = {
                                Icon(Icons.Default.Search, contentDescription = "搜索")
                            },
                            trailingIcon = {
                                if (isSearchActive && searchQuery.isNotEmpty()) {
                                    IconButton(onClick = {
                                        searchQuery = ""
                                        viewModel.onEvent(CloudPlaylistEvent.ClearSearch)
                                    }) {
                                        Icon(Icons.Default.Close, contentDescription = "清除")
                                    }
                                }
                            }
                        )
                    },
                    expanded = isSearchActive,
                    onExpandedChange = { active ->
                        isSearchActive = active
                        viewModel.onEvent(CloudPlaylistEvent.SearchActiveChange(active))
                    },
                    windowInsets = WindowInsets(0, 0, 0, 0),
                    colors = SearchBarDefaults.colors(
                        containerColor = Color.Transparent,
                        dividerColor = Color.Transparent,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    // 搜索展开时的内容（搜索结果）
                    when (val state = uiState) {
                        is UiState.Success -> {
                            val searchResults = state.data.searchResults
                            if (searchQuery.isNotBlank()) {
                                if (searchResults.isEmpty()) {
                                    EmptyStateContent(message = "未找到相关播单")
                                } else {
                                    LazyColumn(
                                        contentPadding = PaddingValues(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        items(
                                            items = searchResults,
                                            key = { it.id }
                                        ) { playlist ->
                                            CloudPlaylistItem(
                                                playlist = playlist,
                                                isMultiSelectMode = false,
                                                isSelected = false,
                                                onLongClick = {},
                                                onClick = {
                                                    // 点击搜索结果，导航到播单详情
                                                    onNavigateToDetail(
                                                        playlist.id,
                                                        playlist.title,
                                                        playlist.cover
                                                    )
                                                    // 退出搜索模式
                                                    searchQuery = ""
                                                    isSearchActive = false
                                                    viewModel.onEvent(CloudPlaylistEvent.ClearSearch)
                                                    viewModel.onEvent(
                                                        CloudPlaylistEvent.SearchActiveChange(
                                                            false
                                                        )
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        else -> {}
                    }
                }
            }

            // 主内容区域根据状态显示
            when (val state = uiState) {
                is UiState.Initial, is UiState.Loading -> {
                    LoadingStateContent()
                }

                is UiState.Error -> {
                    ErrorStateContent(
                        message = state.message,
                        onRetry = { viewModel.onEvent(CloudPlaylistEvent.Refresh) }
                    )
                }

                is UiState.Empty -> {
                    EmptyStateContent(message = "暂无播单数据")
                }

                is UiState.Success -> {
                    val data = state.data
                    val refreshState = rememberPullToRefreshState()

                    PullToRefreshBox(
                        isRefreshing = data.isRefreshing,
                        onRefresh = { viewModel.onEvent(CloudPlaylistEvent.Refresh) },
                        state = refreshState,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 16.dp,
                                bottom = 16.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            // 云空间信息卡片
                            if (data.diskInfo != null) {
                                item(key = "disk_info") {
                                    CloudDiskInfoCard(diskInfo = data.diskInfo)
                                }
                            }

                            // 多选操作栏（多选模式下显示在云空间信息卡片下方）
                            if (data.isMultiSelectMode) {
                                item(key = "multi_select_bar") {
                                    MultiSelectActionBar(
                                        selectionState = data.selectionState,
                                        selectedCount = data.selectedCount,
                                        onToggleSelectAll = {
                                            viewModel.onEvent(CloudPlaylistEvent.ToggleSelectAll)
                                        },
                                        onEdit = {
                                            viewModel.onEvent(CloudPlaylistEvent.EditSelected)
                                        },
                                        onDelete = {
                                            viewModel.onEvent(CloudPlaylistEvent.DeleteSelected)
                                        },
                                        onCancel = {
                                            viewModel.onEvent(CloudPlaylistEvent.ExitMultiSelectMode)
                                        }
                                    )
                                }
                            }

                            // 播单列表
                            if (!data.hasMoreData && data.displayList.isEmpty()) {
                                // 只有当数据加载完成且列表为空时才显示空数据视图
                                item(key = "empty") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .fillParentMaxHeight(0.6f),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        EmptyStateContent(message = "暂无播单数据")
                                    }
                                }
                            } else if (data.displayList.isNotEmpty()) {
                                items(
                                    items = data.displayList,
                                    key = { it.id }
                                ) { playlist ->
                                    CloudPlaylistItem(
                                        playlist = playlist,
                                        isMultiSelectMode = data.isMultiSelectMode,
                                        isSelected = data.selectedIds.contains(playlist.id),
                                        onLongClick = {
                                            if (!data.isMultiSelectMode) {
                                                viewModel.onEvent(
                                                    CloudPlaylistEvent.EnterMultiSelectMode(playlist.id)
                                                )
                                            }
                                        },
                                        onClick = {
                                            if (data.isMultiSelectMode) {
                                                viewModel.onEvent(
                                                    CloudPlaylistEvent.ToggleSelection(playlist.id)
                                                )
                                            } else {
                                                // 点击进入播单详情
                                                onNavigateToDetail(
                                                    playlist.id,
                                                    playlist.title,
                                                    playlist.cover
                                                )
                                            }
                                        }
                                    )
                                }
                            }

                            // 底部加载状态（多选模式下不显示加载状态）
                            if (!data.isMultiSelectMode) {
                                item(key = "load_state") {
                                    val loadState = when {
                                        data.isLoadingMore -> ListLoadState.Loading
                                        data.loadMoreError != null -> ListLoadState.Error
                                        !data.hasMoreData && data.playlists.isNotEmpty() -> ListLoadState.NoMore
                                        else -> ListLoadState.Idle
                                    }

                                    ListLoadStateFooter(
                                        state = loadState,
                                        errorMessage = data.loadMoreError ?: "",
                                        onRetry = { viewModel.onEvent(CloudPlaylistEvent.LoadMore) }
                                    )
                                }
                            }
                        }
                    }

                    // 创建播单对话框
                    if (data.createDialogState.isVisible) {
                        CreatePlaylistDialog(
                            dialogState = data.createDialogState,
                            onTitleChange = {
                                viewModel.onEvent(
                                    CloudPlaylistEvent.UpdateCreateTitle(
                                        it
                                    )
                                )
                            },
                            onIsOpenChange = {
                                viewModel.onEvent(
                                    CloudPlaylistEvent.UpdateCreateIsOpen(
                                        it
                                    )
                                )
                            },
                            onConfirm = { viewModel.onEvent(CloudPlaylistEvent.ConfirmCreatePlaylist) },
                            onDismiss = { viewModel.onEvent(CloudPlaylistEvent.HideCreateDialog) }
                        )
                    }

                    // 编辑播单对话框
                    if (data.editDialogState.isVisible) {
                        EditPlaylistDialog(
                            dialogState = data.editDialogState,
                            onTitleChange = {
                                viewModel.onEvent(
                                    CloudPlaylistEvent.UpdateEditTitle(it)
                                )
                            },
                            onIsOpenChange = {
                                viewModel.onEvent(
                                    CloudPlaylistEvent.UpdateEditIsOpen(it)
                                )
                            },
                            onConfirm = { viewModel.onEvent(CloudPlaylistEvent.ConfirmEditPlaylist) },
                            onDismiss = { viewModel.onEvent(CloudPlaylistEvent.HideEditDialog) }
                        )
                    }

                    // 删除确认对话框
                    if (data.deleteDialogState.isVisible) {
                        DeleteConfirmDialog(
                            dialogState = data.deleteDialogState,
                            onConfirm = { viewModel.onEvent(CloudPlaylistEvent.ConfirmDeletePlaylist) },
                            onDismiss = { viewModel.onEvent(CloudPlaylistEvent.HideDeleteDialog) }
                        )
                    }
                }
            }
        }

        // 悬浮按钮（多选模式下隐藏）
        AnimatedVisibility(
            visible = isFabVisible && !isMultiSelectMode && !isSearchActive,
            enter = slideInVertically(initialOffsetY = { it * 2 }),
            exit = slideOutVertically(targetOffsetY = { it * 2 }),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            ExtendedFloatingActionButton(
                onClick = { viewModel.onEvent(CloudPlaylistEvent.ShowCreateDialog) },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("新建播单") },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

/**
 * 创建播单对话框
 */
@Composable
private fun CreatePlaylistDialog(
    dialogState: CreatePlaylistDialogState,
    onTitleChange: (String) -> Unit,
    onIsOpenChange: (Boolean) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { /* 点击外部区域不关闭对话框 */ },
        properties = DialogProperties(
            dismissOnBackPress = !dialogState.isCreating,
            dismissOnClickOutside = false
        ),
        title = {
            Text(
                text = "创建云盘播单",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                // 播单名称输入框
                OutlinedTextField(
                    value = dialogState.title,
                    onValueChange = onTitleChange,
                    label = {
                        Row {
                            Text(
                                text = "*",
                                color = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("云盘播单名称")
                        }
                    },
                    placeholder = { Text("云盘播单") },
                    singleLine = true,
                    isError = dialogState.titleError != null,
                    supportingText = if (dialogState.titleError != null) {
                        { Text(dialogState.titleError, color = MaterialTheme.colorScheme.error) }
                    } else null,
                    enabled = !dialogState.isCreating,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 设置私密云盘复选框
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = !dialogState.isOpen,
                        onCheckedChange = { onIsOpenChange(!it) },
                        enabled = !dialogState.isCreating
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "设置私密云盘，仅自己可见",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Row {
                // 取消按钮
                TextButton(
                    onClick = onDismiss,
                    enabled = !dialogState.isCreating
                ) {
                    Text("取消")
                }

                Spacer(modifier = Modifier.width(8.dp))

                // 确认按钮
                TextButton(
                    onClick = onConfirm,
                    enabled = !dialogState.isCreating
                ) {
                    if (dialogState.isCreating) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Text("创建中...")
                        }
                    } else {
                        Text("确定")
                    }
                }
            }
        },
        dismissButton = null
    )
}

/**
 * 编辑播单对话框
 */
@Composable
private fun EditPlaylistDialog(
    dialogState: EditPlaylistDialogState,
    onTitleChange: (String) -> Unit,
    onIsOpenChange: (Boolean) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { /* 点击外部区域不关闭对话框 */ },
        properties = DialogProperties(
            dismissOnBackPress = !dialogState.isUpdating,
            dismissOnClickOutside = false
        ),
        title = {
            Text(
                text = "编辑云盘播单",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                // 播单名称输入框
                OutlinedTextField(
                    value = dialogState.title,
                    onValueChange = onTitleChange,
                    label = {
                        Row {
                            Text(
                                text = "*",
                                color = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("云盘播单名称")
                        }
                    },
                    placeholder = { Text("云盘播单") },
                    singleLine = true,
                    isError = dialogState.titleError != null,
                    supportingText = if (dialogState.titleError != null) {
                        { Text(dialogState.titleError, color = MaterialTheme.colorScheme.error) }
                    } else null,
                    enabled = !dialogState.isUpdating,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 设置私密云盘复选框
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = !dialogState.isOpen,
                        onCheckedChange = { onIsOpenChange(!it) },
                        enabled = !dialogState.isUpdating
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "设置私密云盘，仅自己可见",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Row {
                // 取消按钮
                TextButton(
                    onClick = onDismiss,
                    enabled = !dialogState.isUpdating
                ) {
                    Text("取消")
                }

                Spacer(modifier = Modifier.width(8.dp))

                // 确认按钮
                TextButton(
                    onClick = onConfirm,
                    enabled = !dialogState.isUpdating
                ) {
                    if (dialogState.isUpdating) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Text("保存中...")
                        }
                    } else {
                        Text("确定")
                    }
                }
            }
        },
        dismissButton = null
    )
}

/**
 * 删除确认对话框
 */
@Composable
private fun DeleteConfirmDialog(
    dialogState: DeleteConfirmDialogState,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { /* 点击外部区域不关闭对话框 */ },
        properties = DialogProperties(
            dismissOnBackPress = !dialogState.isDeleting,
            dismissOnClickOutside = false
        ),
        title = {
            Text(
                text = "删除云盘播单",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = "确认删除当前已选的云盘播单？",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Row {
                // 取消按钮
                TextButton(
                    onClick = onDismiss,
                    enabled = !dialogState.isDeleting
                ) {
                    Text("取消")
                }

                Spacer(modifier = Modifier.width(8.dp))

                // 确认按钮
                TextButton(
                    onClick = onConfirm,
                    enabled = !dialogState.isDeleting
                ) {
                    if (dialogState.isDeleting) {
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
                        Text("确定")
                    }
                }
            }
        },
        dismissButton = null
    )
}

/**
 * 多选操作栏
 */
@Composable
private fun MultiSelectActionBar(
    selectionState: SelectionState,
    selectedCount: Int,
    onToggleSelectAll: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // 左侧：全选 Checkbox + 已选数量
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                TriStateCheckbox(
                    state = when (selectionState) {
                        SelectionState.NONE -> ToggleableState.Off
                        SelectionState.PARTIAL -> ToggleableState.Indeterminate
                        SelectionState.ALL -> ToggleableState.On
                    },
                    onClick = onToggleSelectAll
                )
                Text(
                    text = if (selectedCount > 0) "已选 $selectedCount 项" else "全选",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            // 右侧：编辑、删除、取消按钮
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 编辑按钮（仅当选中1个时显示）
                if (selectedCount == 1) {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "编辑",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // 删除按钮
                IconButton(
                    onClick = onDelete,
                    enabled = selectedCount > 0
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "删除",
                        tint = if (selectedCount > 0) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.outline
                        }
                    )
                }

                // 取消按钮
                IconButton(onClick = onCancel) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "取消",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * 云空间信息卡片
 */
@Composable
private fun CloudDiskInfoCard(
    diskInfo: CloudDiskInfoResponse,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // 标题和空间信息
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "云空间",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${formatSize(diskInfo.usingSpace)} / ${formatSize(diskInfo.sizeLimit.toDouble())}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 进度条
            LinearProgressIndicator(
                progress = { diskInfo.percent.toFloat().coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                drawStopIndicator = {},
                strokeCap = StrokeCap.Round,
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 音频数量
            Text(
                text = "音频数量:${diskInfo.resourceNum}首",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * 云盘播单列表项
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CloudPlaylistItem(
    playlist: CloudPlaylist,
    isMultiSelectMode: Boolean,
    isSelected: Boolean,
    onLongClick: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 多选模式下显示 Checkbox
            if (isMultiSelectMode) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onClick() }
                )
                Spacer(modifier = Modifier.width(8.dp))
            }

            // 封面图（带私密标识）
            Box {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(playlist.cover)
                        .crossfade(true)
                        .build(),
                    contentDescription = playlist.title,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentScale = ContentScale.Crop
                )

                // 私密标识（isOpen = 1 表示私密）
                if (playlist.isOpen == 1) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(2.dp)
                            .size(18.dp)
                            .background(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                                shape = RoundedCornerShape(4.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "私密",
                            modifier = Modifier.size(12.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // 标题和信息
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = playlist.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "${playlist.resourceNum}首",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * 格式化空间大小
 */
@SuppressLint("DefaultLocale")
private fun formatSize(sizeMB: Double): String {
    return if (sizeMB >= 1024) {
        String.format("%.1fG", sizeMB / 1024)
    } else {
        String.format("%.1fM", sizeMB)
    }
}