package app.idaima.littlebean.ui.login

import app.idaima.littlebean.data.AuthEventManager
import app.idaima.littlebean.data.TokenManager
import app.idaima.littlebean.data.UserManager
import app.idaima.littlebean.network.ApiService
import app.idaima.littlebean.network.dto.MobileLoginRequest
import app.idaima.littlebean.network.dto.MobileLoginResponse
import app.idaima.littlebean.network.dto.PasswordLoginRequest
import app.idaima.littlebean.network.dto.PasswordLoginResponse
import app.idaima.littlebean.network.dto.SendCodeRequest
import app.idaima.littlebean.network.dto.UserInfoResponse
import app.idaima.littlebean.network.dto.VerifyCodeRequest
import app.idaima.littlebean.util.PasswordEncryptor
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 登录仓库
 * 封装登录相关的业务逻辑和网络请求
 */
@Singleton
class LoginRepository @Inject constructor(
    private val apiService: ApiService,
    private val tokenManager: TokenManager,
    private val userManager: UserManager,
    private val authEventManager: AuthEventManager
) {
    /** 缓存的签名，用于验证码登录流程 */
    private var cachedSign: String? = null

    /**
     * 获取签名
     * @param mobile 手机号
     * @return 签名字符串
     */
    suspend fun getSign(mobile: String): Result<String> {
        return try {
            val response = apiService.genSign(mobile = mobile)
            cachedSign = response.sign
            Result.success(response.sign)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 发送验证码（链式调用：自动获取签名 → 发送验证码）
     * @param mobile 手机号
     * @return 成功时返回 Pair(签名, 倒计时秒数)
     */
    suspend fun sendVerificationCode(mobile: String): Result<Pair<String, Int>> {
        return try {
            // 1. 获取签名
            val signResult = getSign(mobile)
            if (signResult.isFailure) {
                return Result.failure(signResult.exceptionOrNull() ?: Exception("获取签名失败"))
            }
            val sign = signResult.getOrThrow()

            // 2. 发送验证码
            val sendCodeRequest = SendCodeRequest(
                mobile = mobile,
                sign = sign
            )
            val sendCodeResponse = apiService.sendSmsCode(sendCodeRequest)

            Result.success(Pair(sign, sendCodeResponse.ttl))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 验证码登录（链式调用：校验验证码 → 登录 → 保存Token → 获取用户信息）
     * @param mobile 手机号
     * @param code 验证码
     * @param sign 签名（可选，如果为空则使用缓存的签名）
     * @return 登录响应
     */
    suspend fun loginWithSmsCode(
        mobile: String,
        code: String,
        sign: String? = null
    ): Result<MobileLoginResponse> {
        return try {
            val actualSign = sign ?: cachedSign
            ?: return Result.failure(IllegalStateException("签名不存在，请先获取验证码"))

            // 1. 校验验证码
            val verifyRequest = VerifyCodeRequest(
                mobile = mobile,
                sign = actualSign,
                code = code
            )
            val verifyResponse = apiService.verifySmsCode(verifyRequest)

            if (!verifyResponse.isPass) {
                return Result.failure(IllegalStateException("验证码校验失败"))
            }

            // 2. 调用登录接口
            val loginRequest = MobileLoginRequest(
                mobile = mobile,
                smscode = code
            )
            val loginResponse = apiService.loginByMobile(loginRequest)

            // 3. 保存 token 到 TokenManager
            tokenManager.saveToken(token = loginResponse.jwtToken)

            // 4. 获取用户信息并保存
            fetchAndSaveUserInfo()

            // 清除缓存的签名
            cachedSign = null

            // 5. 发送登录成功事件，通知导航层重置路由刷新页面
            authEventManager.sendLoginSuccessEvent()

            Result.success(loginResponse)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 密码登录（链式调用：登录 → 保存Token → 获取用户信息）
     * @param mobile 手机号
     * @param password 明文密码
     * @return 登录响应
     */
    suspend fun loginWithPassword(
        mobile: String,
        password: String
    ): Result<PasswordLoginResponse> {
        return try {
            // 1. 加密密码
            val encryptionResult = PasswordEncryptor.encrypt(password)

            if (encryptionResult.cipherText.isEmpty()) {
                return Result.failure(IllegalStateException("密码加密失败"))
            }

            // 2. 构建登录请求
            val loginRequest = PasswordLoginRequest(
                countryCode = "+86",
                account = mobile,
                password = encryptionResult.cipherText,
                timestamp = encryptionResult.verifiedTimestamp
            )

            // 3. 调用登录接口
            val loginResponse = apiService.loginByPassword(loginRequest)

            // 4. 保存 token 到 TokenManager
            tokenManager.saveToken(token = loginResponse.jwtToken)

            // 5. 获取用户信息并保存
            fetchAndSaveUserInfo()

            // 6. 发送登录成功事件，通知导航层重置路由刷新页面
            authEventManager.sendLoginSuccessEvent()

            Result.success(loginResponse)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 获取用户信息并保存
     * @return 用户信息
     */
    suspend fun fetchAndSaveUserInfo(): Result<UserInfoResponse> {
        return try {
            val userInfo = apiService.getUserInfo()
            userManager.saveUserInfo(userInfo)
            Result.success(userInfo)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 获取缓存的签名
     */
    fun getCachedSign(): String? = cachedSign
}

