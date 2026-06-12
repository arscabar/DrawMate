package com.drawingmate.presentation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.drawingmate.presentation.auth.AuthScreen
import com.drawingmate.presentation.auth.AuthUiState
import com.drawingmate.presentation.auth.AuthViewModel
import com.drawingmate.presentation.canvas.CanvasScreen
import com.drawingmate.presentation.canvas.CanvasViewModel
import com.drawingmate.presentation.main.MainScreen
import com.drawingmate.presentation.main.MainViewModel
import com.drawingmate.presentation.calendar.CalendarScreen
import com.drawingmate.presentation.calendar.CalendarViewModel
import com.drawingmate.presentation.ui.theme.DrawingMateTheme
import com.drawingmate.presentation.update.UpdateDialog
import com.drawingmate.util.UpdateManager
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import com.drawingmate.BuildConfig

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var updateManager: UpdateManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        updateManager.checkForUpdate(BuildConfig.VERSION_CODE)

        setContent {
            DrawingMateTheme {
                val updateState by updateManager.updateState.collectAsState()

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxSize()) {
                        val navController = rememberNavController()
                    val authViewModel: AuthViewModel = hiltViewModel()

                    val authUiState by authViewModel.uiState.collectAsState()

                    LaunchedEffect(authUiState) {
                        if (authUiState is AuthUiState.Authenticated && navController.currentDestination?.route != "auth") {
                            navController.navigate("auth") {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = "auth"
                    ) {
                        composable("auth") {
                            AuthScreen(
                                viewModel = authViewModel,
                                onCoupled = {
                                    navController.navigate("main") {
                                        popUpTo("auth") { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable("main") {
                            if (authUiState is AuthUiState.Coupled) {
                                val coupleState = authUiState as AuthUiState.Coupled
                                val mainViewModel: MainViewModel = hiltViewModel()
                                MainScreen(
                                    viewModel = mainViewModel,
                                    user = coupleState.user,
                                    couple = coupleState.couple,
                                    onDrawMissionClick = {
                                        navController.navigate("canvas/mission")
                                    },
                                    onDrawQuizClick = {
                                        navController.navigate("canvas/quiz")
                                    },
                                    onCalendarClick = {
                                        navController.navigate("calendar")
                                    },
                                    onDisconnectClick = {
                                        authViewModel.disconnect()
                                        navController.navigate("auth") {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    }
                                )
                            } else {
                                LaunchedEffect(Unit) {
                                    navController.navigate("auth") {
                                        popUpTo(0) { inclusive = true }
                                    }
                                }
                            }
                        }

                        composable("canvas/{mode}") { backStackEntry ->
                            if (authUiState is AuthUiState.Coupled) {
                                val mode = backStackEntry.arguments?.getString("mode") ?: "mission"
                                val coupleState = authUiState as AuthUiState.Coupled
                                val canvasViewModel: CanvasViewModel = hiltViewModel()
                                
                                LaunchedEffect(mode) {
                                    canvasViewModel.setQuizMode(mode == "quiz")
                                }
                                
                                CanvasScreen(
                                    viewModel = canvasViewModel,
                                    userId = coupleState.user.uid,
                                    coupleId = coupleState.couple.id,
                                    onBack = {
                                        navController.popBackStack()
                                    }
                                )
                            } else {
                                LaunchedEffect(Unit) {
                                    navController.navigate("auth") {
                                        popUpTo(0) { inclusive = true }
                                    }
                                }
                            }
                        }

                        composable("calendar") {
                            if (authUiState is AuthUiState.Coupled) {
                                val coupleState = authUiState as AuthUiState.Coupled
                                val calendarViewModel: CalendarViewModel = hiltViewModel()
                                CalendarScreen(
                                    viewModel = calendarViewModel,
                                    user = coupleState.user,
                                    couple = coupleState.couple,
                                    onBackClick = { navController.popBackStack() }
                                )
                            }
                        }
                    }

                    // Update Overlay
                    UpdateDialog(
                        updateState = updateState,
                        onDownloadClick = { url -> updateManager.startDownload(url) },
                        onInstallClick = { uri: android.net.Uri -> updateManager.installApk(uri) },
                        onDismiss = { updateManager.resetState() }
                    )
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        updateManager.unregisterReceiver()
    }
}
