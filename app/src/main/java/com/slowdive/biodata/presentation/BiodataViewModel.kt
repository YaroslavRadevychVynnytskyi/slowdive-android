package com.slowdive.biodata.presentation

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

/**
 * ViewModel for the Biodata screen that handles biomedical data
 */
@HiltViewModel
class BiodataViewModel @Inject constructor() : ViewModel() {

    private val _stressLevel = MutableStateFlow(0.4f)
    val stressLevel: StateFlow<Float> = _stressLevel

    private val _heartRate = MutableStateFlow(40)
    val heartRate: StateFlow<Int> = _heartRate

    private val _bloodOxygenLevel = MutableStateFlow(98)
    val bloodOxygenLevel: StateFlow<Int> = _bloodOxygenLevel

    fun syncBiodataWithServer() {
    }

    fun updateStressLevel(level: Float) {
        _stressLevel.value = level
    }
    
    fun updateHeartRate(rate: Int) {
        _heartRate.value = rate
    }
    
    fun updateBloodOxygenLevel(level: Int) {
        _bloodOxygenLevel.value = level
    }
} 