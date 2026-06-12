package com.drawingmate.domain.usecase

import com.drawingmate.domain.repository.DrawingRepository
import javax.inject.Inject

class UpdateDrawingGuessStatusUseCase @Inject constructor(
    private val drawingRepository: DrawingRepository
) {
    suspend operator fun invoke(drawingId: String, isGuessed: Boolean): Result<Unit> {
        return drawingRepository.updateGuessStatus(drawingId, isGuessed)
    }
}
