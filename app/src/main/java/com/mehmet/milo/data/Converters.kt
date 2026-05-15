package com.mehmet.milo.data

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.mehmet.milo.model.Fotograf
import java.util.Date

class Converters {



    // --- Date Converter ---
    @TypeConverter
    fun fromTimestamp(value: Long?): Date? {
        return value?.let { Date(it) }
    }

    @TypeConverter
    fun dateToTimestamp(date: Date?): Long? {
        return date?.time
    }

    // --- List<Int> Converter ---
    @TypeConverter
    fun fromIntList(value: List<Int>?): String {
        return gson.toJson(value ?: emptyList<Int>())
    }

    @TypeConverter
    fun toIntList(value: String): List<Int> {
        val type = object : TypeToken<List<Int>>() {}.type
        return try {
            gson.fromJson<List<Int>>(value, type) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    // --- List<Map<String, String>> Converter ---
    @TypeConverter
    fun fromStringListMap(value: List<Map<String, String>>?): String {
        return gson.toJson(value ?: emptyList<Map<String, String>>())
    }

    @TypeConverter
    fun toStringListMap(value: String): List<Map<String, String>> {
        val type = object : TypeToken<List<Map<String, String>>>() {}.type
        return try {
            gson.fromJson<List<Map<String, String>>>(value, type) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    // --- List<String> Converter ---
    // Burada sadece String path’leri destekle
    @TypeConverter
    fun fromStringList(value: List<String>?): String {
        return gson.toJson(value ?: emptyList<String>())
    }

    @TypeConverter
    fun toStringList(value: String): List<String> {
        val type = object : TypeToken<List<String>>() {}.type
        return try {
            val list: List<Any> = gson.fromJson(value, type) ?: emptyList()
            list.mapNotNull {
                // Eğer eleman String değilse ignore et
                if (it is String) it else null
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private val gson = Gson()

    @TypeConverter
    fun fromFotografList(value: List<Fotograf>?): String {
        return gson.toJson(value ?: emptyList<Fotograf>())
    }

    @TypeConverter
    fun toFotografList(value: String): List<Fotograf> {
        val listType = object : TypeToken<List<Fotograf>>() {}.type
        return gson.fromJson(value, listType)
    }
}
