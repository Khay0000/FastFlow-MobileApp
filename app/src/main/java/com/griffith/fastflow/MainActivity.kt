package com.griffith.fastflow

import android.os.Bundle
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
                onSessionCompleted = { session ->
                    scope.launch {
                        val insertedId = withContext(Dispatchers.IO) {
                            dbHelper.insertSession(session)
                        }
                        if (insertedId == -1L) {
                            // Insertion failed – optionally show a message or log
                            // For now we simply skip updating the list
                        } else {
                            // Refresh the list from the database
                            sessions = withContext(Dispatchers.IO) {
                                dbHelper.getAllSessions()
                            }
                        }
                    }
                }
            )
        }
        composable("history") {
            val lastDuration = sessions.firstOrNull()?.duration ?: 0L
            val sessionCount = sessions.size

            HistoryScreen(
                onBack = { navController.popBackStack() },
                lastCompletedDuration = lastDuration,
                completedSessionCount = sessionCount
            )
        }
        composable("settings") {
            SettingsScreen(onBack = { navController.popBackStack() })
        }
        composable("movement") {
            MovementScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}