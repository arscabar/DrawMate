package com.drawingmate.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.drawingmate.domain.model.Drawing
import com.drawingmate.domain.model.Stroke

@Entity(tableName = "drawings")
data class DrawingEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val coupleId: String,
    val missionDate: String,
    val isQuiz: Boolean,
    val prompt: String,
    val isGuessed: Boolean,
    val strokesJson: String,
    val failedGuessesJson: String,
    val syncedUsersJson: String,
    val createdAt: Long
)

fun Drawing.toEntity(strokesJson: String, failedGuessesJson: String, syncedUsersJson: String): DrawingEntity {
    return DrawingEntity(
        id = id,
        userId = userId,
        coupleId = coupleId,
        missionDate = missionDate,
        isQuiz = isQuiz,
        prompt = prompt,
        isGuessed = isGuessed,
        strokesJson = strokesJson,
        failedGuessesJson = failedGuessesJson,
        syncedUsersJson = syncedUsersJson,
        createdAt = createdAt
    )
}
