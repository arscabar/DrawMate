package com.drawingmate.data.model

import com.drawingmate.domain.model.Drawing
import com.drawingmate.domain.model.Stroke
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

data class DrawingDto(
    val id: String = "",
    val userId: String = "",
    val coupleId: String = "",
    val missionDate: String = "",
    val strokesJson: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toDomain(gson: Gson): Drawing {
        val strokeType = object : TypeToken<List<Stroke>>() {}.type
        val strokes: List<Stroke> = try {
            gson.fromJson(strokesJson, strokeType) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
        return Drawing(
            id = id,
            userId = userId,
            coupleId = coupleId,
            missionDate = missionDate,
            strokes = strokes,
            createdAt = createdAt
        )
    }

    companion object {
        fun fromDomain(drawing: Drawing, gson: Gson): DrawingDto = DrawingDto(
            id = drawing.id,
            userId = drawing.userId,
            coupleId = drawing.coupleId,
            missionDate = drawing.missionDate,
            strokesJson = gson.toJson(drawing.strokes),
            createdAt = drawing.createdAt
        )
    }
}
