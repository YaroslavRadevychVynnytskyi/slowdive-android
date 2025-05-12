package com.slowdive.biodata.data

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HealthRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    suspend fun getHeartRate(): Result<Long> {
        return try {
            val healthConnectClient = HealthConnectClient.getOrCreate(context)

            val endTime = Instant.now()
            val startTime = endTime.minus(30, ChronoUnit.MINUTES)

            val request = ReadRecordsRequest(
                recordType = HeartRateRecord::class,
                timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
            )

            val response = healthConnectClient.readRecords(request)

            if (response.records.isEmpty()) {
                return Result.failure(Exception("No heart rate data available for the last 10 hours"))
            }

            val mostRecentRecord = response.records.maxByOrNull { it.startTime }
                ?: return Result.failure(Exception("No valid heart rate records found"))

            val heartRate = mostRecentRecord.samples.first().beatsPerMinute
            Result.success(heartRate)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getOxygenSaturation(): Result<Double> {
        return try {
            val healthConnectClient = HealthConnectClient.getOrCreate(context)

            val endTime = Instant.now()
            val startTime = endTime.minus(30, ChronoUnit.MINUTES)

            val request = ReadRecordsRequest(
                recordType = OxygenSaturationRecord::class,
                timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
            )

            val response = healthConnectClient.readRecords(request)

            if (response.records.isEmpty()) {
                return Result.failure(Exception("No oxygen saturation data available for the last 30 minutes"))
            }

            val mostRecentRecord = response.records.maxByOrNull { it.time }
                ?: return Result.failure(Exception("No valid oxygen saturation records found"))

            val oxygenSaturationPercentage = mostRecentRecord.percentage
            Result.success(oxygenSaturationPercentage.value)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getStepsCount(): Result<Long> {
        return try {
            val healthConnectClient = HealthConnectClient.getOrCreate(context)

            val endTime = Instant.now()
            val startTime = endTime.minus(1, ChronoUnit.HOURS)

            val request = ReadRecordsRequest(
                recordType = StepsRecord::class,
                timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
            )

            val response = healthConnectClient.readRecords(request)
            if (response.records.isEmpty()) {
                return Result.failure(Exception("No steps count data available for the last hour"))
            }

            val totalSteps = response.records.sumOf { it.count }

            Result.success(totalSteps)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}