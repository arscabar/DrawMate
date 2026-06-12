package com.drawingmate.di

import com.drawingmate.data.repository.AuthRepositoryImpl
import com.drawingmate.data.repository.CoupleRepositoryImpl
import com.drawingmate.data.repository.DrawingRepositoryImpl
import com.drawingmate.domain.repository.AuthRepository
import com.drawingmate.domain.repository.CoupleRepository
import com.drawingmate.domain.repository.DrawingRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(
        authRepositoryImpl: AuthRepositoryImpl
    ): AuthRepository

    @Binds
    @Singleton
    abstract fun bindCoupleRepository(
        coupleRepositoryImpl: CoupleRepositoryImpl
    ): CoupleRepository

    @Binds
    @Singleton
    abstract fun bindDrawingRepository(
        drawingRepositoryImpl: DrawingRepositoryImpl
    ): DrawingRepository
}
