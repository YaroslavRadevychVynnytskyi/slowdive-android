package com.slowdive.biodata.presentation

import android.app.Application
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.slowdive.biodata.data.HealthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Named

/**
 * ViewModel for the Biodata screen that handles biomedical data
 */
@HiltViewModel
class BiodataViewModel @Inject constructor(
    private val application: Application,
    @Named("googleHealthRepository") private val googleHealthConnectRepository: HealthRepository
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

    private val _isUsingMonthlyAverageHeartRate = MutableStateFlow(false)
    val isUsingMonthlyAverageHeartRate: StateFlow<Boolean> = _isUsingMonthlyAverageHeartRate

    private val _isUsingMonthlyAverageOxygen = MutableStateFlow(false)
    val isUsingMonthlyAverageOxygen: StateFlow<Boolean> = _isUsingMonthlyAverageOxygen

    private val _isUsingMonthlyAverageSteps = MutableStateFlow(false)
    val isUsingMonthlyAverageSteps: StateFlow<Boolean> = _isUsingMonthlyAverageSteps

    init {
        startPeriodicSync()
    }

    private fun startPeriodicSync() {
        viewModelScope.launch {
            while (true) {
                syncAllData()
                delay(30 * 60 * 1000L)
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
            _isUsingMonthlyAverageHeartRate.value = false

            try {
                googleHealthConnectRepository.getHeartRate()
                    .onSuccess { rate ->
                        _heartRate.value = rate.toInt()
                    }
                    .onFailure { error ->
                        googleHealthConnectRepository.getMonthAverageHeartRate()
                            .onSuccess { avgRate ->
                                _heartRate.value = avgRate.toInt()
                                _isUsingMonthlyAverageHeartRate.value = true
                            }
                            .onFailure { avgError ->
                                _errorMessage.value = "Failed to get heart rate data: ${avgError.message}"
                            }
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
            _isUsingMonthlyAverageOxygen.value = false

            try {
                googleHealthConnectRepository.getOxygenSaturation()
                    .onSuccess { rate ->
                        _bloodOxygenLevel.value = rate.toInt()
                    }
                    .onFailure { error ->
                        googleHealthConnectRepository.getMonthAverageOxygenSaturation()
                            .onSuccess { avgRate ->
                                _bloodOxygenLevel.value = avgRate.toInt()
                                _isUsingMonthlyAverageOxygen.value = true
                            }
                            .onFailure { avgError ->
                                _errorMessage.value = "Failed to get oxygen saturation data: ${avgError.message}"
                            }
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
            _isUsingMonthlyAverageSteps.value = false

            try {
                googleHealthConnectRepository.getStepsCount()
                    .onSuccess { steps ->
                        _stepsCount.value = steps.toInt()
                    }
                    .onFailure { error ->
                        // Fall back to monthly average
                        googleHealthConnectRepository.getMonthAverageStepsCount()
                            .onSuccess { avgSteps ->
                                _stepsCount.value = avgSteps.toInt()
                                _isUsingMonthlyAverageSteps.value = true
                            }
                            .onFailure { avgError ->
                                _errorMessage.value = "Failed to get steps data: ${avgError.message}"
                            }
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
