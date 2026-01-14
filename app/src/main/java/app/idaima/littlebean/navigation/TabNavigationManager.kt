package app.idaima.littlebean.navigation

import app.idaima.littlebean.ui.transfer.TransferTab
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Tab 导航事件管理器
 * 用于跨页面传递 Tab 切换请求，避免通过导航参数传递导致的状态问题
 */
@Singleton
class TabNavigationManager @Inject constructor() {

    /**
     * 待处理的 Tab 切换请求
     * null 表示没有待处理的请求
     */
    private val _pendingTabSwitch = MutableStateFlow<MainTabKey?>(null)
    val pendingTabSwitch: StateFlow<MainTabKey?> = _pendingTabSwitch.asStateFlow()

    /**
     * 请求的传输页面初始子标签
     * 当跳转到传输页面时，用于指定默认选中的子标签（下载/上传）
     */
    private val _requestedTransferTab = MutableStateFlow<TransferTab?>(null)
    val requestedTransferTab: StateFlow<TransferTab?> = _requestedTransferTab.asStateFlow()

    /**
     * 请求切换到指定 Tab
     * MainScreen 会在下次 recomposition 时检测到这个请求并执行切换
     */
    fun requestSwitchToTab(tab: MainTabKey) {
        _pendingTabSwitch.value = tab
    }

    /**
     * 请求切换到传输 Tab 并指定子标签
     */
    fun requestSwitchToTransferTab(transferTab: TransferTab) {
        _requestedTransferTab.value = transferTab
        _pendingTabSwitch.value = MainTabKey.Transfer
    }

    /**
     * 消费 Tab 切换请求
     * MainScreen 在执行切换后调用此方法清除请求
     */
    fun consumeTabSwitchRequest() {
        _pendingTabSwitch.value = null
    }

    /**
     * 获取并消费传输子标签请求
     * TransferViewModel 在读取后调用此方法清除请求
     */
    fun consumeTransferTabRequest(): TransferTab? {
        val tab = _requestedTransferTab.value
        _requestedTransferTab.value = null
        return tab
    }
}
