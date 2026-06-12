package com.drawingmate.domain.usecase

import com.drawingmate.domain.repository.CoupleRepository
import javax.inject.Inject

class SendPingUseCase @Inject constructor(
    private val coupleRepository: CoupleRepository
) {
    suspend operator fun invoke(coupleId: String, senderId: String, pingType: String): Result<Unit> {
        return coupleRepository.sendPing(coupleId, senderId, pingType)
    }
}
