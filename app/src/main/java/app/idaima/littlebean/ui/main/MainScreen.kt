package app.idaima.littlebean.ui.main

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import app.idaima.littlebean.navigation.MainTabKey
import app.idaima.littlebean.navigation.TabNavigationManager
import app.idaima.littlebean.ui.cloudplaylist.CloudPlaylistScreen
import app.idaima.littlebean.ui.settings.SettingsScreen
import app.idaima.littlebean.ui.transfer.TransferScreen

/**
 * 动画时长（毫秒）
 */
private const val ANIMATION_DURATION_MS = 300

/**
 * Tab 切换时的进入动画（右进左出）
 * - 新 Tab 从右侧滑入
 * - 旧 Tab 向左侧滑出
 */
private val tabEnterTransitionSpec: ContentTransform
    get() = slideInHorizontally(
        initialOffsetX = { fullWidth -> fullWidth },
        animationSpec = tween(ANIMATION_DURATION_MS)
    ) togetherWith slideOutHorizontally(
        targetOffsetX = { fullWidth -> -fullWidth },
        animationSpec = tween(ANIMATION_DURATION_MS)
    )

/**
 * Tab 返回时的动画（左进右出）
 * - 旧 Tab 从左侧滑入
 * - 当前 Tab 向右侧滑出
 */
private val tabPopTransitionSpec: ContentTransform
    get() = slideInHorizontally(
        initialOffsetX = { fullWidth -> -fullWidth },
        animationSpec = tween(ANIMATION_DURATION_MS)
    ) togetherWith slideOutHorizontally(
        targetOffsetX = { fullWidth -> fullWidth },
        animationSpec = tween(ANIMATION_DURATION_MS)
    )

/**
 * MainTabKey 列表的 Saver
 * 用于在配置变化时保存和恢复 Tab 状态
 */
private val MainTabKeySaver: Saver<SnapshotStateList<MainTabKey>, List<String>> = Saver(
    save = { list ->
        list.map { key ->
            when (key) {
                is MainTabKey.CloudPlaylist -> "CloudPlaylist"
                is MainTabKey.Transfer -> "Transfer"
                is MainTabKey.Settings -> "Settings"
            }
        }
    },
    restore = { savedList ->
        savedList.mapNotNull { name ->
            when (name) {
                "CloudPlaylist" -> MainTabKey.CloudPlaylist
                "Transfer" -> MainTabKey.Transfer
                "Settings" -> MainTabKey.Settings
                else -> null
            }
        }.toMutableStateList()
    }
)

/**
 * 主页面
 */
@Composable
fun MainScreen(
    tabNavigationManager: TabNavigationManager,
    onLogout: () -> Unit = {},
    onNavigateToPlaylistDetail: (Long, String, String) -> Unit = { _, _, _ -> },
    onNavigateToWebView: (String, String) -> Unit = { _, _ -> },
    onNavigateToAbout: () -> Unit = {}
) {
    // 创建 back stack，使用 rememberSaveable 保持状态，默认显示云盘播单页面
    val backStack = rememberSaveable(saver = MainTabKeySaver) {
        mutableStateListOf<MainTabKey>(MainTabKey.CloudPlaylist)
    }

    // 当前选中的 Tab
    val currentTab = backStack.lastOrNull() ?: MainTabKey.CloudPlaylist

    // 监听待处理的 Tab 切换请求
    val pendingTabSwitch by tabNavigationManager.pendingTabSwitch.collectAsState()

    // 处理 Tab 切换请求
    LaunchedEffect(pendingTabSwitch) {
        pendingTabSwitch?.let { targetTab ->
            backStack.clear()
            backStack.add(targetTab)
            // 消费请求
            tabNavigationManager.consumeTabSwitchRequest()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            MainBottomBar(
                currentTab = currentTab,
                onTabSelected = { selectedTab ->
                    backStack.clear()
                    backStack.add(selectedTab)
                }
            )
        }
    ) { innerPadding ->
        NavDisplay(
            backStack = backStack,
            onBack = { backStack.removeLastOrNull() },
            modifier = Modifier.padding(innerPadding),
            transitionSpec = { tabEnterTransitionSpec },
            popTransitionSpec = { tabPopTransitionSpec },
            predictivePopTransitionSpec = { tabPopTransitionSpec },
            entryProvider = { key ->
                when (key) {
                    is MainTabKey.CloudPlaylist -> NavEntry(key) {
                        CloudPlaylistScreen(
                            onNavigateToDetail = { id, title, cover ->
                                onNavigateToPlaylistDetail(id, title, cover)
                            }
                        )
                    }

                    is MainTabKey.Transfer -> NavEntry(key) {
                        TransferScreen()
                    }

                    is MainTabKey.Settings -> NavEntry(key) {
                        SettingsScreen(
                            onNavigateToWebView = onNavigateToWebView,
                            onNavigateToAbout = onNavigateToAbout,
                            onLogout = onLogout
                        )
                    }
                }
            }
        )
    }
}

/**
 * 底部导航栏
 */
@Composable
private fun MainBottomBar(
    currentTab: MainTabKey,
    onTabSelected: (MainTabKey) -> Unit
) {
    NavigationBar {
        NavigationBarItem(
            icon = { Icon(Icons.Default.Home, contentDescription = "云盘播单") },
            label = { Text("云盘播单") },
            selected = currentTab is MainTabKey.CloudPlaylist,
            onClick = { onTabSelected(MainTabKey.CloudPlaylist) }
        )
        NavigationBarItem(
            icon = { Icon(Icons.Default.Sync, contentDescription = "传输") },
            label = { Text("传输") },
            selected = currentTab is MainTabKey.Transfer,
            onClick = { onTabSelected(MainTabKey.Transfer) }
        )
        NavigationBarItem(
            icon = { Icon(Icons.Default.Settings, contentDescription = "设置") },
            label = { Text("设置") },
            selected = currentTab is MainTabKey.Settings,
            onClick = { onTabSelected(MainTabKey.Settings) }
        )
    }
}
