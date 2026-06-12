package com.drawingmate.di

import android.content.Context
import androidx.room.Room
import com.drawingmate.data.local.AppDatabase
import com.drawingmate.data.local.DrawingDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object LocalDatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "drawingmate_local_db"
        ).fallbackToDestructiveMigration().build()
    }

    @Provides
    fun provideDrawingDao(appDatabase: AppDatabase): DrawingDao {
        return appDatabase.drawingDao()
    }
}
