package com.drawingmate.data.repository

import android.util.Log
import com.drawingmate.data.local.DrawingDao
import com.drawingmate.data.local.toEntity
import com.drawingmate.domain.model.Drawing
import com.drawingmate.domain.repository.DrawingRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.gson.Gson
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DrawingRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val drawingDao: DrawingDao,
    private val gson: Gson
) : DrawingRepository {

    private fun getUid() = auth.currentUser?.uid ?: ""

    override suspend fun submitDrawing(drawing: Drawing): Result<Unit> {
        return try {
            val drawingId = if (drawing.isQuiz) {
                "${drawing.coupleId}_${drawing.userId}_${drawing.missionDate}_quiz_${drawing.createdAt}"
            } else {
                "${drawing.coupleId}_${drawing.userId}_${drawing.missionDate}"
            }
            
            val newDrawing = drawing.copy(
                id = drawingId,
                syncedUsers = listOf(getUid()) // Creator is automatically synced
            )

            // 1. Save locally
            val strokesJson = gson.toJson(newDrawing.strokes)
            val failedGuessesJson = gson.toJson(newDrawing.failedGuesses)
            val syncedUsersJson = gson.toJson(newDrawing.syncedUsers)
            drawingDao.insertDrawing(newDrawing.toEntity(strokesJson, failedGuessesJson, syncedUsersJson))

            // 2. Upload to Firestore
            val documentData = hashMapOf<String, Any>(
                "id" to newDrawing.id,
                "userId" to newDrawing.userId,
                "coupleId" to newDrawing.coupleId,
                "missionDate" to newDrawing.missionDate,
                "isQuiz" to newDrawing.isQuiz,
                "prompt" to newDrawing.prompt,
                "isGuessed" to newDrawing.isGuessed,
                "strokesJson" to strokesJson,
                "failedGuesses" to newDrawing.failedGuesses,
                "syncedUsers" to newDrawing.syncedUsers,
                "createdAt" to newDrawing.createdAt
            )
            
            firestore.collection("drawings")
                .document(drawingId)
                .set(documentData)
                .await()
                
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getDrawing(coupleId: String, userId: String, date: String): Drawing? {
        val drawingId = "${coupleId}_${userId}_${date}"
        val entity = drawingDao.getDrawingById(drawingId)
        if (entity != null) {
            return convertEntityToDrawing(entity)
        }
        return null 
    }

    override fun observeDrawingsForDate(coupleId: String, date: String): Flow<List<Drawing>> = callbackFlow {
        // Observe Local Room DB
        val localFlow = drawingDao.observeDrawingsForDate(coupleId, date).map { entities ->
            entities.map { convertEntityToDrawing(it) }
        }

        // Collect from local flow and emit
        val localJob = launch {
            localFlow.collect { drawings ->
                send(drawings)
            }
        }

        // Observe Firestore
        val query = firestore.collection("drawings")
            .whereEqualTo("coupleId", coupleId)
            .whereEqualTo("missionDate", date)
            
        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                return@addSnapshotListener
            }
            
            snapshot?.documents?.forEach { doc ->
                try {
                    val id = doc.getString("id") ?: return@forEach
                    val uid = doc.getString("userId") ?: ""
                    val cid = doc.getString("coupleId") ?: ""
                    val missionDate = doc.getString("missionDate") ?: ""
                    val isQuiz = doc.getBoolean("isQuiz") ?: false
                    val prompt = doc.getString("prompt") ?: ""
                    val isGuessed = doc.getBoolean("isGuessed") ?: false
                    val strokesJson = doc.getString("strokesJson") ?: ""
                    val failedGuesses = (doc.get("failedGuesses") as? List<String>) ?: emptyList()
                    val syncedUsers = (doc.get("syncedUsers") as? List<String>) ?: emptyList()
                    val createdAt = doc.getLong("createdAt") ?: 0L
                    
                    val currentUid = getUid()
                    val isCreator = (uid == currentUid)

                    // For quizzes, creator needs to keep syncing failedGuesses
                    val needsLocalSync = !syncedUsers.contains(currentUid) || (isCreator && isQuiz) 
                    
                    if (needsLocalSync) {
                        val newSyncedUsers = if (!syncedUsers.contains(currentUid)) {
                            syncedUsers + currentUid
                        } else {
                            syncedUsers
                        }
                        
                        val entity = com.drawingmate.data.local.DrawingEntity(
                            id = id,
                            userId = uid,
                            coupleId = cid,
                            missionDate = missionDate,
                            isQuiz = isQuiz,
                            prompt = prompt,
                            isGuessed = isGuessed,
                            strokesJson = strokesJson,
                            failedGuessesJson = gson.toJson(failedGuesses),
                            syncedUsersJson = gson.toJson(newSyncedUsers),
                            createdAt = createdAt
                        )
                        
                        launch {
                            drawingDao.insertDrawing(entity)
                            
                            val isBothSynced = newSyncedUsers.size >= 2
                            val shouldDeleteFromFirestore = if (isQuiz) {
                                isBothSynced && isGuessed
                            } else {
                                isBothSynced
                            }

                            if (!syncedUsers.contains(currentUid) && !shouldDeleteFromFirestore) {
                                firestore.collection("drawings").document(id)
                                    .update("syncedUsers", FieldValue.arrayUnion(currentUid))
                            }

                            if (shouldDeleteFromFirestore) {
                                firestore.collection("drawings").document(id).delete()
                            }
                        }
                    } else {
                       val isBothSynced = syncedUsers.size >= 2
                       val shouldDeleteFromFirestore = if (isQuiz) isBothSynced && isGuessed else isBothSynced
                       if (shouldDeleteFromFirestore) {
                           firestore.collection("drawings").document(id).delete()
                       }
                    }
                } catch(e: Exception) {
                }
            }
        }
        
        awaitClose {
            listener.remove()
            localJob.cancel()
        }
    }

    override fun getMonthlyDrawingSummaries(
        coupleId: String,
        currentUserId: String,
        yearMonth: String
    ): Flow<List<com.drawingmate.domain.model.DrawingSummary>> {
        return drawingDao.observeDrawingsForMonth(coupleId, yearMonth).map { entities ->
            val grouped = entities.groupBy { it.missionDate }
            grouped.map { (date, dailyEntities) ->
                val hasMyMission = dailyEntities.any { it.userId == currentUserId && !it.isQuiz }
                val hasPartnerMission = dailyEntities.any { it.userId != currentUserId && !it.isQuiz }
                val quizCount = dailyEntities.count { it.isQuiz }

                com.drawingmate.domain.model.DrawingSummary(
                    date = date,
                    hasMyMission = hasMyMission,
                    hasPartnerMission = hasPartnerMission,
                    quizCount = quizCount
                )
            }
        }
    }

    override suspend fun updateGuessStatus(drawingId: String, isGuessed: Boolean): Result<Unit> {
        return try {
            // Update local first
            val entity = drawingDao.getDrawingById(drawingId)
            if (entity != null) {
                drawingDao.updateGuessStatus(drawingId, isGuessed, entity.failedGuessesJson)
            }

            // Update Firestore
            firestore.collection("drawings")
                .document(drawingId)
                .update("isGuessed", isGuessed)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun addFailedGuess(drawingId: String, guess: String): Result<Unit> {
        return try {
            // Update local first
            val entity = drawingDao.getDrawingById(drawingId)
            if (entity != null) {
                val type = object : com.google.gson.reflect.TypeToken<List<String>>() {}.type
                val failedGuesses: MutableList<String> = gson.fromJson(entity.failedGuessesJson, type) ?: mutableListOf()
                if (failedGuesses.size < 5) {
                    failedGuesses.add(guess)
                }
                drawingDao.updateGuessStatus(drawingId, entity.isGuessed, gson.toJson(failedGuesses))
            }

            // Update Firestore
            firestore.collection("drawings")
                .document(drawingId)
                .update("failedGuesses", FieldValue.arrayUnion(guess))
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun convertEntityToDrawing(entity: com.drawingmate.data.local.DrawingEntity): Drawing {
        val strokeType = object : com.google.gson.reflect.TypeToken<List<com.drawingmate.domain.model.Stroke>>() {}.type
        val stringListType = object : com.google.gson.reflect.TypeToken<List<String>>() {}.type
        
        val strokes: List<com.drawingmate.domain.model.Stroke> = try {
            gson.fromJson(entity.strokesJson, strokeType) ?: emptyList()
        } catch (e: Exception) { emptyList() }
        
        val failedGuesses: List<String> = try {
            gson.fromJson(entity.failedGuessesJson, stringListType) ?: emptyList()
        } catch (e: Exception) { emptyList() }
        
        val syncedUsers: List<String> = try {
            gson.fromJson(entity.syncedUsersJson, stringListType) ?: emptyList()
        } catch (e: Exception) { emptyList() }

        return Drawing(
            id = entity.id,
            userId = entity.userId,
            coupleId = entity.coupleId,
            missionDate = entity.missionDate,
            isQuiz = entity.isQuiz,
            prompt = entity.prompt,
            isGuessed = entity.isGuessed,
            strokes = strokes,
            failedGuesses = failedGuesses,
            syncedUsers = syncedUsers,
            createdAt = entity.createdAt
        )
    }
}
