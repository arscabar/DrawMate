package com.drawingmate.domain.usecase

import com.drawingmate.domain.model.Drawing
import com.drawingmate.domain.repository.DrawingRepository
import javax.inject.Inject

class SubmitDrawingUseCase @Inject constructor(
    private val drawingRepository: DrawingRepository
) {
    suspend operator fun invoke(drawing: Drawing): Result<Unit> {
        return drawingRepository.submitDrawing(drawing)
    }
}
