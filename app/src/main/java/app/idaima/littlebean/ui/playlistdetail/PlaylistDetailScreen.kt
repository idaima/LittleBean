package app.idaima.littlebean.ui.playlistdetail

import android.annotation.SuppressLint
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import app.idaima.littlebean.mvi.UiState
import app.idaima.littlebean.network.dto.PlaylistResource
import app.idaima.littlebean.ui.component.EmptyStateContent
import app.idaima.littlebean.ui.component.ErrorStateContent
import app.idaima.littlebean.ui.component.LoadingStateContent
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

/**
 * 播单详情页面
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailScreen(
    playlistId: Long,
    playlistTitle: String,
    playlistCover: String,
    onBack: () -> Unit = {},
    onNavigateToTransfer: () -> Unit = {},
    onNavigateToSelectAudio: (playlistId: Long, playlistName: String, resourceNum: Int) -> Unit = { _, _, _ -> }
) {
    val viewModel = hiltViewModel<PlaylistDetailViewModel>()
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackBarHostState = remember { SnackbarHostState() }
    val density = LocalDensity.current

    val listState = rememberLazyListState()

    var isFabVisible by remember { mutableStateOf(true) }

    val headerHeight = 220.dp
    val toolbarHeight = 64.dp

    val headerHeightPx = with(density) { headerHeight.toPx() }
    val toolbarHeightPx = with(density) { toolbarHeight.toPx() }

    val scrollOffset by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex == 0) {
                listState.firstVisibleItemScrollOffset.toFloat()
            } else {
                headerHeightPx + 100f
            }
        }
    }

    val backgroundTranslationY by remember {
        derivedStateOf { -scrollOffset * 0.5f }
    }

    val toolbarAlpha by remember {
        derivedStateOf {
            (scrollOffset / (headerHeightPx - toolbarHeightPx)).coerceIn(0f, 1f)
        }
    }

    val titleAlpha by animateFloatAsState(
        targetValue = if (toolbarAlpha > 0.8f) 1f else 0f,
        animationSpec = tween(durationMillis = 150),
        label = "title_alpha"
    )

    val isScrolling by remember {
        derivedStateOf { listState.isScrollInProgress }
    }

    LaunchedEffect(isScrolling) {
        if (isScrolling) {
            isFabVisible = false
        } else {
            delay(300)
            isFabVisible = true
        }
    }

    LaunchedEffect(playlistId, playlistTitle) {
        viewModel.initialize(playlistId, playlistTitle)
    }

    LaunchedEffect(Unit) {
        viewModel.effect.collectLatest { effect ->
            when (effect) {
                is PlaylistDetailEffect.ShowToast -> {
                    Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                }

                is PlaylistDetailEffect.NavigateBack -> {
                    onBack()
                }

                is PlaylistDetailEffect.ShowDownloadStartedSnackBar -> {
                    val result = snackBarHostState.showSnackbar(
                        message = effect.message,
                        actionLabel = "去查看",
                        withDismissAction = false
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        onNavigateToTransfer()
                    }
                }
            }
        }
    }


    val currentSortType = (uiState as? UiState.Success)?.data?.sortType
    val currentIsDescending = (uiState as? UiState.Success)?.data?.isDescending
    LaunchedEffect(currentSortType, currentIsDescending) {
        if ((uiState as? UiState.Success)?.data?.resources?.isNotEmpty() == true) {
            listState.animateScrollToItem(0)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        when (val state = uiState) {
            is UiState.Initial, is UiState.Loading -> {
                LoadingStateContent()
            }

            is UiState.Error -> {
                ErrorStateContent(
                    message = state.message,
                    onRetry = { viewModel.onEvent(PlaylistDetailEvent.Refresh) }
                )
            }

            is UiState.Empty -> {
                EmptyStateContent(message = "暂无音频数据")
            }

            is UiState.Success -> {
                val data = state.data
                val refreshState = rememberPullToRefreshState()

                // 根据搜索状态过滤显示的资源列表
                val displayResources = if (data.isSearchExpanded && data.searchQuery.isNotEmpty()) {
                    data.resources.filter { resource ->
                        resource.resourceName.contains(data.searchQuery, ignoreCase = true)
                    }
                } else {
                    data.resources
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(headerHeight)
                        .graphicsLayer {
                            translationY = backgroundTranslationY
                        }
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                )
                            )
                        )
                )

                PullToRefreshBox(
                    isRefreshing = data.isRefreshing,
                    onRefresh = { viewModel.onEvent(PlaylistDetailEvent.Refresh) },
                    state = refreshState,
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding()
                            .background(MaterialTheme.colorScheme.surface)
                    ) {

                        item(key = "header") {
                            if (data.isSearchExpanded) {
                                Spacer(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .statusBarsPadding()
                                        .height(toolbarHeight)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(headerHeight)
                                        .statusBarsPadding()
                                        .padding(top = toolbarHeight)
                                ) {
                                    PlaylistInfoCard(
                                        title = data.playlistTitle,
                                        playlistCover = playlistCover,
                                        userName = data.userName,
                                        resourceNum = data.resourceNum,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp)
                                    )
                                }
                            }
                        }

                        if (data.multiSelectState.isMultiSelectMode) {
                            item(key = "multi_select_bar") {
                                MultiSelectActionBar(
                                    selectAllState = data.multiSelectState.getSelectAllState(
                                        displayResources.size
                                    ),
                                    selectedCount = data.multiSelectState.selectedIds.size,
                                    onSelectAllClick = {
                                        viewModel.onEvent(PlaylistDetailEvent.ToggleSelectAll)
                                    },
                                    onDownloadClick = {
                                        viewModel.onEvent(PlaylistDetailEvent.DownloadSelectedResources)
                                    },
                                    onDeleteClick = {
                                        viewModel.onEvent(PlaylistDetailEvent.ShowDeleteResourcesDialog)
                                    },
                                    onCancelClick = {
                                        viewModel.onEvent(PlaylistDetailEvent.ExitMultiSelectMode)
                                    },
                                    modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                                )
                            }
                        }

                        if (data.isSearchExpanded && data.searchQuery.isNotEmpty()) {
                            item(key = "search_result_hint") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.surface)
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "搜索 \"${data.searchQuery}\" 找到 ${displayResources.size} 个结果",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (data.isInitialLoaded && displayResources.isEmpty()) {
                            item(key = "empty") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(300.dp)
                                        .background(MaterialTheme.colorScheme.surface),
                                    contentAlignment = Alignment.Center
                                ) {
                                    EmptyStateContent(
                                        message = if (data.isSearchExpanded && data.searchQuery.isNotEmpty()) {
                                            "未找到匹配的音频"
                                        } else {
                                            "暂无音频数据"
                                        }
                                    )
                                }
                            }
                        } else if (displayResources.isNotEmpty()) {
                            items(
                                items = displayResources,
                                key = { it.resourceId }
                            ) { resource ->
                                AudioListItem(
                                    resource = resource,
                                    modifier = Modifier
                                        .background(MaterialTheme.colorScheme.surface)
                                        .padding(horizontal = 16.dp),
                                    isMultiSelectMode = data.multiSelectState.isMultiSelectMode,
                                    isSelected = data.multiSelectState.selectedIds.contains(resource.resourceId),
                                    onLongClick = {
                                        viewModel.onEvent(
                                            PlaylistDetailEvent.EnterMultiSelectMode(
                                                resource.resourceId
                                            )
                                        )
                                    },
                                    onClick = {
                                        if (data.multiSelectState.isMultiSelectMode) {
                                            viewModel.onEvent(
                                                PlaylistDetailEvent.ToggleResourceSelection(
                                                    resource.resourceId
                                                )
                                            )
                                        }
                                    },
                                    onDownloadClick = {
                                        viewModel.onEvent(
                                            PlaylistDetailEvent.DownloadResource(
                                                resource
                                            )
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                PlaylistTopBar(
                    title = data.playlistTitle,
                    alpha = toolbarAlpha,
                    titleAlpha = titleAlpha,
                    isSearchExpanded = data.isSearchExpanded,
                    searchQuery = data.searchQuery,
                    isMenuVisible = data.isMenuVisible,
                    isSortMenuVisible = data.isSortMenuVisible,
                    sortType = data.sortType,
                    isDescending = data.isDescending,
                    onBack = onBack,
                    onSearchClick = {
                        viewModel.onEvent(PlaylistDetailEvent.ToggleSearchExpanded(true))
                    },
                    onSearchQueryChange = { query ->
                        viewModel.onEvent(PlaylistDetailEvent.Search(query))
                    },
                    onCloseSearch = {
                        viewModel.onEvent(PlaylistDetailEvent.ClearSearch)
                        viewModel.onEvent(PlaylistDetailEvent.ToggleSearchExpanded(false))
                    },
                    onMenuClick = { viewModel.onEvent(PlaylistDetailEvent.ToggleMenu(!data.isMenuVisible)) },
                    onMenuDismiss = { viewModel.onEvent(PlaylistDetailEvent.ToggleMenu(false)) },
                    onSortClick = {
                        viewModel.onEvent(PlaylistDetailEvent.ToggleMenu(false))
                        viewModel.onEvent(PlaylistDetailEvent.ToggleSortMenu(!data.isSortMenuVisible))
                    },
                    onSortDismiss = { viewModel.onEvent(PlaylistDetailEvent.ToggleSortMenu(false)) },
                    onSortTypeChange = { viewModel.onEvent(PlaylistDetailEvent.ChangeSortType(it)) },
                    onDescendingChange = { viewModel.onEvent(PlaylistDetailEvent.ToggleDescending(it)) },
                    onDeleteClick = { viewModel.onEvent(PlaylistDetailEvent.ShowDeleteDialog) }
                )

                if (data.deleteDialogState.isVisible) {
                    DeletePlaylistDialog(
                        isDeleting = data.deleteDialogState.isDeleting,
                        onConfirm = { viewModel.onEvent(PlaylistDetailEvent.ConfirmDeletePlaylist) },
                        onDismiss = { viewModel.onEvent(PlaylistDetailEvent.HideDeleteDialog) }
                    )
                }

                if (data.deleteResourcesDialogState.isVisible) {
                    DeleteResourcesDialog(
                        selectedCount = data.multiSelectState.selectedIds.size,
                        isDeleting = data.deleteResourcesDialogState.isDeleting,
                        onConfirm = { viewModel.onEvent(PlaylistDetailEvent.ConfirmDeleteResources) },
                        onDismiss = { viewModel.onEvent(PlaylistDetailEvent.HideDeleteResourcesDialog) }
                    )
                }
            }
        }

        val isMultiSelectMode =
            (uiState as? UiState.Success)?.data?.multiSelectState?.isMultiSelectMode == true
        val isSearchExpanded = (uiState as? UiState.Success)?.data?.isSearchExpanded == true
        AnimatedVisibility(
            visible = isFabVisible && !isMultiSelectMode && !isSearchExpanded && uiState is UiState.Success,
            enter = slideInVertically(initialOffsetY = { it * 2 }),
            exit = slideOutVertically(targetOffsetY = { it * 2 }),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(16.dp)
        ) {
            val currentData = (uiState as? UiState.Success)?.data
            ExtendedFloatingActionButton(
                onClick = {
                    currentData?.let { data ->
                        onNavigateToSelectAudio(
                            playlistId,
                            data.playlistTitle,
                            data.resourceNum
                        )
                    }
                },
                icon = {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null
                    )
                },
                text = { Text("上传音频") },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }

        SnackbarHost(
            hostState = snackBarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
        )
    }
}

/**
 * 播单顶部工具栏（支持搜索模式）
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaylistTopBar(
    title: String,
    alpha: Float,
    titleAlpha: Float,
    isSearchExpanded: Boolean,
    searchQuery: String,
    isMenuVisible: Boolean,
    isSortMenuVisible: Boolean,
    sortType: SortType,
    isDescending: Boolean,
    onBack: () -> Unit,
    onSearchClick: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onCloseSearch: () -> Unit,
    onMenuClick: () -> Unit,
    onMenuDismiss: () -> Unit,
    onSortClick: () -> Unit,
    onSortDismiss: () -> Unit,
    onSortTypeChange: (SortType) -> Unit,
    onDescendingChange: (Boolean) -> Unit,
    onDeleteClick: () -> Unit
) {
    val containerColor = MaterialTheme.colorScheme.surface.copy(
        alpha = if (isSearchExpanded) 1f else alpha
    )

    TopAppBar(
        title = {
            AnimatedContent(
                targetState = isSearchExpanded,
                transitionSpec = {
                    fadeIn(animationSpec = tween(200)) togetherWith fadeOut(
                        animationSpec = tween(
                            200
                        )
                    )
                },
                label = "search_transition"
            ) { expanded ->
                if (expanded) {
                    // 搜索模式：显示搜索输入框
                    SearchTextField(
                        query = searchQuery,
                        onQueryChange = onSearchQueryChange,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    // 普通模式：显示标题
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = titleAlpha)
                    )
                }
            }
        },
        navigationIcon = {
            IconButton(
                onClick = {
                    if (isSearchExpanded) {
                        onCloseSearch()
                    } else {
                        onBack()
                    }
                }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = if (isSearchExpanded) "关闭搜索" else "返回"
                )
            }
        },
        actions = {
            if (isSearchExpanded) {
                // 搜索模式：始终显示清除/关闭按钮
                IconButton(
                    onClick = {
                        if (searchQuery.isNotEmpty()) {
                            onSearchQueryChange("")
                        } else {
                            onCloseSearch()
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = if (searchQuery.isNotEmpty()) "清除" else "关闭"
                    )
                }
            } else {
                // 普通模式：显示搜索和菜单按钮
                IconButton(onClick = onSearchClick) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "搜索"
                    )
                }

                Box {
                    IconButton(onClick = onMenuClick) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "更多"
                        )
                    }

                    // 主菜单弹窗
                    DropdownMenu(
                        expanded = isMenuVisible && !isSortMenuVisible,
                        onDismissRequest = onMenuDismiss,
                        offset = DpOffset(x = (-16).dp, y = 0.dp)
                    ) {
                        DropdownMenuItem(
                            text = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("排序")
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            },
                            onClick = onSortClick
                        )

                        DropdownMenuItem(
                            text = {
                                Text("删除", color = MaterialTheme.colorScheme.error)
                            },
                            onClick = onDeleteClick
                        )
                    }

                    // 排序子菜单弹窗
                    DropdownMenu(
                        expanded = isSortMenuVisible,
                        onDismissRequest = onSortDismiss,
                        offset = DpOffset(x = (-16).dp, y = 0.dp)
                    ) {
                        DropdownMenuItem(
                            text = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("音频名称")
                                    if (sortType == SortType.NAME) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            },
                            onClick = {
                                onSortTypeChange(SortType.NAME)
                                onSortDismiss()
                            }
                        )

                        DropdownMenuItem(
                            text = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("上传时间")
                                    if (sortType == SortType.UPLOAD_TIME) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            },
                            onClick = {
                                onSortTypeChange(SortType.UPLOAD_TIME)
                                onSortDismiss()
                            }
                        )

                        DropdownMenuItem(
                            text = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("倒序")
                                    Checkbox(
                                        checked = isDescending,
                                        onCheckedChange = null
                                    )
                                }
                            },
                            onClick = { onDescendingChange(!isDescending) }
                        )
                    }
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = containerColor,
            scrolledContainerColor = containerColor
        )
    )
}

/**
 * 搜索输入框
 */
