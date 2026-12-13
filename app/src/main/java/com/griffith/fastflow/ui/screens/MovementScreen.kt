package com.griffith.fastflow.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.sqrt

@Composable
fun MovementScreen(
    onBack: () -> Unit,
    isFasting: Boolean,
    startTime: Long,
    activeGoalSeconds: Long
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    var x by remember { mutableStateOf(0f) }
    var y by remember { mutableStateOf(0f) }
    var z by remember { mutableStateOf(0f) }
    var hasReceivedData by remember { mutableStateOf(false) }
    var registrationFailed by remember { mutableStateOf(false) }

    // Movement statistics during an active fast (current monitoring period only)
    var observedSeconds by remember { mutableStateOf(0L) }
    var movingSeconds by remember { mutableStateOf(0L) }

    // Elapsed fasting timer (same calculation as Dashboard)
    var elapsedSeconds by remember { mutableStateOf(0L) }

    // Reset counters when a new fasting session begins
    LaunchedEffect(startTime) {
        if (isFasting && startTime > 0L) {
            observedSeconds = 0L
            movingSeconds = 0L
        }
    }

    // Register sensor only while the screen is in the foreground
    DisposableEffect(lifecycleOwner, sensorManager, accelerometer) {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                if (event?.sensor?.type == Sensor.TYPE_ACCELEROMETER && event.values.size >= 3) {
                    x = event.values[0]
                    y = event.values[1]
                    z = event.values[2]
                    hasReceivedData = true
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {

            }
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    hasReceivedData = false
                    registrationFailed = false
                    if (accelerometer != null) {
                        val success = sensorManager.registerListener(
                            listener,
                            accelerometer,
                            SensorManager.SENSOR_DELAY_UI
                        )
                        if (!success) {
                            registrationFailed = true
                        }
                    } else {
                        registrationFailed = true
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    hasReceivedData = false
                    sensorManager.unregisterListener(listener)
                }
                else -> Unit
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            sensorManager.unregisterListener(listener)
        }
    }

    // Update elapsed fasting time
    LaunchedEffect(isFasting, startTime) {
        if (isFasting && startTime > 0L) {
            while (isFasting) {
                val rawElapsed = (System.currentTimeMillis() - startTime) / 1000
                elapsedSeconds = rawElapsed.coerceAtLeast(0L)
                delay(1000L)
            }
        } else {
            elapsedSeconds = 0L
        }
    }

    // Update movement statistics once
    LaunchedEffect(isFasting, hasReceivedData, registrationFailed) {
        if (isFasting && hasReceivedData && !registrationFailed) {
            while (isFasting && hasReceivedData && !registrationFailed) {
                delay(1000L)
                observedSeconds += 1
                val magnitude = sqrt(x * x + y * y + z * z)
                val intensity = abs(magnitude - 9.81f)
                if (intensity > 0.5f) {
                    movingSeconds += 1
                }
            }
        }
    }

    val magnitude = sqrt(x * x + y * y + z * z)
    val movementIntensity = abs(magnitude - 9.81f)
    val movementThreshold = 0.5f
    val isMoving = movementIntensity > movementThreshold
    val progress = (movementIntensity / 10f).coerceIn(0f, 1f)

    // Fasting progress for the session card
    val fastingProgress = if (activeGoalSeconds > 0L) {
        (elapsedSeconds.toFloat() / activeGoalSeconds).coerceIn(0f, 1f)
    } else 0f
    val goalHoursLabel = if (activeGoalSeconds > 0L) (activeGoalSeconds / 3600).toInt() else 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.systemBars)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Text(
            text = "Movement Tracker",
            style = MaterialTheme.typography.headlineLarge
        )

        Text(
            text = "Monitor your device movement",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Fasting session card
        if (isFasting && startTime > 0L) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Active Fast",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = String.format("%02d:%02d:%02d", elapsedSeconds / 3600, (elapsedSeconds % 3600) / 60, elapsedSeconds % 60),
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${goalHoursLabel}h goal",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    LinearProgressIndicator(
                        progress = { fastingProgress },
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Observed: ${observedSeconds}s  •  Moving: ${movingSeconds}s",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Statistics cover the current monitoring period only",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Text(
                    text = "Start a fast from the Dashboard to monitor movement during your session.",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(24.dp),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
        }

        when {
            accelerometer == null || registrationFailed -> {
                Text(
                    text = if (accelerometer == null)
                        "Accelerometer not available on this device"
                    else
                        "Failed to register accelerometer",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            !hasReceivedData -> {
                Text(
                    text = "Waiting for sensor data...",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            else -> {
                // Movement status card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (isMoving) "Moving" else "Still",
                            style = MaterialTheme.typography.headlineMedium,
                            color = if (isMoving) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Device movement status",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "%.2f m/s²".format(movementIntensity),
                            style = MaterialTheme.typography.headlineSmall
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "Movement intensity",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Live accelerometer readings",
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(modifier = Modifier.height(12.dp))

                // X, Y, Z readings in equal cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AxisCard(label = "X", value = x, modifier = Modifier.weight(1f))
                    AxisCard(label = "Y", value = y, modifier = Modifier.weight(1f))
                    AxisCard(label = "Z", value = z, modifier = Modifier.weight(1f))
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = onBack,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text("Back to Dashboard")
        }
    }
}

@Composable
private fun AxisCard(
    label: String,
    value: Float,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "%.2f".format(value),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )
            Text(
                text = "m/s²",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
        }
    }
}