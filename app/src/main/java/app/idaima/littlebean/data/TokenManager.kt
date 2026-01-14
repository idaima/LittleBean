package app.idaima.littlebean.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * DataStore 实例
 * 用于存储用户登录信息
 */
private val Context.tokenDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "token_preferences"
)

/**
 * Token 管理器
 * 负责管理用户登录 Token 和登录状态
 */
@Singleton
class TokenManager @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    companion object {
        private val TOKEN_KEY = stringPreferencesKey("jwt_token")
    }

    /**
     * 获取当前 Token
     */
    val token: Flow<String?> = context.tokenDataStore.data.map { preferences ->
        preferences[TOKEN_KEY]
    }

    /**
     * 检查是否已登录（Flow）
     */
    val isLoggedIn: Flow<Boolean> = context.tokenDataStore.data.map { preferences ->
        !preferences[TOKEN_KEY].isNullOrBlank()
    }

    /**
     * 同步检查是否已登录
     */
    suspend fun isLoggedInSync(): Boolean {
        val token = context.tokenDataStore.data.first()[TOKEN_KEY]
        return token?.isNotBlank() == true
    }

    /**
     * 同步获取 Token
     */
    suspend fun getTokenSync(): String? {
        return context.tokenDataStore.data.first()[TOKEN_KEY]
    }

    /**
     * 保存登录信息
     */
    suspend fun saveToken(token: String) {
        context.tokenDataStore.edit { preferences ->
            preferences[TOKEN_KEY] = token
        }
    }

    /**
     * 更新 Token
     */
    suspend fun updateToken(token: String, refreshToken: String? = null) {
        context.tokenDataStore.edit { preferences ->
            preferences[TOKEN_KEY] = token
        }
    }

    /**
     * 清除 Token（退出登录）
     */
    suspend fun clearToken() {
        context.tokenDataStore.edit { preferences ->
            preferences.remove(TOKEN_KEY)
        }
    }
}