package pe.edu.unap.explorepuno.core.database

import androidx.room.TypeConverter

class RoamReadyTypeConverters {
    @TypeConverter
    fun tipsToStorage(tips: List<String>): String = tips.joinToString(TIP_SEPARATOR)

    @TypeConverter
    fun storageToTips(value: String): List<String> =
        if (value.isBlank()) emptyList() else value.split(TIP_SEPARATOR)

    private companion object {
        const val TIP_SEPARATOR = "\u001F"
    }
}
