package com.slowdive.biodata.data

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SamsungHealthRepository @Inject constructor(
    @ApplicationContext private val context: Context
) : HealthRepository {

    override suspend fun getHeartRate(): Result<Long> {
        TODO("Not yet implemented")
    }

    override suspend fun getOxygenSaturation(): Result<Double> {
        TODO("Not yet implemented")
    }

    override suspend fun getStepsCount(): Result<Long> {
        TODO("Not yet implemented")
    }

    override suspend fun getMonthAverageHeartRate(): Result<Long> {
        TODO("Not yet implemented")
    }

    override suspend fun getMonthAverageOxygenSaturation(): Result<Double> {
        TODO("Not yet implemented")
    }

    override suspend fun getMonthAverageStepsCount(): Result<Long> {
        TODO("Not yet implemented")
    }
}