@Composable
private fun SearchTextField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    // 自动获取焦点
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )

            Spacer(modifier = Modifier.width(8.dp))

            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester),
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                singleLine = true,
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        keyboardController?.hide()
                    }
                ),
                decorationBox = { innerTextField ->
                    Box {
                        if (query.isEmpty()) {
                            Text(
                                text = "搜索音频...",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        innerTextField()
                    }
                }
            )
        }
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
    onDownloadClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onCancelClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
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
                onClick = onDownloadClick,
                enabled = selectedCount > 0
            ) {
                Icon(
                    imageVector = Icons.Default.Download,
                    contentDescription = "下载",
                    tint = if (selectedCount > 0) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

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
 * 播单信息卡片
 */
@Composable
private fun PlaylistInfoCard(
    title: String,
    playlistCover: String,
    userName: String,
    resourceNum: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Card(
            modifier = Modifier.size(100.dp),
            shape = RoundedCornerShape(12.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(playlistCover)
                    .crossfade(true)
                    .build(),
                contentDescription = title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "U",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = userName.ifEmpty { "未知用户" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "共 $resourceNum 首",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * 音频列表项
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AudioListItem(
    resource: PlaylistResource,
    modifier: Modifier = Modifier,
    isMultiSelectMode: Boolean = false,
    isSelected: Boolean = false,
    onLongClick: () -> Unit = {},
    onClick: () -> Unit = {},
    onDownloadClick: () -> Unit = {}
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isMultiSelectMode) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onClick() },
                    modifier = Modifier.padding(end = 8.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                                MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    modifier = Modifier.size(26.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = resource.resourceName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = formatFileSize(resource.resourceSize),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = "•",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = formatUploadTime(resource.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = "•",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    AudioStatusTag(isValid = resource.ossCheck == 0)
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (!isMultiSelectMode) {
                IconButton(
                    onClick = onDownloadClick,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = "下载",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

/**
 * 音频状态标签
 */
@Composable
private fun AudioStatusTag(
    isValid: Boolean,
    modifier: Modifier = Modifier
) {
    val backgroundColor = if (isValid) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.errorContainer
    }
    val textColor = if (isValid) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onErrorContainer
    }
    val statusText = if (isValid) "有效" else "失效"

    Box(
        modifier = modifier
            .background(
                color = backgroundColor,
                shape = RoundedCornerShape(4.dp)
            )
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = statusText,
            style = MaterialTheme.typography.labelSmall,
            color = textColor
        )
    }
}

/**
 * 格式化文件大小
 */
@SuppressLint("DefaultLocale")
private fun formatFileSize(sizeMB: Double): String {
    return if (sizeMB >= 1.0) {
        String.format("%.1fMB", sizeMB)
    } else {
        String.format("%.0fKB", sizeMB * 1024)
    }
}

/**
 * 格式化上传时间
 */
private fun formatUploadTime(dateTime: String): String {
    return dateTime.take(10)
}

/**
 * 删除播单对话框
 */
@Composable
private fun DeletePlaylistDialog(
    isDeleting: Boolean,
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
                text = "删除云盘播单",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = "确认删除当前云盘播单？删除后不可恢复。",
                style = MaterialTheme.typography.bodyMedium
            )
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
                        Text("确定")
                    }
                }
            }
        },
        dismissButton = null
    )
}

/**
 * 删除资源对话框
 */
@Composable
private fun DeleteResourcesDialog(
    selectedCount: Int,
    isDeleting: Boolean,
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
                text = "删除音频",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = "确认删除已选的 $selectedCount 个音频？删除后不可恢复。",
                style = MaterialTheme.typography.bodyMedium
            )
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
                        Text("确定", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        dismissButton = null
    )
}