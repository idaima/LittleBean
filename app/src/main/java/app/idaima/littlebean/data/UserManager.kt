package app.idaima.littlebean.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.idaima.littlebean.network.dto.UserInfoResponse
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/**
 * DataStore 实例
 * 用于存储用户信息
 */
private val Context.userDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "user_preferences"
)

/**
 * 用户信息管理器
 * 负责管理用户信息的持久化存储
 */
@Singleton
class UserManager @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    companion object {
        private val USER_ID_KEY = stringPreferencesKey("user_id")
        private val USER_NAME_KEY = stringPreferencesKey("user_name")
        private val AVATAR_KEY = stringPreferencesKey("avatar")
        private val AVATAR_THUMB_KEY = stringPreferencesKey("avatar_thumb")
        private val BIRTHDAY_KEY = stringPreferencesKey("birthday")
        private val BRIEF_INTRO_KEY = stringPreferencesKey("brief_intro")
        private val SIGNATURE_KEY = stringPreferencesKey("signature")
        private val SEX_KEY = stringPreferencesKey("sex")
        private val ROLE_KEY = stringPreferencesKey("role")
        private val MOBILE_PHONE_KEY = stringPreferencesKey("mobile_phone")
        private val COUNTRY_CODE_KEY = stringPreferencesKey("country_code")
        private val WE_NICK_NAME_KEY = stringPreferencesKey("we_nick_name")
        private val USER_MONEY_KEY = stringPreferencesKey("user_money")
        private val PAY_POINTS_KEY = stringPreferencesKey("pay_points")
        private val IS_BIND_WECHAT_KEY = intPreferencesKey("is_bind_wechat")
        private val IS_EXPERT_USER_KEY = intPreferencesKey("is_expert_user")
        private val COVERS_KEY = stringPreferencesKey("covers")
    }

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * 获取用户信息（Flow）
     */
    val userInfo: Flow<UserInfoResponse?> = context.userDataStore.data.map { preferences ->
        val userId = preferences[USER_ID_KEY]
        if (userId.isNullOrBlank()) {
            null
        } else {
            UserInfoResponse(
                userId = userId,
                userName = preferences[USER_NAME_KEY] ?: "",
                avatar = preferences[AVATAR_KEY] ?: "",
                avatarThumb = preferences[AVATAR_THUMB_KEY] ?: "",
                birthday = preferences[BIRTHDAY_KEY] ?: "",
                briefIntro = preferences[BRIEF_INTRO_KEY] ?: "",
                signature = preferences[SIGNATURE_KEY] ?: "",
                sex = preferences[SEX_KEY] ?: "",
                role = parseStringList(preferences[ROLE_KEY]),
                mobilePhone = preferences[MOBILE_PHONE_KEY] ?: "",
                countryCode = preferences[COUNTRY_CODE_KEY] ?: "",
                weNickName = preferences[WE_NICK_NAME_KEY] ?: "",
                userMoney = preferences[USER_MONEY_KEY] ?: "",
                payPoints = preferences[PAY_POINTS_KEY] ?: "",
                isBindWechat = preferences[IS_BIND_WECHAT_KEY] ?: 0,
                isExpertUser = preferences[IS_EXPERT_USER_KEY] ?: 0,
                covers = parseStringList(preferences[COVERS_KEY])
            )
        }
    }

    /**
     * 获取用户ID（Flow）
     */
    val userId: Flow<String?> = context.userDataStore.data.map { preferences ->
        preferences[USER_ID_KEY]
    }

    /**
     * 获取用户名（Flow）
     */
    val userName: Flow<String?> = context.userDataStore.data.map { preferences ->
        preferences[USER_NAME_KEY]
    }

    /**
     * 获取头像（Flow）
     */
    val avatar: Flow<String?> = context.userDataStore.data.map { preferences ->
        preferences[AVATAR_KEY]
    }

    /**
     * 同步获取用户信息
     */
    suspend fun getUserInfoSync(): UserInfoResponse? {
        val preferences = context.userDataStore.data.first()
        val userId = preferences[USER_ID_KEY]
        if (userId.isNullOrBlank()) {
            return null
        }
        return UserInfoResponse(
            userId = userId,
            userName = preferences[USER_NAME_KEY] ?: "",
            avatar = preferences[AVATAR_KEY] ?: "",
            avatarThumb = preferences[AVATAR_THUMB_KEY] ?: "",
            birthday = preferences[BIRTHDAY_KEY] ?: "",
            briefIntro = preferences[BRIEF_INTRO_KEY] ?: "",
            signature = preferences[SIGNATURE_KEY] ?: "",
            sex = preferences[SEX_KEY] ?: "",
            role = parseStringList(preferences[ROLE_KEY]),
            mobilePhone = preferences[MOBILE_PHONE_KEY] ?: "",
            countryCode = preferences[COUNTRY_CODE_KEY] ?: "",
            weNickName = preferences[WE_NICK_NAME_KEY] ?: "",
            userMoney = preferences[USER_MONEY_KEY] ?: "",
            payPoints = preferences[PAY_POINTS_KEY] ?: "",
            isBindWechat = preferences[IS_BIND_WECHAT_KEY] ?: 0,
            isExpertUser = preferences[IS_EXPERT_USER_KEY] ?: 0,
            covers = parseStringList(preferences[COVERS_KEY])
        )
    }

    /**
     * 保存用户信息
     */
    suspend fun saveUserInfo(userInfo: UserInfoResponse) {
        context.userDataStore.edit { preferences ->
            preferences[USER_ID_KEY] = userInfo.userId
            preferences[USER_NAME_KEY] = userInfo.userName
            preferences[AVATAR_KEY] = userInfo.avatar
            preferences[AVATAR_THUMB_KEY] = userInfo.avatarThumb
            preferences[BIRTHDAY_KEY] = userInfo.birthday
            preferences[BRIEF_INTRO_KEY] = userInfo.briefIntro
            preferences[SIGNATURE_KEY] = userInfo.signature
            preferences[SEX_KEY] = userInfo.sex
            preferences[ROLE_KEY] = json.encodeToString(userInfo.role)
            preferences[MOBILE_PHONE_KEY] = userInfo.mobilePhone
            preferences[COUNTRY_CODE_KEY] = userInfo.countryCode
            preferences[WE_NICK_NAME_KEY] = userInfo.weNickName
            preferences[USER_MONEY_KEY] = userInfo.userMoney
            preferences[PAY_POINTS_KEY] = userInfo.payPoints
            preferences[IS_BIND_WECHAT_KEY] = userInfo.isBindWechat
            preferences[IS_EXPERT_USER_KEY] = userInfo.isExpertUser
            preferences[COVERS_KEY] = json.encodeToString(userInfo.covers)
        }
    }

    /**
     * 更新用户名
     */
    suspend fun updateUserName(userName: String) {
        context.userDataStore.edit { preferences ->
            preferences[USER_NAME_KEY] = userName
        }
    }

    /**
     * 更新头像
     */
    suspend fun updateAvatar(avatar: String) {
        context.userDataStore.edit { preferences ->
            preferences[AVATAR_KEY] = avatar
        }
    }

    /**
     * 清除用户信息（退出登录时调用）
     */
    suspend fun clearUserInfo() {
        context.userDataStore.edit { preferences ->
            preferences.clear()
        }
    }

    /**
     * 解析字符串列表
     */
    private fun parseStringList(jsonString: String?): List<String> {
        if (jsonString.isNullOrBlank()) return emptyList()
        return try {
            json.decodeFromString<List<String>>(jsonString)
        } catch (e: Exception) {
            emptyList()
        }
    }
}
