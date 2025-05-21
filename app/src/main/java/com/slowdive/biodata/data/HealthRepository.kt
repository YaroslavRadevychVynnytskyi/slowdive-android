package com.slowdive.biodata.data

interface HealthRepository {

    suspend fun getHeartRate(): Result<Long>

    suspend fun getOxygenSaturation(): Result<Double>

    suspend fun getStepsCount(): Result<Long>

    suspend fun getMonthAverageHeartRate(): Result<Long>

    suspend fun getMonthAverageOxygenSaturation(): Result<Double>

    suspend fun getMonthAverageStepsCount(): Result<Long>
}