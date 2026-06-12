package com.drawingmate.domain.usecase

import com.drawingmate.domain.model.User
import com.drawingmate.domain.repository.AuthRepository
import javax.inject.Inject

class SignInAnonymouslyUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(): Result<User> {
        return authRepository.signInAnonymously()
    }
}
