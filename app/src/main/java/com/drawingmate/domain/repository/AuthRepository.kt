package com.drawingmate.domain.repository

import com.drawingmate.domain.model.User
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    suspend fun getCurrentUser(): User?
    fun observeCurrentUser(): Flow<User?>
    suspend fun signInAnonymously(): Result<User>
    suspend fun linkWithSocialAccount(providerId: String, token: String): Result<User>
    suspend fun signOut(): Result<Unit>
}
