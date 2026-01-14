package app.idaima.littlebean

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import app.idaima.littlebean.data.AuthEventManager
import app.idaima.littlebean.data.SettingsPreferences
import app.idaima.littlebean.data.TokenManager
import app.idaima.littlebean.data.UserManager
import app.idaima.littlebean.navigation.RootNavigation
import app.idaima.littlebean.navigation.TabNavigationManager
import app.idaima.littlebean.ui.settings.ThemeMode
import app.idaima.littlebean.ui.theme.LittleBeanTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * 主 Activity
 * 使用 @AndroidEntryPoint 启用 Hilt 依赖注入
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var tokenManager: TokenManager

    @Inject
    lateinit var userManager: UserManager

    @Inject
    lateinit var tabNavigationManager: TabNavigationManager

    @Inject
    lateinit var authEventManager: AuthEventManager

    @Inject
    lateinit var settingsPreferences: SettingsPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // 从设置中读取主题配置
            val themeMode by settingsPreferences.themeMode.collectAsState(initial = ThemeMode.AUTO)
            val dynamicColor by settingsPreferences.dynamicColor.collectAsState(initial = true)

            // 根据 themeMode 决定是否使用深色主题
            val systemDarkTheme = isSystemInDarkTheme()
            val darkTheme = when (themeMode) {
                ThemeMode.AUTO -> systemDarkTheme
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
            }

            LittleBeanTheme(
                darkTheme = darkTheme,
                dynamicColor = dynamicColor
            ) {
                RootNavigation(
                    tokenManager = tokenManager,
                    userManager = userManager,
                    tabNavigationManager = tabNavigationManager,
                    authEventManager = authEventManager
                )
            }
        }
    }
}