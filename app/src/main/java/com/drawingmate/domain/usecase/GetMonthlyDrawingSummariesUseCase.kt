package com.drawingmate.domain.usecase

import com.drawingmate.domain.model.DrawingSummary
import com.drawingmate.domain.repository.DrawingRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetMonthlyDrawingSummariesUseCase @Inject constructor(
    private val drawingRepository: DrawingRepository
) {
    operator fun invoke(coupleId: String, currentUserId: String, yearMonth: String): Flow<List<DrawingSummary>> {
        return drawingRepository.getMonthlyDrawingSummaries(coupleId, currentUserId, yearMonth)
    }
}
