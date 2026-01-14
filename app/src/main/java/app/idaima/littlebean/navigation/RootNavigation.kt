package app.idaima.littlebean.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay

import app.idaima.littlebean.data.AuthEvent
import app.idaima.littlebean.data.AuthEventManager
import app.idaima.littlebean.data.TokenManager
import app.idaima.littlebean.data.UserManager
import app.idaima.littlebean.ui.login.LoginScreen
import app.idaima.littlebean.ui.main.MainScreen
import app.idaima.littlebean.ui.playlistdetail.PlaylistDetailScreen
import app.idaima.littlebean.ui.playlistdetail.PlaylistSearchScreen
import app.idaima.littlebean.ui.selectaudio.SelectAudioScreen
import app.idaima.littlebean.ui.settings.AboutScreen
import app.idaima.littlebean.ui.splash.SplashScreen
import app.idaima.littlebean.ui.transfer.TransferTab
import app.idaima.littlebean.ui.webview.WebViewScreen
import kotlinx.coroutines.launch

/**
 * 动画时长（毫秒）
 */
private const val ANIMATION_DURATION_MS = 300

/**
 * 进入页面时的转场动画（右进左出）
 * - 新页面从右侧滑入
 * - 旧页面向左侧滑出
 */
private val enterTransitionSpec: ContentTransform
    get() = slideInHorizontally(
        initialOffsetX = { fullWidth -> fullWidth },
        animationSpec = tween(ANIMATION_DURATION_MS)
    ) togetherWith slideOutHorizontally(
        targetOffsetX = { fullWidth -> -fullWidth },
        animationSpec = tween(ANIMATION_DURATION_MS)
    )

/**
 * 返回页面时的转场动画（左进右出）
 * - 旧页面从左侧滑入
 * - 当前页面向右侧滑出
 */
private val popTransitionSpec: ContentTransform
    get() = slideInHorizontally(
        initialOffsetX = { fullWidth -> -fullWidth },
        animationSpec = tween(ANIMATION_DURATION_MS)
    ) togetherWith slideOutHorizontally(
        targetOffsetX = { fullWidth -> fullWidth },
        animationSpec = tween(ANIMATION_DURATION_MS)
    )

/**
 * RootNavKey 列表的 Saver
 * 用于在配置变化时保存和恢复导航栈状态
 */
private val RootNavKeySaver: Saver<SnapshotStateList<RootNavKey>, List<List<String>>> = Saver(
    save = { list ->
        list.map { key ->
            when (key) {
                is RootNavKey.Splash -> listOf("Splash")
                is RootNavKey.Login -> listOf("Login")
                is RootNavKey.Main -> listOf("Main")
                is RootNavKey.WebView -> listOf("WebView", key.title, key.url)
                is RootNavKey.PlaylistDetail -> listOf(
                    "PlaylistDetail",
                    key.id.toString(),
                    key.title,
                    key.cover
                )

                is RootNavKey.PlaylistSearch -> listOf(
                    "PlaylistSearch",
                    key.playlistId.toString(),
                    key.playlistTitle
                )

                is RootNavKey.SelectAudio -> listOf(
                    "SelectAudio",
                    key.playlistId.toString(),
                    key.playlistName,
                    key.playlistResourceNum.toString()
                )

                is RootNavKey.About -> listOf("About")
            }
        }
    },
    restore = { savedList ->
        savedList.mapNotNull { parts ->
            when (parts.firstOrNull()) {
                "Splash" -> RootNavKey.Splash
                "Login" -> RootNavKey.Login
                "Main" -> RootNavKey.Main
                "WebView" -> if (parts.size >= 3) {
                    RootNavKey.WebView(title = parts[1], url = parts[2])
                } else null

                "PlaylistDetail" -> if (parts.size >= 4) {
                    RootNavKey.PlaylistDetail(
                        id = parts[1].toLongOrNull() ?: 0,
                        title = parts[2],
                        cover = parts[3]
                    )
                } else null

                "PlaylistSearch" -> if (parts.size >= 3) {
                    RootNavKey.PlaylistSearch(
                        playlistId = parts[1].toLongOrNull() ?: 0,
                        playlistTitle = parts[2]
                    )
                } else null

                "SelectAudio" -> if (parts.size >= 4) {
                    RootNavKey.SelectAudio(
                        playlistId = parts[1].toLongOrNull() ?: 0,
                        playlistName = parts[2],
                        playlistResourceNum = parts[3].toIntOrNull() ?: 0
                    )
                } else null

                "About" -> RootNavKey.About

                else -> null
            }
        }.toMutableStateList()
    }
)

/**
 * 应用根导航
 * 管理 Splash → Login/Main 的导航逻辑
 */
