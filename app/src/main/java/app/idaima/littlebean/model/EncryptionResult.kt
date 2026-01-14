package app.idaima.littlebean.model

data class EncryptionResult(
    val verifiedTimestamp: String, // 用于生成 Key 的时间戳，需传给后端
    val cipherText: String         // 加密后的密文
)
