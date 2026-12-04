package com.example.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.model.AssistantStatus
import com.example.ui.model.TohidRoutes
import com.example.ui.model.TohidUiViewModel
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.CameraVisionScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SideMenuDrawerContent
import com.example.ui.screens.ToolWorkspaceScreen
import com.example.ui.screens.VoiceAssistantScreen
import kotlinx.coroutines.launch

@Composable
fun TohidAiApp(
    viewModel: TohidUiViewModel = viewModel()
) {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val rawRoute = navBackStackEntry?.destination?.route ?: TohidRoutes.HOME
    val currentRoute = if (rawRoute.startsWith(TohidRoutes.TOOL_PREFIX)) {
        val toolArg = navBackStackEntry?.arguments?.getString("toolId").orEmpty()
        TohidRoutes.toolRoute(toolArg)
    } else {
        rawRoute
    }

    val openDrawer: () -> Unit = {
        scope.launch { drawerState.open() }
    }

    val navigateTo: (String) -> Unit = { route ->
        scope.launch { drawerState.close() }
        if (currentRoute != route) {
            navController.navigate(route) {
                popUpTo(TohidRoutes.HOME) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val navigateBackToHome: () -> Unit = {
        if (!navController.popBackStack()) {
            navController.navigate(TohidRoutes.HOME) {
                launchSingleTop = true
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = true,
        drawerContent = {
            SideMenuDrawerContent(
                currentRoute = currentRoute,
                onSelectRoute = navigateTo,
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        NavHost(
            navController = navController,
            startDestination = TohidRoutes.HOME,
            enterTransition = {
                fadeIn(tween(220)) + slideIntoContainer(
                    AnimatedContentTransitionScope.SlideDirection.Start,
                    tween(240)
                )
            },
            exitTransition = {
                fadeOut(tween(180))
            },
            popEnterTransition = {
                fadeIn(tween(220))
            },
            popExitTransition = {
                fadeOut(tween(180)) + slideOutOfContainer(
                    AnimatedContentTransitionScope.SlideDirection.End,
                    tween(240)
                )
            }
        ) {
            composable(TohidRoutes.HOME) {
                HomeScreen(
                    uiState = uiState,
                    onOpenMenu = openDrawer,
                    onCycleAiMode = viewModel::cycleAiMode,
                    onToggleVoiceState = viewModel::toggleVoiceStateOnHome,
                    onOpenVoiceScreen = { navigateTo(TohidRoutes.VOICE) },
                    onOpenCameraScreen = { navigateTo(TohidRoutes.CAMERA_VISION) },
                    onOpenChatScreen = { navigateTo(TohidRoutes.CHAT) },
                    onToggleSleep = viewModel::toggleSleepMode,
                    onStopAssistant = viewModel::stopAssistant,
                    onCycleStatusPreview = viewModel::toggleVoiceStateOnHome
                )
            }

            composable(TohidRoutes.CHAT) {
                ChatScreen(
                    uiState = uiState,
                    onBackClick = navigateBackToHome,
                    onMenuClick = openDrawer,
                    onOpenVoiceScreen = { navigateTo(TohidRoutes.VOICE) },
                    onOpenCameraScreen = { navigateTo(TohidRoutes.CAMERA_VISION) },
                    onInputChange = viewModel::updateChatInput,
                    onSendMessage = viewModel::sendPreviewMessage
                )
            }

            composable(TohidRoutes.VOICE) {
                VoiceAssistantScreen(
                    uiState = uiState,
                    onBackClick = navigateBackToHome,
                    onMenuClick = openDrawer,
                    onSelectStatus = viewModel::setAssistantStatus,
                    onStopVoice = {
                        viewModel.stopAssistant()
                        navigateBackToHome()
                    }
                )
            }

            composable(TohidRoutes.CAMERA_VISION) {
                CameraVisionScreen(
                    uiState = uiState,
                    onBackClick = navigateBackToHome,
                    onMenuClick = openDrawer,
                    onSelectVisionMode = viewModel::selectVisionMode,
                    onCaptureClick = viewModel::triggerVisionCapturePreview,
                    onQuestionChange = viewModel::updateVisionQuestion,
                    onAskVisionClick = {
                        val prompt = uiState.visionQuestion.ifBlank {
                            "Analyze captured ${uiState.selectedVisionMode} frame"
                        }
                        viewModel.updateChatInput(prompt)
                        viewModel.updateVisionQuestion("")
                        navigateTo(TohidRoutes.CHAT)
                    }
                )
            }

            composable(TohidRoutes.NOTES) {
                NotesScreen(
                    uiState = uiState,
                    onBackClick = navigateBackToHome,
                    onMenuClick = openDrawer,
                    onSearchChange = viewModel::updateNoteSearch,
                    onSelectCategory = viewModel::selectNoteCategory,
                    onAddNote = viewModel::addNote
                )
            }

            composable(TohidRoutes.SETTINGS) {
                SettingsScreen(
                    uiState = uiState,
                    viewModel = viewModel,
                    onBackClick = navigateBackToHome,
                    onMenuClick = openDrawer,
                    onOpenAbout = { navigateTo(TohidRoutes.ABOUT) }
                )
            }

            composable(TohidRoutes.ABOUT) {
                AboutScreen(
                    onBackClick = navigateBackToHome,
                    onMenuClick = openDrawer
                )
            }

            composable(
                route = "${TohidRoutes.TOOL_PREFIX}{toolId}",
                arguments = listOf(navArgument("toolId") { type = NavType.StringType })
            ) { entry ->
                val toolId = entry.arguments?.getString("toolId").orEmpty()
                ToolWorkspaceScreen(
                    toolId = toolId,
                    onBackClick = navigateBackToHome,
                    onMenuClick = openDrawer
                )
            }
        }
    }
}
