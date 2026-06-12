package com.drawingmate.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DrawingDao {
    @Query("SELECT * FROM drawings WHERE coupleId = :coupleId AND missionDate = :date")
    fun observeDrawingsForDate(coupleId: String, date: String): Flow<List<DrawingEntity>>

    @Query("SELECT * FROM drawings WHERE coupleId = :coupleId AND missionDate LIKE :yearMonth || '%'")
    fun observeDrawingsForMonth(coupleId: String, yearMonth: String): Flow<List<DrawingEntity>>

    @Query("SELECT * FROM drawings WHERE id = :id")
    suspend fun getDrawingById(id: String): DrawingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDrawing(drawing: DrawingEntity)

    @Query("DELETE FROM drawings WHERE id = :id")
    suspend fun deleteDrawing(id: String)
    
    @Query("UPDATE drawings SET isGuessed = :isGuessed, failedGuessesJson = :failedGuessesJson WHERE id = :id")
    suspend fun updateGuessStatus(id: String, isGuessed: Boolean, failedGuessesJson: String)

    @Query("DELETE FROM drawings")
    suspend fun deleteAllDrawings()
}
