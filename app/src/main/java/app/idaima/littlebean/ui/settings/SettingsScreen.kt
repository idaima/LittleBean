package app.idaima.littlebean.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import app.idaima.littlebean.mvi.UiState

/** 用户协议 URL */
private const val USER_AGREEMENT_URL = "https://amb.baobaobooks.com/u/articles/1108/pure"

/** 隐私政策 URL */
private const val PRIVACY_POLICY_URL = "https://amb.baobaobooks.com/u/articles/1109/pure"

/** 免责声明内容 */
private const val DISCLAIMER_CONTENT = """
本应用仅供个人学习和研究使用。

1. 本应用所提供的服务和内容仅供参考，不构成任何投资建议或承诺。

2. 用户在使用本应用过程中产生的任何数据丢失、设备损坏等问题，本应用概不负责。

3. 本应用可能会收集部分用户信息用于改善服务体验，但会严格遵守隐私政策保护用户隐私。

4. 本应用中的任何内容均不代表开发者的立场和观点。

5. 本应用保留随时修改或终止服务的权利，恕不另行通知。

使用本应用即表示您已阅读并同意以上免责声明条款。
"""

/**
 * 设置页面
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateToWebView: (title: String, url: String) -> Unit,
    onNavigateToAbout: () -> Unit,
    onLogout: () -> Unit
) {
    val viewModel = hiltViewModel<SettingsViewModel>()
    val uiState by viewModel.uiState.collectAsState()

    // 监听副作用
    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is SettingsEffect.NavigateToWebView -> {
                    onNavigateToWebView(effect.title, effect.url)
                }

                is SettingsEffect.NavigateToAbout -> {
                    onNavigateToAbout()
                }

                is SettingsEffect.NavigateToLogin -> {
                    onLogout()
                }
            }
        }
    }

    val settingsData = (uiState as? UiState.Success)?.data ?: SettingsData()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
        ) {
            TopAppBar(
                title = {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.TopStart
                    ) {
                        Text(
                            text = "设置",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                windowInsets = WindowInsets(0.dp)
            )

            // 设置项列表
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                // 常规分类
                SettingsCategory(title = "常规")
                SettingsDropdownItem(
                    title = "上传",
                    currentValue = settingsData.uploadNetworkType.displayName,
                    options = NetworkType.entries.map { it.displayName },
                    onOptionSelected = { index ->
                        viewModel.onEvent(
                            SettingsEvent.UpdateUploadNetworkType(NetworkType.entries[index])
                        )
                    }
                )
                SettingsDropdownItem(
                    title = "下载",
                    currentValue = settingsData.downloadNetworkType.displayName,
                    options = NetworkType.entries.map { it.displayName },
                    onOptionSelected = { index ->
                        viewModel.onEvent(
                            SettingsEvent.UpdateDownloadNetworkType(NetworkType.entries[index])
                        )
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 外观分类
                SettingsCategory(title = "外观")
                SettingsDropdownItem(
                    title = "深色模式",
                    currentValue = settingsData.themeMode.displayName,
                    options = ThemeMode.entries.map { it.displayName },
                    onOptionSelected = { index ->
                        viewModel.onEvent(
                            SettingsEvent.UpdateThemeMode(ThemeMode.entries[index])
                        )
                    }
                )
                SettingsSwitchItem(
                    title = "动态配色",
                    checked = settingsData.dynamicColor,
                    onCheckedChange = { enabled ->
                        viewModel.onEvent(SettingsEvent.UpdateDynamicColor(enabled))
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 隐私分类
                SettingsCategory(title = "隐私")
                SettingsClickItem(
                    title = "用户协议",
                    onClick = {
                        viewModel.onEvent(
                            SettingsEvent.NavigateToWebView(
                                "用户协议",
                                USER_AGREEMENT_URL
                            )
                        )
                    }
                )
                SettingsClickItem(
                    title = "隐私政策",
                    onClick = {
                        viewModel.onEvent(
                            SettingsEvent.NavigateToWebView(
                                "隐私政策",
                                PRIVACY_POLICY_URL
                            )
                        )
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 其他分类
                SettingsCategory(title = "其他")
                SettingsClickItem(
                    title = "免责声明",
                    onClick = { viewModel.onEvent(SettingsEvent.ShowDisclaimer) }
                )
                SettingsClickItem(
                    title = "关于",
                    onClick = { viewModel.onEvent(SettingsEvent.NavigateToAbout) }
                )

                Spacer(modifier = Modifier.height(24.dp))
            }

            // 退出登录按钮
            Button(
                onClick = { viewModel.onEvent(SettingsEvent.ShowLogoutConfirm) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp)
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text(
                    text = "退出登录",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }

    // 免责声明弹窗
    if (settingsData.showDisclaimerDialog) {
        DisclaimerDialog(
            onDismiss = { viewModel.onEvent(SettingsEvent.DismissDisclaimer) }
        )
    }

    // 退出登录确认弹窗
    if (settingsData.showLogoutDialog) {
        LogoutConfirmDialog(
            onConfirm = { viewModel.onEvent(SettingsEvent.ConfirmLogout) },
            onDismiss = { viewModel.onEvent(SettingsEvent.DismissLogoutConfirm) }
        )
    }
}

/**
 * 设置分类标题
 */
@Composable
private fun SettingsCategory(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

/**
 * 下拉菜单设置项
 */
@Composable
private fun SettingsDropdownItem(
    title: String,
    currentValue: String,
    options: List<String>,
    onOptionSelected: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = currentValue,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Default.UnfoldMore,
                    contentDescription = "展开",
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 使用 Box 包裹 DropdownMenu，并将其定位到右侧
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 16.dp, top = 48.dp)
        ) {
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                options.forEachIndexed { index, option ->
                    DropdownMenuItem(
                        text = { Text(option) },
                        onClick = {
                            onOptionSelected(index)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

/**
 * Switch 开关设置项
 */
@Composable
fun SettingsSwitchItem(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

/**
 * 可点击设置项
 */
@Composable
private fun SettingsClickItem(
    title: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * 免责声明弹窗
 */
@Composable
private fun DisclaimerDialog(
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "免责声明",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = DISCLAIMER_CONTENT.trimIndent(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("我知道了")
            }
        }
    )
}

/**
 * 退出登录确认弹窗
 */
@Composable
private fun LogoutConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "退出登录",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = "确定要退出当前账号吗？",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = "确定",
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}