@Composable
fun RootNavigation(
    tokenManager: TokenManager,
    userManager: UserManager,
    tabNavigationManager: TabNavigationManager,
    authEventManager: AuthEventManager
) {
    // 使用 rememberSaveable 保存导航栈状态，在配置变化（如暗黑模式切换）后能够恢复
    val backStack = rememberSaveable(saver = RootNavKeySaver) {
        mutableStateListOf(RootNavKey.Splash)
    }
    val scope = rememberCoroutineScope()

    // 用于强制重建 MainScreen 的 key，登录成功后增加此值以重建页面
    var mainScreenKey by rememberSaveable { mutableIntStateOf(0) }

    // 监听认证事件，处理 Token 过期跳转登录页 和 登录成功刷新页面
    LaunchedEffect(Unit) {
        authEventManager.authEvents.collect { event ->
            when (event) {
                is AuthEvent.TokenExpired -> {
                    // 关闭所有页面并打开登录页
                    backStack.clear()
                    backStack.add(RootNavKey.Login)
                }

                is AuthEvent.LoginSuccess -> {
                    // 登录成功后，增加 key 值以强制重新创建 MainScreen
                    // 这会导致 MainScreen 及其子组件的 ViewModel 全部重新创建
                    mainScreenKey++
                }
            }
        }
    }

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        transitionSpec = { enterTransitionSpec },
        popTransitionSpec = { popTransitionSpec },
        predictivePopTransitionSpec = { popTransitionSpec },
        entryProvider = { key ->
            when (key) {
                is RootNavKey.Splash -> NavEntry(key) {
                    SplashScreen(
                        onNavigateToLogin = {
                            backStack.clear()
                            backStack.add(RootNavKey.Login)
                        },
                        onNavigateToMain = {
                            backStack.clear()
                            backStack.add(RootNavKey.Main)
                        }
                    )
                }

                is RootNavKey.Login -> NavEntry(key) {
                    LoginScreen(
                        onLoginSuccess = {
                            backStack.clear()
                            backStack.add(RootNavKey.Main)
                        },
                        onNavigateToWebView = { title, url ->
                            backStack.add(RootNavKey.WebView(title, url))
                        }
                    )
                }

                is RootNavKey.Main -> NavEntry(key) {
                    // 使用 key() 包裹 MainScreen，当 mainScreenKey 变化时强制重建
                    // 这确保了登录成功后所有 ViewModel 都会被重新创建
                    key(mainScreenKey) {
                        MainScreen(
                            tabNavigationManager = tabNavigationManager,
                            onLogout = {
                                // 清除本地 token 和用户信息缓存数据
                                scope.launch {
                                    tokenManager.clearToken()
                                    userManager.clearUserInfo()
                                }
                                // 导航到登录页面
                                backStack.clear()
                                backStack.add(RootNavKey.Login)
                            },
                            onNavigateToPlaylistDetail = { id, title, cover ->
                                backStack.add(RootNavKey.PlaylistDetail(id, title, cover))
                            },
                            onNavigateToWebView = { title, url ->
                                backStack.add(RootNavKey.WebView(title, url))
                            },
                            onNavigateToAbout = {
                                backStack.add(RootNavKey.About)
                            }
                        )
                    }
                }

                is RootNavKey.WebView -> NavEntry(key) {
                    WebViewScreen(
                        title = key.title,
                        url = key.url,
                        onBack = {
                            backStack.removeLastOrNull()
                        }
                    )
                }

                is RootNavKey.PlaylistDetail -> NavEntry(key) {
                    PlaylistDetailScreen(
                        playlistId = key.id,
                        playlistTitle = key.title,
                        playlistCover = key.cover,
                        onBack = {
                            backStack.removeLastOrNull()
                        },
                        onNavigateToTransfer = {
                            // 先请求切换到 Transfer Tab（在返回前设置，确保 MainScreen 能收到）
                            tabNavigationManager.requestSwitchToTab(MainTabKey.Transfer)
                            // 然后返回到 Main 页面
                            while (backStack.size > 1) {
                                backStack.removeLastOrNull()
                            }
                            // 如果栈顶不是 Main，确保添加 Main
                            if (backStack.lastOrNull() !is RootNavKey.Main) {
                                backStack.clear()
                                backStack.add(RootNavKey.Main)
                            }
                        },
                        onNavigateToSelectAudio = { playlistId, playlistName, resourceNum ->
                            backStack.add(
                                RootNavKey.SelectAudio(
                                    playlistId = playlistId,
                                    playlistName = playlistName,
                                    playlistResourceNum = resourceNum
                                )
                            )
                        }
                    )
                }

                is RootNavKey.PlaylistSearch -> NavEntry(key) {
                    PlaylistSearchScreen(
                        playlistId = key.playlistId,
                        playlistTitle = key.playlistTitle,
                        onBack = {
                            backStack.removeLastOrNull()
                        }
                    )
                }

                is RootNavKey.SelectAudio -> NavEntry(key) {
                    SelectAudioScreen(
                        playlistId = key.playlistId,
                        playlistName = key.playlistName,
                        playlistResourceNum = key.playlistResourceNum,
                        onBack = {
                            backStack.removeLastOrNull()
                        },
                        onNavigateToTransfer = {
                            // 请求切换到 Transfer Tab 的上传子标签
                            tabNavigationManager.requestSwitchToTransferTab(TransferTab.UPLOAD)
                            // 返回到 Main 页面
                            while (backStack.size > 1) {
                                backStack.removeLastOrNull()
                            }
                            if (backStack.lastOrNull() !is RootNavKey.Main) {
                                backStack.clear()
                                backStack.add(RootNavKey.Main)
                            }
                        }
                    )
                }

                is RootNavKey.About -> NavEntry(key) {
                    AboutScreen(
                        onBack = {
                            backStack.removeLastOrNull()
                        },
                        onNavigateToWebView = { title, url ->
                            backStack.add(RootNavKey.WebView(title, url))
                        }
                    )
                }
            }
        }
    )
}