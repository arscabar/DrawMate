package com.drawingmate.domain.usecase

import com.drawingmate.domain.model.Drawing
import com.drawingmate.domain.repository.DrawingRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveDrawingsUseCase @Inject constructor(
    private val drawingRepository: DrawingRepository
) {
    operator fun invoke(coupleId: String, date: String): Flow<List<Drawing>> {
        return drawingRepository.observeDrawingsForDate(coupleId, date)
    }
}
