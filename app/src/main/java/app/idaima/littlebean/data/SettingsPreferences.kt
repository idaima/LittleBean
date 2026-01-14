package app.idaima.littlebean.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.idaima.littlebean.ui.settings.NetworkType
import app.idaima.littlebean.ui.settings.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * DataStore 实例
 * 用于存储用户设置
 */
private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "settings_preferences"
)

/**
 * 设置偏好管理器
 * 负责管理用户的设置偏好
 */
@Singleton
class SettingsPreferences @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    companion object {
        private val UPLOAD_NETWORK_TYPE_KEY = stringPreferencesKey("upload_network_type")
        private val DOWNLOAD_NETWORK_TYPE_KEY = stringPreferencesKey("download_network_type")
        private val THEME_MODE_KEY = stringPreferencesKey("theme_mode")
        private val DYNAMIC_COLOR_KEY = booleanPreferencesKey("dynamic_color")
    }

    /**
     * 获取上传网络类型
     */
    val uploadNetworkType: Flow<NetworkType> = context.settingsDataStore.data.map { preferences ->
        val value = preferences[UPLOAD_NETWORK_TYPE_KEY] ?: NetworkType.ALL.name
        try {
            NetworkType.valueOf(value)
        } catch (e: Exception) {
            NetworkType.ALL
        }
    }

    /**
     * 获取下载网络类型
     */
    val downloadNetworkType: Flow<NetworkType> = context.settingsDataStore.data.map { preferences ->
        val value = preferences[DOWNLOAD_NETWORK_TYPE_KEY] ?: NetworkType.ALL.name
        try {
            NetworkType.valueOf(value)
        } catch (e: Exception) {
            NetworkType.ALL
        }
    }

    /**
     * 获取主题模式
     */
    val themeMode: Flow<ThemeMode> = context.settingsDataStore.data.map { preferences ->
        val value = preferences[THEME_MODE_KEY] ?: ThemeMode.AUTO.name
        try {
            ThemeMode.valueOf(value)
        } catch (e: Exception) {
            ThemeMode.AUTO
        }
    }

    /**
     * 获取动态配色开关状态
     */
    val dynamicColor: Flow<Boolean> = context.settingsDataStore.data.map { preferences ->
        preferences[DYNAMIC_COLOR_KEY] ?: true
    }

    /**
     * 保存上传网络类型
     */
    suspend fun saveUploadNetworkType(type: NetworkType) {
        context.settingsDataStore.edit { preferences ->
            preferences[UPLOAD_NETWORK_TYPE_KEY] = type.name
        }
    }

    /**
     * 保存下载网络类型
     */
    suspend fun saveDownloadNetworkType(type: NetworkType) {
        context.settingsDataStore.edit { preferences ->
            preferences[DOWNLOAD_NETWORK_TYPE_KEY] = type.name
        }
    }

    /**
     * 保存主题模式
     */
    suspend fun saveThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { preferences ->
            preferences[THEME_MODE_KEY] = mode.name
        }
    }

    /**
     * 保存动态配色开关状态
     */
    suspend fun saveDynamicColor(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[DYNAMIC_COLOR_KEY] = enabled
        }
    }

    /**
     * 同步获取当前上传网络类型（用于 WorkManager 约束）
     */
    suspend fun getUploadNetworkTypeOnce(): NetworkType {
        return uploadNetworkType.first()
    }

    /**
     * 同步获取当前下载网络类型（用于 WorkManager 约束）
     */
    suspend fun getDownloadNetworkTypeOnce(): NetworkType {
        return downloadNetworkType.first()
    }
}

