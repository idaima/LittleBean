package app.idaima.littlebean.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * 列表底部加载中状态
 * 显示加载指示器和提示文字
 */
@Composable
fun ListLoadingItem(
    modifier: Modifier = Modifier,
    message: String = "加载中..."
) {
    Box(
        modifier = modifier
            .fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * 列表底部没有更多数据状态
 */
@Composable
fun ListNoMoreItem(
    modifier: Modifier = Modifier,
    message: String = "—— 没有更多数据了 ——"
) {
    Box(
        modifier = modifier
            .fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.outline
        )
    }
}

/**
 * 列表底部加载失败状态
 * 显示错误提示和重试按钮
 *
 * @param message 错误信息
 * @param onRetry 重试回调
 */
@Composable
fun ListErrorItem(
    modifier: Modifier = Modifier,
    message: String = "加载失败",
    onRetry: () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
            Spacer(modifier = Modifier.width(8.dp))
            TextButton(onClick = onRetry) {
                Text("重试")
            }
        }
    }
}

/**
 * 列表加载状态枚举
 */
enum class ListLoadState {
    /** 空闲状态 */
    Idle,

    /** 加载中 */
    Loading,

    /** 没有更多数据 */
    NoMore,

    /** 加载失败 */
    Error,
}

/**
 * 列表底部加载状态组件
 * 根据状态显示对应的 UI
 *
 * @param state 加载状态
 * @param errorMessage 错误信息（当状态为 Error 时使用）
 * @param onRetry 重试回调（当状态为 Error 时使用）
 */
@Composable
fun ListLoadStateFooter(
    state: ListLoadState,
    modifier: Modifier = Modifier,
    errorMessage: String = "加载失败",
    onRetry: () -> Unit = {}
) {
    when (state) {
        ListLoadState.Idle -> {
            // 空闲状态不显示任何内容
        }

        ListLoadState.Loading -> {
            ListLoadingItem(modifier = modifier)
        }

        ListLoadState.NoMore -> {
            ListNoMoreItem(modifier = modifier)
        }

        ListLoadState.Error -> {
            ListErrorItem(
                modifier = modifier,
                message = errorMessage,
                onRetry = onRetry
            )
        }
    }
}
