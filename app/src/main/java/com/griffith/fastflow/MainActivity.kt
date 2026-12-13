package com.griffith.fastflow

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.griffith.fastflow.data.FastFlowDatabaseHelper
import com.griffith.fastflow.data.FastingSession
import com.griffith.fastflow.ui.screens.DashboardScreen
import com.griffith.fastflow.ui.screens.HistoryScreen
import com.griffith.fastflow.ui.screens.MovementScreen
import com.griffith.fastflow.ui.screens.SettingsScreen
import com.griffith.fastflow.ui.theme.FastFlowTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FastFlowTheme {
                FastFlowApp()
            }
        }
    }
}

@Composable
fun FastFlowApp() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val dbHelper = remember { FastFlowDatabaseHelper(context) }
    val scope = rememberCoroutineScope()

    // SharedPreferences
    val prefs: SharedPreferences = remember {
        context.getSharedPreferences("fastflow_preferences", Context.MODE_PRIVATE)
    }

    // Schedule preference
    var selectedSchedule by remember {
        mutableStateOf(prefs.getString("fasting_schedule", "16:8") ?: "16:8")
    }

    // Active fasting state (persisted)
    var isFasting by remember {
        mutableStateOf(prefs.getBoolean("is_fasting", false))
    }
    var fastStartTime by remember {
        mutableStateOf(prefs.getLong("fast_start_time", 0L))
    }
    var activeGoalSeconds by remember {
        mutableStateOf(prefs.getLong("active_goal_seconds", 0L))
    }

    // Prevent duplicate saves
    var isSaving by remember { mutableStateOf(false) }

    // List of all saved fasting sessions (newest first)
    var sessions by remember { mutableStateOf<List<FastingSession>>(emptyList()) }

    // Load previously saved sessions when the app starts
    LaunchedEffect(Unit) {
        sessions = withContext(Dispatchers.IO) {
            dbHelper.getAllSessions()
        }
    }

    NavHost(
        navController = navController,
        startDestination = "dashboard"
    ) {
        composable("dashboard") {
            DashboardScreen(
                onNavigateToHistory = { navController.navigate("history") },
                onNavigateToSettings = { navController.navigate("settings") },
                onNavigateToMovement = { navController.navigate("movement") },
                isFasting = isFasting,
                startTime = fastStartTime,
                activeGoalSeconds = activeGoalSeconds,
                selectedSchedule = selectedSchedule,
                isSaving = isSaving,
                onStartFast = { startTimestamp, goalSeconds ->
                    isFasting = true
                    fastStartTime = startTimestamp
                    activeGoalSeconds = goalSeconds
                    prefs.edit()
                        .putBoolean("is_fasting", true)
                        .putLong("fast_start_time", startTimestamp)
                        .putLong("active_goal_seconds", goalSeconds)
                        .apply()
                },
                onStopFast = { session ->
                    if (isSaving) return@DashboardScreen
                    isSaving = true
                    scope.launch {
                        try {
                            val insertedId = withContext(Dispatchers.IO) {
                                dbHelper.insertSession(session)
                            }
                            if (insertedId == -1L) {
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(context, "Failed to save fasting session", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                // Only clear active state after successful insertion
                                isFasting = false
                                fastStartTime = 0L
                                activeGoalSeconds = 0L
                                prefs.edit()
                                    .putBoolean("is_fasting", false)
                                    .putLong("fast_start_time", 0L)
                                    .putLong("active_goal_seconds", 0L)
                                    .apply()

                                // Refresh sessions list
                                sessions = withContext(Dispatchers.IO) {
                                    dbHelper.getAllSessions()
                                }
                            }
                        } catch (e: Exception) {
                            withContext(Dispatchers.Main) {
                                Toast.makeText(context, "Error saving session: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                        } finally {
                            isSaving = false
                        }
                    }
                }
            )
        }
        composable("history") {
            HistoryScreen(
                onBack = { navController.popBackStack() },
                sessions = sessions
            )
        }
        composable("settings") {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                selectedSchedule = selectedSchedule,
                onScheduleChanged = { newSchedule ->
                    selectedSchedule = newSchedule
                    prefs.edit().putString("fasting_schedule", newSchedule).apply()
                }
            )
        }
        composable("movement") {
            MovementScreen(
                onBack = { navController.popBackStack() },
                isFasting = isFasting,
                startTime = fastStartTime,
                activeGoalSeconds = activeGoalSeconds
            )
        }
    }
}