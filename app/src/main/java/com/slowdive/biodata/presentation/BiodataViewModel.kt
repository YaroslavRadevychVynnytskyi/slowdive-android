package com.slowdive.biodata.presentation

import android.app.Application
import android.content.Intent
import androidx.activity.result.ActivityResultLauncher
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.slowdive.biodata.data.HealthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for the Biodata screen that handles biomedical data
 */
@HiltViewModel
class BiodataViewModel @Inject constructor(
    private val application: Application,
    private val healthRepository: HealthRepository
) : ViewModel() {

    private val _stepsCount = MutableStateFlow(0)
    val stepsCount: StateFlow<Int> = _stepsCount

    private val _heartRate = MutableStateFlow(0)
    val heartRate: StateFlow<Int> = _heartRate

    private val _bloodOxygenLevel = MutableStateFlow(98)
    val bloodOxygenLevel: StateFlow<Int> = _bloodOxygenLevel

    private val _permissionRequestAvailable = MutableStateFlow<Intent?>(null)
    val permissionRequestAvailable: StateFlow<Intent?> = _permissionRequestAvailable

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val PERMISSIONS = setOf(
        HealthPermission.getReadPermission(HeartRateRecord::class),
        HealthPermission.getReadPermission(OxygenSaturationRecord::class),
        HealthPermission.getReadPermission(StepsRecord::class)
    )

    init {
        startPeriodicSync()
    }

    private fun startPeriodicSync() {
        viewModelScope.launch {
            while (true) {
                syncAllData()
                delay(30 * 60 * 1000L) // 30 minutes
            }
        }
    }

    fun syncAllData() {
        syncStepsCount()
        syncHeartRate()
        syncOxygenSaturation()
    }

    fun syncHeartRate() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            try {
                healthRepository.getHeartRate()
                    .onSuccess { rate ->
                        _heartRate.value = rate.toInt()
                    }
                    .onFailure { error ->
                        _errorMessage.value = error.message
                    }
            } catch (e: Exception) {
                _errorMessage.value = "Error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun syncOxygenSaturation() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            try {
                healthRepository.getOxygenSaturation()
                    .onSuccess { rate ->
                        _bloodOxygenLevel.value = rate.toInt()
                    }
                    .onFailure { error ->
                        _errorMessage.value = error.message
                    }
            } catch (e: Exception) {
                _errorMessage.value = "Error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun syncStepsCount() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            try {
                healthRepository.getStepsCount()
                    .onSuccess { steps ->
                        _stepsCount.value = steps.toInt()
                    }
                    .onFailure { error ->
                        _errorMessage.value = error.message
                    }
            } catch (e: Exception) {
                _errorMessage.value = "Error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }
} 