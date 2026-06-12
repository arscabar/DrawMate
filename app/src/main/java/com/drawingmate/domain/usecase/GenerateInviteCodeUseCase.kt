package com.drawingmate.domain.usecase

import com.drawingmate.domain.repository.CoupleRepository
import javax.inject.Inject

class GenerateInviteCodeUseCase @Inject constructor(
    private val coupleRepository: CoupleRepository
) {
    suspend operator fun invoke(userId: String): Result<String> {
        return coupleRepository.generateInviteCode(userId)
    }
}
