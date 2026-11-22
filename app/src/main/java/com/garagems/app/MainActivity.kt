package com.garagems.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.garagems.app.ui.screens.AppShell
import com.garagems.app.ui.screens.LandingScreen
import com.garagems.app.ui.screens.LoginScreen
import com.garagems.app.ui.theme.GarageMSTheme
import com.garagems.app.viewmodel.GarageViewModel

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as GarageApplication
        val factory = GarageViewModel.Factory(app.repository, applicationContext.garageDataStore)

        setContent {
            val viewModel: GarageViewModel = viewModel(factory = factory)
            val darkMode by viewModel.darkMode.collectAsStateWithLifecycle()
            val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
            val authError by viewModel.authError.collectAsStateWithLifecycle()
            val isAuthLoading by viewModel.isAuthLoading.collectAsStateWithLifecycle()
            val syncState by viewModel.syncState.collectAsStateWithLifecycle()
            val windowSizeClass = calculateWindowSizeClass(this)

            var showLogin by rememberSaveable { mutableStateOf(false) }

            GarageMSTheme(darkTheme = darkMode) {
                val user = currentUser
                if (user != null) {
                    AppShell(
                        viewModel = viewModel,
                        currentUser = user,
                        widthSizeClass = windowSizeClass.widthSizeClass,
                        darkMode = darkMode,
                        onToggleDarkMode = viewModel::toggleDarkMode,
                        onLogout = {
                            viewModel.logout()
                            showLogin = true
                        }
                    )
                } else if (showLogin) {
                    LoginScreen(
                        isLoading = isAuthLoading,
                        errorMessage = authError,
                        syncState = syncState,
                        onLogin = viewModel::login,
                        onConnectServer = viewModel::connectWebappServer,
                        onDisconnectServer = viewModel::disconnectWebappServer,
                        onClearError = viewModel::clearAuthError,
                        onBack = { showLogin = false }
                    )
                } else {
                    LandingScreen(
                        onSignInClick = { showLogin = true }
                    )
                }
            }
        }
    }
}
