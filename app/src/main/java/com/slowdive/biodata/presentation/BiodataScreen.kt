package com.slowdive.biodata.presentation

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.slowdive.ui.theme.Purple40

private val PurpleAccent = Purple40
private val CardBackground = Color(0xFF1E1E2E)
private val MonthlyAverageColor = Color(0xFFFFAA00)

@Composable
fun BiodataScreen(
    viewModel: BiodataViewModel = hiltViewModel()
) {
    val scrollState = rememberScrollState()
    val stepsCount by viewModel.stepsCount.collectAsState()
    val heartRate by viewModel.heartRate.collectAsState()
    val bloodOxygenLevel by viewModel.bloodOxygenLevel.collectAsState()
    val permissionIntent by viewModel.permissionRequestAvailable.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isUsingMonthlyAverageHeartRate by viewModel.isUsingMonthlyAverageHeartRate.collectAsState()
    val isUsingMonthlyAverageOxygen by viewModel.isUsingMonthlyAverageOxygen.collectAsState()
    val isUsingMonthlyAverageSteps by viewModel.isUsingMonthlyAverageSteps.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    val oxygenSliderValue = (bloodOxygenLevel - 85f) / 15f

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.syncAllData()
        }
    }

    LaunchedEffect(permissionIntent) {
        permissionIntent?.let { intent ->
            permissionLauncher.launch(intent)
        }
    }

    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .padding(16.dp)
                    .verticalScroll(scrollState)
            ) {
                Text(
                    text = "Current biomedical data",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 24.dp)
                )

                BioMetricCardWithValue(
                    icon = Icons.Filled.DirectionsWalk,
                    title = "Steps count",
                    value = stepsCount.toString(),
                    unit = "steps",
                    isShowingAverage = isUsingMonthlyAverageSteps
                )

                Spacer(modifier = Modifier.height(16.dp))

                BioMetricCardWithValue(
                    icon = Icons.Filled.Favorite,
                    title = "Heart rate",
                    value = heartRate.toString(),
                    unit = "bpm",
                    isShowingAverage = isUsingMonthlyAverageHeartRate
                )

                Spacer(modifier = Modifier.height(16.dp))

                BioMetricCardWithSlider(
                    icon = Icons.Filled.Face,
                    title = "Blood oxygen level",
                    value = "$bloodOxygenLevel%",
                    secondaryValue = "$heartRate bpm",
                    sliderValue = oxygenSliderValue.coerceIn(0f, 1f),
                    isShowingAverage = isUsingMonthlyAverageOxygen
                )

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        viewModel.syncAllData()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PurpleAccent,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    enabled = !isLoading
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = Color.White
                        )
                    } else {
                        Text(
                            text = "Sync",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        )
    }
}

@Composable
fun BioMetricCard(
    icon: ImageVector,
    title: String,
    progressValue: Float,
    isShowingAverage: Boolean = false
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardBackground)
            .padding(16.dp)
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.padding(horizontal = 8.dp))
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium
                )

                if (isShowingAverage) {
                    Spacer(modifier = Modifier.weight(1f))
                    MonthlyAverageIndicator()
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                LinearProgressIndicator(
                    progress = progressValue,
                    color = PurpleAccent,
                    trackColor = Color(0xFF424242),
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )

                Text(
                    text = "${(progressValue * 100).toInt()}%",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(start = 16.dp)
                )
            }
        }
    }
}

@Composable
fun BioMetricCardWithValue(
    icon: ImageVector,
    title: String,
    value: String,
    unit: String,
    isShowingAverage: Boolean = false
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardBackground)
            .padding(16.dp)
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.padding(horizontal = 8.dp))
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium
                )

                if (isShowingAverage) {
                    Spacer(modifier = Modifier.weight(1f))
                    MonthlyAverageIndicator()
                }
            }

            Text(
                text = value,
                color = Color.White,
                fontSize = 60.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = unit,
                color = Color.White,
                fontSize = 16.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun BioMetricCardWithSlider(
    icon: ImageVector,
    title: String,
    value: String,
    secondaryValue: String,
    sliderValue: Float,
    isShowingAverage: Boolean = false
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardBackground)
            .padding(16.dp)
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.padding(horizontal = 8.dp))
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium
                )

                if (isShowingAverage) {
                    Spacer(modifier = Modifier.weight(1f))
                    MonthlyAverageIndicator()
                }
            }

            Text(
                text = value,
                color = Color.White,
                fontSize = 60.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = secondaryValue,
                color = Color.White,
                fontSize = 16.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
            )

            Slider(
                value = sliderValue,
                onValueChange = {  },
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = PurpleAccent,
                    inactiveTrackColor = Color(0xFF424242)
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun MonthlyAverageIndicator() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(MonthlyAverageColor.copy(alpha = 0.2f))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Info,
            contentDescription = "Monthly average",
            tint = MonthlyAverageColor,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.padding(horizontal = 4.dp))
        Text(
            text = "Monthly avg",
            color = MonthlyAverageColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}