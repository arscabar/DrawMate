package com.drawingmate.domain.usecase

import com.drawingmate.domain.repository.DrawingRepository
import javax.inject.Inject

class AddFailedGuessUseCase @Inject constructor(
    private val drawingRepository: DrawingRepository
) {
    suspend operator fun invoke(drawingId: String, guess: String): Result<Unit> {
        return drawingRepository.addFailedGuess(drawingId, guess)
    }
}
