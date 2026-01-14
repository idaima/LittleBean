package app.idaima.littlebean.data.local

import androidx.room.TypeConverter
import app.idaima.littlebean.transfer.model.TransferStatus
import app.idaima.littlebean.transfer.model.TransferType

/**
 * Room 类型转换器
 */
class Converters {

    @TypeConverter
    fun fromTransferType(type: TransferType): String = type.name

    @TypeConverter
    fun toTransferType(value: String): TransferType = TransferType.valueOf(value)

    @TypeConverter
    fun fromTransferStatus(status: TransferStatus): String = status.name

    @TypeConverter
    fun toTransferStatus(value: String): TransferStatus = TransferStatus.valueOf(value)
}
