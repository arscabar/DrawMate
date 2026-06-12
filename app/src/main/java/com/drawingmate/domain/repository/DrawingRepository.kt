package com.drawingmate.domain.repository

import com.drawingmate.domain.model.Drawing
import kotlinx.coroutines.flow.Flow

interface DrawingRepository {
    suspend fun submitDrawing(drawing: Drawing): Result<Unit>
    suspend fun getDrawing(coupleId: String, userId: String, date: String): Drawing?
    fun observeDrawingsForDate(coupleId: String, date: String): Flow<List<Drawing>>
    fun getMonthlyDrawingSummaries(coupleId: String, currentUserId: String, yearMonth: String): Flow<List<com.drawingmate.domain.model.DrawingSummary>>
    suspend fun updateGuessStatus(drawingId: String, isGuessed: Boolean): Result<Unit>
    suspend fun addFailedGuess(drawingId: String, guess: String): Result<Unit>
}
