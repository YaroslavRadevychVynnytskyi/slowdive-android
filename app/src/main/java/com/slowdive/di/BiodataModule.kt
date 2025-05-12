package com.slowdive.di

import android.content.Context
import com.slowdive.biodata.data.HealthRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object BiodataModule {

    @Provides
    @Singleton
    fun provideHealthRepository(@ApplicationContext context: Context): HealthRepository {
        return HealthRepository(context)
    }
}
