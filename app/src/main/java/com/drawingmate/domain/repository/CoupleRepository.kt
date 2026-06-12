package com.drawingmate.domain.repository

import com.drawingmate.domain.model.Couple
import kotlinx.coroutines.flow.Flow

interface CoupleRepository {
    suspend fun getCouple(coupleId: String): Couple?
    fun observeCouple(coupleId: String): Flow<Couple?>
    suspend fun generateInviteCode(userId: String): Result<String>
    suspend fun connectCouple(userId: String, inviteCode: String): Result<Couple>
    suspend fun sendPing(coupleId: String, senderId: String, pingType: String): Result<Unit>
    suspend fun disconnectCouple(coupleId: String): Result<Unit>
}
