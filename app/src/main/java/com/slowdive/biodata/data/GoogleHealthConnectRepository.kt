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
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GoogleHealthConnectRepository @Inject constructor(
    @ApplicationContext private val context: Context
) : HealthRepository {

    override suspend fun getHeartRate(): Result<Long> {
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

    override suspend fun getOxygenSaturation(): Result<Double> {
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

    override suspend fun getStepsCount(): Result<Long> {
        return try {
            val healthConnectClient = HealthConnectClient.getOrCreate(context)

            val endTime = Instant.now()
            val startTime = endTime.minus(24, ChronoUnit.HOURS)

            val request = ReadRecordsRequest(
                recordType = StepsRecord::class,
                timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
            )

            val response = healthConnectClient.readRecords(request)
            if (response.records.isEmpty()) {
                return Result.failure(Exception("No steps count data available for the last 24 hours"))
            }

            val totalSteps = response.records.sumOf { it.count }

            Result.success(totalSteps)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getMonthAverageHeartRate(): Result<Long> {
        return try {
            val healthConnectClient = HealthConnectClient.getOrCreate(context)

            val endTime = Instant.now()
            val startTime = endTime.minus(30, ChronoUnit.DAYS)

            val request = ReadRecordsRequest(
                recordType = HeartRateRecord::class,
                timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
            )

            val response = healthConnectClient.readRecords(request)

            if (response.records.isEmpty()) {
                return Result.failure(Exception("No heart rate data available for the last month"))
            }

            val allSamples = response.records.flatMap { it.samples }

            val totalBeatsPerMinute = allSamples.sumOf { it.beatsPerMinute }
            val averageHeartRate = totalBeatsPerMinute / allSamples.size

            Result.success(averageHeartRate)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getMonthAverageOxygenSaturation(): Result<Double> {
        return try {
            val healthConnectClient = HealthConnectClient.getOrCreate(context)

            val endTime = Instant.now()
            val startTime = endTime.minus(30, ChronoUnit.DAYS)

            val request = ReadRecordsRequest(
                recordType = OxygenSaturationRecord::class,
                timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
            )

            val response = healthConnectClient.readRecords(request)

            if (response.records.isEmpty()) {
                return Result.failure(Exception("No oxygen saturation data available for the last 30 minutes"))
            }

            val records = response.records
            val totalPercentage = records.sumOf { it.percentage.value }
            val averagePercentage = totalPercentage.div(records.size)

            Result.success(averagePercentage)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getMonthAverageStepsCount(): Result<Long> {
        return try {
            val healthConnectClient = HealthConnectClient.getOrCreate(context)

            val endTime = Instant.now()
            val startTime = endTime.minus(30, ChronoUnit.DAYS)

            val request = ReadRecordsRequest(
                recordType = StepsRecord::class,
                timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
            )

            val response = healthConnectClient.readRecords(request)

            if (response.records.isEmpty()) {
                return Result.failure(Exception("No steps count data available for last month"))
            }

            val stepsByDay = response.records.groupBy {
                val localDate = it.startTime.atZone(ZoneId.systemDefault()).toLocalDate()
                localDate.toString()
            }
            val dailyTotals = stepsByDay.mapValues { (_, records) -> records.sumOf { it.count } }
            val totalSteps = dailyTotals.values.sum()
            val daysWithData = dailyTotals.size

            if (daysWithData == 0) {
                return Result.failure(Exception("No valid step count data found"))
            }
            val averageStepsPerDay = totalSteps / daysWithData

            Result.success(averageStepsPerDay)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

