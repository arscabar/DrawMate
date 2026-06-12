package com.drawingmate.domain.usecase

import com.drawingmate.domain.model.Couple
import com.drawingmate.domain.repository.CoupleRepository
import javax.inject.Inject

class ConnectCoupleUseCase @Inject constructor(
    private val coupleRepository: CoupleRepository
) {
    suspend operator fun invoke(userId: String, inviteCode: String): Result<Couple> {
        return coupleRepository.connectCouple(userId, inviteCode)
    }
}
