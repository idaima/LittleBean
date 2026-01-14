package app.idaima.littlebean.util

import app.idaima.littlebean.model.EncryptionResult
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

object PasswordEncryptor {

    /**
     * 加密函数 (自动获取当前时间戳)
     * @param password 明文密码
     * @return EncryptionResult 对象，包含 timestamp 和 cipherText
     */
    fun encrypt(password: String): EncryptionResult {
        try {
            // 1. 在内部获取当前时间戳
            val timestamp = System.currentTimeMillis().toString()

            // 2. 生成 Key
            // 逻辑：timestamp -> MD5 Hex -> 截取 [8, 24) -> UTF-8 Bytes
            val md5Hex = md5(timestamp)
            val keyString = md5Hex.substring(8, 24)
            val keyBytes = keyString.toByteArray(StandardCharsets.UTF_8)
            val secretKeySpec = SecretKeySpec(keyBytes, "AES")

            // 3. 生成 IV (固定值)
            val ivString = "xiao#bien666#aes"
            val ivBytes = ivString.toByteArray(StandardCharsets.UTF_8)
            val ivParameterSpec = IvParameterSpec(ivBytes)

            // 4. AES 加密
            val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
            cipher.init(Cipher.ENCRYPT_MODE, secretKeySpec, ivParameterSpec)

            val encryptedBytes = cipher.doFinal(password.toByteArray(StandardCharsets.UTF_8))

            // 兼容 Android 的 Base64 处理
            // 如果是纯 Java 环境使用 java.util.Base64
            // 如果是 Android 环境建议使用 android.util.Base64.encodeToString(encryptedBytes, android.util.Base64.NO_WRAP)
            val encryptedString = Base64.getEncoder().encodeToString(encryptedBytes)

            // 5. 返回结果对象
            return EncryptionResult(
                verifiedTimestamp = timestamp,
                cipherText = encryptedString
            )

        } catch (e: Exception) {
            e.printStackTrace()
            // 出错时返回空值或抛出异常，视业务需求而定
            return EncryptionResult("", "")
        }
    }

    private fun md5(input: String): String {
        val md = MessageDigest.getInstance("MD5")
        val bytes = md.digest(input.toByteArray(StandardCharsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}

// ==============================
// 调用示例
// ==============================
fun main() {
    val myPassword = "123456"

    // 调用加密方法
    val result = PasswordEncryptor.encrypt(myPassword)

    // 打印结果
    println("生成的密文: ${result.cipherText}")
    println("使用的时间戳: ${result.verifiedTimestamp}")

    // 模拟发送登录请求
    println("\n--- 发送给后端的参数 ---")
    println("password: ${result.cipherText}")
    println("timestamp: ${result.verifiedTimestamp}")
    // 注意：必须把这个 verifiedTimestamp 发给后端，不能发新的时间
}