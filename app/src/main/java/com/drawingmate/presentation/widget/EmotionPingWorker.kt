package com.drawingmate.presentation.widget

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.drawingmate.domain.repository.AuthRepository
import com.drawingmate.domain.repository.CoupleRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class EmotionPingWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val authRepository: AuthRepository,
    private val coupleRepository: CoupleRepository
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val emoji = inputData.getString("emoji") ?: return Result.failure()
        return try {
            val user = authRepository.getCurrentUser() ?: return Result.failure()
            val coupleId = user.coupleId ?: return Result.failure()
            
            coupleRepository.sendPing(coupleId, user.uid, emoji)
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
