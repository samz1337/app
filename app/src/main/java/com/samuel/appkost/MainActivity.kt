package com.samuel.appkost

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import com.samuel.appkost.ui.screens.*
import com.samuel.appkost.ui.theme.MyApplicationTheme
import com.samuel.appkost.ui.viewmodel.AppViewModel
import kotlinx.coroutines.flow.collectLatest

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme {
        val viewModel: AppViewModel = viewModel()
        val snackbarHostState = remember { SnackbarHostState() }

        // Observe global snackbar message signals from ViewModel
        LaunchedEffect(Unit) {
          viewModel.snackbarMessage.collectLatest { msg ->
            snackbarHostState.showSnackbar(msg)
          }
        }

        val locationPerm by viewModel.locationPermission.collectAsState()
        val notificationPerm by viewModel.notificationPermission.collectAsState()
        val currentUser by viewModel.currentUser.collectAsState()

        val context = androidx.compose.ui.platform.LocalContext.current

        // System Permission Launcher directly on app start
        val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
            contract = androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
        ) { results ->
            val fineGranted = results[android.Manifest.permission.ACCESS_FINE_LOCATION] ?: false
            val coarseGranted = results[android.Manifest.permission.ACCESS_COARSE_LOCATION] ?: false
            val notifGranted = if (android.os.Build.VERSION.SDK_INT >= 33) {
                results[android.Manifest.permission.POST_NOTIFICATIONS] ?: false
            } else true

            if (fineGranted || coarseGranted) {
                viewModel.updatePermission("LOCATION", "GRANTED")
            } else {
                viewModel.updatePermission("LOCATION", "DENIED")
            }

            if (notifGranted) {
                viewModel.updatePermission("NOTIFICATION", "GRANTED")
            } else {
                viewModel.updatePermission("NOTIFICATION", "DENIED")
            }
        }

        // Trigger permission popups directly on app startup
        LaunchedEffect(Unit) {
            val permsToRequest = mutableListOf<String>()
            val fineGranted = androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.ACCESS_FINE_LOCATION
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            val coarseGranted = androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.ACCESS_COARSE_LOCATION
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED

            if (!fineGranted && !coarseGranted) {
                permsToRequest.add(android.Manifest.permission.ACCESS_FINE_LOCATION)
                permsToRequest.add(android.Manifest.permission.ACCESS_COARSE_LOCATION)
            } else {
                viewModel.updatePermission("LOCATION", "GRANTED")
            }

            if (android.os.Build.VERSION.SDK_INT >= 33) {
                val notifGranted = androidx.core.content.ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.POST_NOTIFICATIONS
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                if (!notifGranted) {
                    permsToRequest.add(android.Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    viewModel.updatePermission("NOTIFICATION", "GRANTED")
                }
            } else {
                viewModel.updatePermission("NOTIFICATION", "GRANTED")
            }

            if (permsToRequest.isNotEmpty()) {
                permissionLauncher.launch(permsToRequest.toTypedArray())
            }
        }

        // Custom stack-based navigation
        val screenStack = remember { mutableStateListOf<Screen>(Screen.Login) }

        // Sync stack with authentication state
        LaunchedEffect(currentUser) {
          val user = currentUser
          if (user != null) {
            screenStack.clear()
            when (user.role) {
              "ADMIN" -> screenStack.add(Screen.AdminHome)
              "PEMILIK" -> screenStack.add(Screen.OwnerHome)
              "PENYEWA" -> screenStack.add(Screen.TenantHome)
              else -> screenStack.add(Screen.Login)
            }
          } else {
            // If logged out, and we are on a dashboard/detail screen, go to login
            val current = screenStack.lastOrNull()
            if (current != null && current != Screen.WelcomePermissions && current != Screen.Login) {
              screenStack.clear()
              screenStack.add(Screen.Login)
            }
          }
        }

        // Populate stack directly with Login if empty and not logged in
        LaunchedEffect(Unit) {
          if (screenStack.isEmpty() && viewModel.currentUser.value == null) {
            screenStack.add(Screen.Login)
          }
        }

        val currentScreen = screenStack.lastOrNull() ?: Screen.Login

        // System back-button interception using BackHandler
        BackHandler(enabled = screenStack.size > 1) {
          screenStack.removeLast()
        }

        Scaffold(
          snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
          contentWindowInsets = WindowInsets(0, 0, 0, 0),
          modifier = Modifier.fillMaxSize()
        ) { innerPadding ->
          AnimatedContent(
            targetState = currentScreen,
            transitionSpec = {
              (fadeIn(animationSpec = tween(300)) + scaleIn(initialScale = 0.98f, animationSpec = tween(300)))
                .togetherWith(fadeOut(animationSpec = tween(150)))
            },
            label = "MainScreenTransition",
            modifier = Modifier.padding(innerPadding)
          ) { screen ->
            when (screen) {
              is Screen.WelcomePermissions -> {
                WelcomePermissionsScreen(
                  viewModel = viewModel,
                  onContinue = {
                    screenStack.clear()
                    screenStack.add(Screen.Login)
                  }
                )
              }
              is Screen.Login -> {
                LoginScreen(
                  viewModel = viewModel,
                  onNavigateTo = { s ->
                    screenStack.add(s)
                  }
                )
              }
              is Screen.TenantHome, is Screen.TenantKostDetail, is Screen.TenantChatDetail -> {
                TenantDashboard(
                  viewModel = viewModel,
                  currentScreen = screen,
                  onNavigateTo = { s ->
                    screenStack.add(s)
                  },
                  onBack = {
                    if (screenStack.size > 1) screenStack.removeLast()
                  }
                )
              }
              is Screen.OwnerHome, is Screen.OwnerAddKost, is Screen.OwnerChatDetail -> {
                OwnerDashboard(
                  viewModel = viewModel,
                  currentScreen = screen,
                  onNavigateTo = { s ->
                    screenStack.add(s)
                  },
                  onBack = {
                    if (screenStack.size > 1) screenStack.removeLast()
                  }
                )
              }
              is Screen.AdminHome -> {
                AdminDashboard(
                  viewModel = viewModel,
                  currentScreen = screen,
                  onNavigateTo = { s ->
                    screenStack.add(s)
                  },
                  onBack = {
                    if (screenStack.size > 1) screenStack.removeLast()
                  }
                )
              }
              is Screen.Profile -> {
                ProfileScreen(
                  viewModel = viewModel,
                  onBack = {
                    if (screenStack.size > 1) screenStack.removeLast()
                  }
                )
              }
              else -> {}
            }
          }
        }
      }
    }
  }
}

