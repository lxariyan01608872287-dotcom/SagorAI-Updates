package com.rajiya.ai.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.rajiya.ai.MainActivity
import com.rajiya.ai.state.RajiyaViewModel
import com.rajiya.ai.ui.screens.AboutScreen
import com.rajiya.ai.ui.screens.ChatScreen
import com.rajiya.ai.ui.screens.HomeScreen
import com.rajiya.ai.ui.screens.LicenseLockScreen
import com.rajiya.ai.ui.screens.MemoryScreen
import com.rajiya.ai.ui.screens.SettingsScreen
import com.rajiya.ai.ui.screens.VoiceScreen

enum class RajiyaRoute(val path: String) {
    HOME("home"),
    CHAT("chat"),
    VOICE_ASSISTANT("voice_assistant"),
    MEMORY("memory"),
    SETTINGS("settings"),
    ABOUT("about")
}

private fun NavHostController.navigateSingle(route: RajiyaRoute) {
    navigate(route.path) { launchSingleTop = true }
}

@Composable
fun RajiyaNavGraph(
    launchDestination: String? = null,
    launchNonce: Int = 0,
    sharedMediaUri: Uri? = null,
    sharedMediaNonce: Int = 0,
    vm: RajiyaViewModel = viewModel()
) {
    val navController = rememberNavController()
    val uiState by vm.uiState.collectAsState()
    val onBack: () -> Unit = { navController.popBackStack() }

    LaunchedEffect(sharedMediaNonce, sharedMediaUri) {
        if (sharedMediaUri != null) {
            vm.setPendingSharedUri(sharedMediaUri)
        }
    }

    LaunchedEffect(launchNonce, launchDestination) {
        when (launchDestination) {
            MainActivity.DEST_VOICE -> navController.navigateSingle(RajiyaRoute.VOICE_ASSISTANT)
            MainActivity.DEST_CHAT -> navController.navigateSingle(RajiyaRoute.CHAT)
        }
    }

    if (uiState.isAppLocked) {
        LicenseLockScreen(
            isChecking = uiState.isLicenseChecking,
            errorMessage = uiState.licenseError,
            onActivateLicense = vm::activateLicense
        )
        return
    }

    NavHost(
        navController = navController,
        startDestination = RajiyaRoute.HOME.path
    ) {
        composable(RajiyaRoute.HOME.path) {
            HomeScreen(
                uiState = uiState,
                onOpenVoice = { navController.navigateSingle(RajiyaRoute.VOICE_ASSISTANT) },
                onOpenChat = { navController.navigateSingle(RajiyaRoute.CHAT) },
                onOpenSettings = {
                    vm.clearSettingsMessages()
                    navController.navigateSingle(RajiyaRoute.SETTINGS)
                },
                onOpenMemory = { navController.navigateSingle(RajiyaRoute.MEMORY) },
                onOpenAbout = { navController.navigateSingle(RajiyaRoute.ABOUT) },
                onDismissUpdate = vm::dismissUpdateDialog
            )
        }
        composable(RajiyaRoute.SETTINGS.path) {
            SettingsScreen(
                uiState = uiState,
                onSaveApiKey = vm::saveApiKey,
                onTestConnection = vm::testConnection,
                onSelectModel = vm::selectModel,
                onSelectLiveModel = vm::selectLiveModel,
                onSelectVoiceName = vm::selectVoiceName,
                onSelectLanguage = vm::selectLanguage,
                onClearChatHistory = vm::clearChatHistory,
                onOpenAbout = { navController.navigateSingle(RajiyaRoute.ABOUT) },
                onBack = onBack
            )
        }
        composable(RajiyaRoute.CHAT.path) {
            ChatScreen(
                uiState = uiState,
                onSendMessage = vm::sendChatMessage,
                onRetryMessage = vm::retryFailedMessage,
                onToggleWebSearch = vm::toggleWebSearch,
                onClearChat = vm::clearChatHistory,
                onConsumeSharedUri = { vm.setPendingSharedUri(null) },
                onOpenSettings = {
                    vm.clearSettingsMessages()
                    navController.navigateSingle(RajiyaRoute.SETTINGS)
                },
                onBack = onBack
            )
        }
        composable(RajiyaRoute.VOICE_ASSISTANT.path) {
            VoiceScreen(
                uiState = uiState,
                onStartLiveSession = vm::startLiveSession,
                onStopLiveSession = vm::stopLiveSession,
                onInterruptSpeaking = vm::interruptSpeaking,
                onClearError = vm::clearVoiceError,
                onAppBackgrounded = vm::onAppBackgrounded,
                onOpenChat = { navController.navigateSingle(RajiyaRoute.CHAT) },
                onOpenSettings = {
                    vm.clearSettingsMessages()
                    navController.navigateSingle(RajiyaRoute.SETTINGS)
                },
                onBack = onBack
            )
        }
        composable(RajiyaRoute.MEMORY.path) {
            MemoryScreen(
                uiState = uiState,
                onAddMemory = vm::addMemory,
                onDeleteMemory = vm::deleteMemory,
                onAddRoutine = vm::addRoutine,
                onToggleRoutine = vm::toggleRoutine,
                onDeleteRoutine = vm::deleteRoutine,
                onBack = onBack
            )
        }
        composable(RajiyaRoute.ABOUT.path) {
            AboutScreen(onBack = onBack)
        }
    }
}
