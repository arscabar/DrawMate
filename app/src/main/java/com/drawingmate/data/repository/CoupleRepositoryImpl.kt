package com.drawingmate.data.repository

import com.drawingmate.data.model.CoupleDto
import com.drawingmate.domain.model.Couple
import com.drawingmate.domain.repository.CoupleRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

@Singleton
class CoupleRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : CoupleRepository {

    override suspend fun getCouple(coupleId: String): Couple? {
        return try {
            val doc = firestore.collection("couples").document(coupleId).get().await()
            doc.toObject(CoupleDto::class.java)?.toDomain()
        } catch (e: Exception) {
            null
        }
    }

    override fun observeCouple(coupleId: String): Flow<Couple?> = callbackFlow {
        val docRef = firestore.collection("couples").document(coupleId)
        val listener = docRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(null)
                return@addSnapshotListener
            }
            val coupleDto = snapshot?.toObject(CoupleDto::class.java)
            trySend(coupleDto?.toDomain())
        }
        awaitClose {
            listener.remove()
        }
    }

    override suspend fun generateInviteCode(userId: String): Result<String> {
        return try {
            val code = (100000 + Random.nextInt(900000)).toString()
            val batch = firestore.batch()
            
            val inviteRef = firestore.collection("invitations").document(code)
            batch.set(inviteRef, mapOf("creatorId" to userId, "createdAt" to System.currentTimeMillis()))
            
            val userRef = firestore.collection("users").document(userId)
            batch.set(userRef, mapOf(
                "uid" to userId,
                "inviteCode" to code
            ), SetOptions.merge())
            
            batch.commit().await()
            Result.success(code)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun connectCouple(userId: String, inviteCode: String): Result<Couple> {
        return try {
            val inviteSnapshot = firestore.collection("invitations").document(inviteCode).get().await()
            if (!inviteSnapshot.exists()) {
                throw Exception("유효하지 않거나 만료된 초대 코드입니다.")
            }
            
            val creatorId = inviteSnapshot.getString("creatorId") ?: throw Exception("초대 코드 생성자를 찾을 수 없습니다.")
            if (creatorId == userId) {
                throw Exception("자신의 초대 코드는 등록할 수 없습니다.")
            }
            
            val coupleId = listOf(creatorId, userId).sorted().joinToString("_")
            val newCouple = Couple(
                id = coupleId,
                user1Id = creatorId,
                user2Id = userId,
                createdAt = System.currentTimeMillis()
            )
            
            val batch = firestore.batch()
            val coupleRef = firestore.collection("couples").document(coupleId)
            batch.set(coupleRef, CoupleDto.fromDomain(newCouple))
            
            val creatorUserRef = firestore.collection("users").document(creatorId)
            batch.set(creatorUserRef, mapOf(
                "uid" to creatorId,
                "coupleId" to coupleId,
                "inviteCode" to null
            ), SetOptions.merge())
            
            val currentUserRef = firestore.collection("users").document(userId)
            batch.set(currentUserRef, mapOf(
                "uid" to userId,
                "coupleId" to coupleId,
                "inviteCode" to null
            ), SetOptions.merge())
            
            val inviteRef = firestore.collection("invitations").document(inviteCode)
            batch.delete(inviteRef)
            
            batch.commit().await()
            Result.success(newCouple)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun sendPing(coupleId: String, senderId: String, pingType: String): Result<Unit> {
        return try {
            firestore.collection("couples").document(coupleId).update(
                mapOf(
                    "lastPingSentBy" to senderId,
                    "lastPingType" to pingType,
                    "lastPingTime" to System.currentTimeMillis()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun disconnectCouple(coupleId: String): Result<Unit> {
        return try {
            val coupleSnapshot = firestore.collection("couples").document(coupleId).get().await()
            if (!coupleSnapshot.exists()) {
                return Result.success(Unit)
            }
            val user1Id = coupleSnapshot.getString("user1Id")
            val user2Id = coupleSnapshot.getString("user2Id")
            
            val drawingsSnapshot = firestore.collection("drawings").whereEqualTo("coupleId", coupleId).get().await()
            drawingsSnapshot.documents.chunked(400).forEach { chunk ->
                val drawBatch = firestore.batch()
                chunk.forEach { drawBatch.delete(it.reference) }
                drawBatch.commit().await()
            }

            val batch = firestore.batch()
            if (user1Id != null) {
                batch.update(firestore.collection("users").document(user1Id), "coupleId", com.google.firebase.firestore.FieldValue.delete())
            }
            if (user2Id != null) {
                batch.update(firestore.collection("users").document(user2Id), "coupleId", com.google.firebase.firestore.FieldValue.delete())
            }
            batch.delete(firestore.collection("couples").document(coupleId))
            batch.commit().await()
            
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
