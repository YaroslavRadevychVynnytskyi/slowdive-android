package com.slowdive.di

import android.content.Context
import com.slowdive.biodata.data.GoogleHealthConnectRepository
import com.slowdive.biodata.data.HealthRepository
import com.slowdive.biodata.data.SamsungHealthRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object BiodataModule {

    @Named("googleHealthRepository")
    @Provides
    @Singleton
    fun provideGoogleHealthRepository(@ApplicationContext context: Context): HealthRepository {
        return GoogleHealthConnectRepository(context)
    }

    @Named("samsungHealthRepository")
    @Provides
    @Singleton
    fun provideSamsungHealthRepository(@ApplicationContext context: Context): HealthRepository {
        return SamsungHealthRepository(context)
    }
}
