package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppTab
import com.example.ui.MainViewModel
import com.example.ui.components.TopNavyTabBar
import com.example.ui.screens.CompanyHistoryScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.InwardScreen
import com.example.ui.screens.OutwardScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CanvasLight
import com.example.ui.theme.NavyHeader
import com.example.ui.theme.RTEngineeringTheme
import com.example.ui.theme.RoseError

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        setContent {
            RTEngineeringTheme {
                RTEngineeringApp()
            }
        }
    }
}

@Composable
fun RTEngineeringApp(
    viewModel: MainViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var currentTab by rememberSaveable { mutableStateOf(AppTab.DASHBOARD) }
    val snackbarHostState = remember { SnackbarHostState() }

    BackHandler(enabled = currentTab != AppTab.DASHBOARD) {
        currentTab = AppTab.DASHBOARD
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            viewModel.clearMessages()
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        val err = uiState.errorMessage
        if (err != null) {
            snackbarHostState.showSnackbar(err, duration = SnackbarDuration.Long)
            viewModel.clearMessages()
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasLight),
        containerColor = CanvasLight,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
            ) { data ->
                val isError = uiState.errorMessage != null || data.visuals.message.contains("denied", ignoreCase = true) ||
                    data.visuals.message.contains("failed", ignoreCase = true)
                Snackbar(
                    snackbarData = data,
                    containerColor = if (isError) RoseError else NavyHeader,
                    contentColor = Color.White
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TopNavyTabBar(
                selectedTab = currentTab,
                onSelectTab = { currentTab = it }
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                Crossfade(targetState = currentTab, label = "tab_crossfade") { tab ->
                    when (tab) {
                        AppTab.DASHBOARD -> DashboardScreen(
                            uiState = uiState,
                            onNavigateToInward = { currentTab = AppTab.INWARD },
                            onNavigateToOutward = { currentTab = AppTab.OUTWARD },
                            onNavigateToHistory = { currentTab = AppTab.HISTORY }
                        )

                        AppTab.INWARD -> InwardScreen(
                            uiState = uiState,
                            onNavigateToOutward = { currentTab = AppTab.OUTWARD },
                            onToggleAutoUpload = viewModel::setAutoUploadOnSelect,
                            onPhotosSelected = viewModel::handleSelectedPhotos,
                            onUpdateDraft = viewModel::updateInwardDraft,
                            onSaveInward = viewModel::saveInwardDraft,
                            onAddCompany = { name, address, gstin ->
                                viewModel.addCompany(name, address, gstin)
                            },
                            onDeleteInward = viewModel::deleteInwardChallan,
                            onDismissAiNotice = viewModel::dismissAiNotice,
                            onShowError = viewModel::postError
                        )

                        AppTab.OUTWARD -> OutwardScreen(
                            uiState = uiState,
                            onNavigateToInward = { currentTab = AppTab.INWARD },
                            onCreateDispatch = viewModel::createOutwardDispatch,
                            onDeleteDispatch = viewModel::deleteOutwardDispatch,
                            onShowError = viewModel::postError
                        )

                        AppTab.HISTORY -> CompanyHistoryScreen(
                            uiState = uiState,
                            onNavigateToInward = { currentTab = AppTab.INWARD },
                            onNavigateToOutward = { currentTab = AppTab.OUTWARD },
                            onAddCompany = { name, address, gstin ->
                                viewModel.addCompany(name, address, gstin)
                            },
                            onPostMessage = viewModel::postMessage,
                            onShowError = viewModel::postError
                        )

                        AppTab.SETTINGS -> SettingsScreen(
                            uiState = uiState,
                            onNavigateToInward = { currentTab = AppTab.INWARD },
                            onNavigateToOutward = { currentTab = AppTab.OUTWARD },
                            onResetSampleData = viewModel::resetToSampleData,
                            onClearAllData = viewModel::clearAllData,
                            onPostMessage = viewModel::postMessage,
                            onShowError = viewModel::postError
                        )
                    }
                }
            }
        }
    }
}
