package app.idaima.littlebean.mvi

/**
 * UI 状态基类
 * 使用 sealed interface 定义页面的不同 UI 状态
 */
interface UiState<out T> {
    /**
     * 初始状态
     */
    data object Initial : UiState<Nothing>

    /**
     * 加载中状态
     */
    data object Loading : UiState<Nothing>

    /**
     * 成功状态，包含数据
     */
    data class Success<T>(val data: T) : UiState<T>

    /**
     * 错误状态，包含错误信息
     */
    data class Error(val message: String, val throwable: Throwable? = null) : UiState<Nothing>

    /**
     * 空数据状态
     */
    data object Empty : UiState<Nothing>
}

/**
 * 用户意图/事件基类
 * 定义用户触发的操作
 */
interface UiEvent

/**
 * 一次性副作用基类
 * 定义需要执行一次的操作，如 Toast、导航等
 */
interface UiEffect
