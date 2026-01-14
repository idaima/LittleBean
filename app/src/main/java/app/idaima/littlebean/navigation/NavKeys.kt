package app.idaima.littlebean.navigation

/**
 * 应用根导航 Key
 * 用于 Splash、Login、Main 之间的导航
 */
sealed class RootNavKey {
    /**
     * 闪屏页面
     */
    data object Splash : RootNavKey()

    /**
     * 登录页面
     */
    data object Login : RootNavKey()

    /**
     * 主页面
     */
    data object Main : RootNavKey()

    /**
     * WebView 页面
     * @param title 页面标题
     * @param url 网页地址
     */
    data class WebView(val title: String, val url: String) : RootNavKey()

    /**
     * 播单详情页面
     * @param id 播单ID
     * @param title 播单标题
     */
    data class PlaylistDetail(val id: Long, val title: String, val cover: String) : RootNavKey()

    /**
     * 播单音频搜索页面
     * @param playlistId 播单ID
     * @param playlistTitle 播单标题
     */
    data class PlaylistSearch(val playlistId: Long, val playlistTitle: String) : RootNavKey()

    /**
     * 选择音频页面
     * @param playlistId 播单ID
     * @param playlistName 播单名称
     * @param playlistResourceNum 播单当前资源数量
     */
    data class SelectAudio(
        val playlistId: Long,
        val playlistName: String,
        val playlistResourceNum: Int
    ) : RootNavKey()

    /**
     * 关于页面
     */
    data object About : RootNavKey()
}

/**
 * 主页底部 Tab 导航 Key
 * 使用 sealed class 定义类型安全的导航目标
 */
sealed class MainTabKey {
    /**
     * 云盘播单页面
     */
    data object CloudPlaylist : MainTabKey()

    /**
     * 传输页面
     */
    data object Transfer : MainTabKey()

    /**
     * 设置页面
     */
    data object Settings : MainTabKey()
}