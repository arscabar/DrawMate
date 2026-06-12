package com.drawingmate.data.local

import androidx.room.TypeConverter
import com.drawingmate.domain.model.Stroke
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class Converters {
    private val gson = Gson()

    @TypeConverter
    fun fromStrokesList(value: List<Stroke>): String {
        val type = object : TypeToken<List<Stroke>>() {}.type
        return gson.toJson(value, type)
    }

    @TypeConverter
    fun toStrokesList(value: String): List<Stroke> {
        val type = object : TypeToken<List<Stroke>>() {}.type
        return gson.fromJson(value, type) ?: emptyList()
    }

    @TypeConverter
    fun fromStringList(value: List<String>): String {
        val type = object : TypeToken<List<String>>() {}.type
        return gson.toJson(value, type)
    }

    @TypeConverter
    fun toStringList(value: String): List<String> {
        val type = object : TypeToken<List<String>>() {}.type
        return gson.fromJson(value, type) ?: emptyList()
    }
}
