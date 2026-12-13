package com.griffith.fastflow.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.griffith.fastflow.SessionDetailActivity
import com.griffith.fastflow.data.FastingSession
import kotlinx.coroutines.delay

@Composable
fun DashboardScreen(
    onNavigateToHistory: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToMovement: () -> Unit,
    isFasting: Boolean,
    startTime: Long,
    activeGoalSeconds: Long,
    selectedSchedule: String,
    isSaving: Boolean,
    onStartFast: (Long, Long) -> Unit,
    onStopFast: (FastingSession) -> Unit
) {
    // Local elapsed counter (derived from the shared startTime while fasting)
    var elapsedSeconds by remember { mutableStateOf(0L) }

    // Needed to launch intents
    val context = LocalContext.current

    // Keep the timer updating while a fast is active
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

    // Convert total seconds into hours, minutes and seconds
    val hours = elapsedSeconds / 3600
    val minutes = (elapsedSeconds % 3600) / 60
    val seconds = elapsedSeconds % 60

    // Format as HH:MM:SS with leading zeros
    val formattedTime = String.format("%02d:%02d:%02d", hours, minutes, seconds)

    // Goal for the current fast: use the locked active goal while fasting,
    // otherwise the currently selected schedule
    val fastingHours = when (selectedSchedule) {
        "12:12" -> 12
        "14:10" -> 14
        "16:8" -> 16
        "18:6" -> 18
        else -> 16
    }
    val fastingGoalSeconds = if (isFasting && activeGoalSeconds > 0L) {
        activeGoalSeconds
    } else {
        fastingHours * 60 * 60L
    }
    val progress = (elapsedSeconds.toFloat() / fastingGoalSeconds).coerceIn(0f, 1f)
    val goalHoursLabel = (fastingGoalSeconds / 3600).toInt()

    // Additional progress calculations
    val remainingSeconds = (fastingGoalSeconds - elapsedSeconds).coerceAtLeast(0L)
    val remainingHours = remainingSeconds / 3600
    val remainingMinutes = (remainingSeconds % 3600) / 60
    val remainingSecs = remainingSeconds % 60
    val formattedRemaining = String.format("%02d:%02d:%02d", remainingHours, remainingMinutes, remainingSecs)
    val completionPercentage = progress * 100f
    val eatingHours = 24 - goalHoursLabel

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
            text = "FastFlow",
            style = MaterialTheme.typography.headlineLarge
        )

        Text(
            text = "Your fasting journey",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Fasting plan card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primary
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Your fasting plan",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "$goalHoursLabel:$eatingHours Intermittent fasting",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Fasting window",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                        )
                        Text(
                            text = "$goalHoursLabel hours",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Eating window",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                        )
                        Text(
                            text = "$eatingHours hours",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Timer card (full width)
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
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .heightIn(max = 250.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxSize(),
                        strokeWidth = 12.dp,
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = formattedTime,
                            fontSize = 40.sp,
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${goalHoursLabel}h goal",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isFasting) "Fasting in progress..." else "Ready to fast",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Remaining: $formattedRemaining",
                    style = MaterialTheme.typography.bodyLarge
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "%.1f%% complete".format(completionPercentage),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )

                if (progress >= 1f) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Goal achieved! Well done.",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Start / Stop button inside the card
                Button(
                    onClick = {
                        if (isSaving) return@Button
                        if (!isFasting) {
                            val now = System.currentTimeMillis()
                            val goal = fastingHours * 60 * 60L
                            onStartFast(now, goal)
                        } else {
                            val endTime = System.currentTimeMillis()
                            val durationSeconds = ((endTime - startTime) / 1000).coerceAtLeast(0L)
                            elapsedSeconds = durationSeconds

                            val session = FastingSession(
                                startTime = startTime,
                                endTime = endTime,
                                duration = durationSeconds,
                                goalDuration = fastingGoalSeconds,
                                goalAchieved = durationSeconds >= fastingGoalSeconds
                            )
                            onStopFast(session)
                        }
                    },
                    enabled = !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Text(if (isSaving) "Saving..." else if (isFasting) "Stop Fast" else "Start Fast")
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Your journey",
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Navigation cards – row 1
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            DashboardActionCard(
                title = "History",
                description = "Previous fasting sessions",
                onClick = onNavigateToHistory,
                modifier = Modifier.weight(1f)
            )
            DashboardActionCard(
                title = "Movement",
                description = "Monitor device movement",
                onClick = onNavigateToMovement,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Navigation cards – row 2
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            DashboardActionCard(
                title = "Session Details",
                description = "Explore your progress",
                onClick = {
                    val intent = Intent(context, SessionDetailActivity::class.java).apply {
                        putExtra("formattedTime", formattedTime)
                        putExtra("formattedRemaining", formattedRemaining)
                        putExtra("goalHours", goalHoursLabel)
                        putExtra("completionPercentage", completionPercentage.toInt())
                        putExtra("eatingHours", eatingHours)
                        putExtra("isFasting", isFasting)
                    }
                    context.startActivity(intent)
                },
                modifier = Modifier.weight(1f)
            )
            DashboardActionCard(
                title = "Share Progress",
                description = "Share your fasting journey",
                onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(
                            Intent.EXTRA_TEXT,
                            "I've been fasting for $formattedTime using FastFlow!"
                        )
                    }
                    context.startActivity(
                        Intent.createChooser(shareIntent, "Share your progress")
                    )
                },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Settings full width
        DashboardActionCard(
            title = "Settings",
            description = "Manage your fasting preferences",
            onClick = onNavigateToSettings,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun DashboardActionCard(
    title: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .heightIn(min = 110.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
        }
    }
}