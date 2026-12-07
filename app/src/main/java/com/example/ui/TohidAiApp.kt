package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.termux.TermuxConstants
import com.example.ui.model.MicPermissionState
import com.example.ui.model.TohidRoutes
import com.example.ui.model.TohidUiViewModel
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AndroidAppBuilderScreen
import com.example.ui.screens.CameraVisionScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SideMenuDrawerContent
import com.example.ui.screens.TermuxPowerScreen
import com.example.ui.screens.VoiceAssistantScreen
import com.example.ui.screens.WebSearchScreen
import com.example.ui.screens.WebsiteBuilderScreen
import com.example.ui.theme.DeepAmethyst
import com.example.ui.theme.HindSiliguriFontFamily
import com.example.ui.theme.NeonPink
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun TohidAiApp(
    viewModel: TohidUiViewModel = viewModel(
        factory = TohidUiViewModel.provideFactory(LocalContext.current)
    )
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current

    val navController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val hasMicPermission: () -> Boolean = {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    val shouldShowMicRationale: () -> Boolean = {
        activity != null && ActivityCompat.shouldShowRequestPermissionRationale(
            activity,
            Manifest.permission.RECORD_AUDIO
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onMicPermissionRequestResult(
            granted = granted,
            shouldShowRationale = shouldShowMicRationale()
        )
    }

    val termuxPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        viewModel.refreshTermuxEnvironment()
    }

    val triggerVoiceMic: () -> Unit = {
        viewModel.onVoiceMicTriggered(
            hasMicPermission = hasMicPermission(),
            shouldShowRationale = shouldShowMicRationale(),
            onRequestPermission = {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        )
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.syncMicPermissionState(
                        granted = hasMicPermission(),
                        shouldShowRationale = shouldShowMicRationale()
                    )
                    viewModel.refreshTtsVoices()
                    viewModel.refreshTermuxEnvironment()
                }
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP -> {
                    viewModel.onAppBackgrounded()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: TohidRoutes.HOME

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
                    onVoiceMicClick = triggerVoiceMic,
                    onOpenVoiceScreen = { navigateTo(TohidRoutes.VOICE) },
                    onOpenCameraScreen = { navigateTo(TohidRoutes.CAMERA_VISION) },
                    onOpenChatScreen = { navigateTo(TohidRoutes.CHAT) },
                    onToggleSleep = viewModel::toggleSleepMode,
                    onStopAssistant = viewModel::stopAssistant,
                    onDismissVoiceError = viewModel::clearVoiceError
                )
            }

            composable(TohidRoutes.CHAT) {
                ChatScreen(
                    uiState = uiState,
                    onBackClick = navigateBackToHome,
                    onMenuClick = openDrawer,
                    onOpenVoiceScreen = { navigateTo(TohidRoutes.VOICE) },
                    onOpenCameraScreen = { navigateTo(TohidRoutes.CAMERA_VISION) },
                    onOpenSettings = { navigateTo(TohidRoutes.SETTINGS) },
                    onInputChange = viewModel::updateChatInput,
                    onSendMessage = viewModel::sendMessage,
                    onRetryMessage = viewModel::retryMessage,
                    onNewConversation = viewModel::startNewConversation,
                    onSelectConversation = viewModel::selectConversation,
                    onDeleteConversation = viewModel::deleteConversation,
                    onClearConversation = viewModel::clearActiveConversation,
                    onToggleAutoSpeak = viewModel::setAutoSpeakResponses,
                    onStopSpeaking = viewModel::stopAssistant,
                    onDismissError = viewModel::dismissChatError
                )
            }

            composable(TohidRoutes.VOICE) {
                VoiceAssistantScreen(
                    uiState = uiState,
                    onBackClick = navigateBackToHome,
                    onMenuClick = openDrawer,
                    onMicClick = triggerVoiceMic,
                    onPauseResumeSpeech = viewModel::pauseOrResumeVoiceSpeech,
                    onCycleRecognitionLanguage = viewModel::cycleVoiceRecognitionLanguage,
                    onToggleContinuousMode = viewModel::setContinuousConversationEnabled,
                    onOpenSettings = { navigateTo(TohidRoutes.SETTINGS) },
                    onStopVoice = viewModel::stopAssistant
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

            composable(TohidRoutes.WEB_SEARCH) {
                WebSearchScreen(
                    state = uiState.webSearch,
                    onBackClick = navigateBackToHome,
                    onMenuClick = openDrawer,
                    onQueryChange = viewModel::updateWebSearchQuery,
                    onRunGeminiResearch = viewModel::runWebSearchSynthesis,
                    onOpenBrowserSearch = {
                        val q = uiState.webSearch.query.trim()
                        if (q.isNotEmpty()) {
                            val searchUri = Uri.parse(
                                "https://www.google.com/search?q=${Uri.encode(q)}"
                            )
                            val browserIntent = Intent(Intent.ACTION_VIEW, searchUri)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            runCatching { context.startActivity(browserIntent) }
                        }
                    },
                    onSendToTermux = {
                        val q = uiState.webSearch.query.trim()
                        val notes = uiState.webSearch.synthesisOutput.take(800)
                        val task = if (notes.isNotBlank()) {
                            "Based on research for \"$q\":\n$notes\n\nPrepare and verify the required files/packages in Termux."
                        } else {
                            q
                        }
                        viewModel.analyzeAndPlanTermuxTask(task)
                        navigateTo(TohidRoutes.TERMUX_POWER)
                    }
                )
            }

            composable(TohidRoutes.TERMUX_POWER) {
                TermuxPowerScreen(
                    agentState = uiState.termuxAgent,
                    onBackClick = navigateBackToHome,
                    onMenuClick = openDrawer,
                    onRefreshEnvironment = viewModel::refreshTermuxEnvironment,
                    onRequestTermuxPermission = {
                        termuxPermissionLauncher.launch(TermuxConstants.PERMISSION_RUN_COMMAND)
                    },
                    onOpenTermuxApp = viewModel::openTermuxApp,
                    onInstallTermux = viewModel::openTermuxInstallPage,
                    onInstructionChange = viewModel::updateTermuxInstruction,
                    onWorkdirChange = viewModel::updateTermuxWorkdir,
                    onToggleBackgroundCapture = viewModel::toggleTermuxBackgroundCapture,
                    onToggleAutoAnalyzeErrors = viewModel::toggleTermuxAutoAnalyzeErrors,
                    onAnalyzeAndPlan = { viewModel.analyzeAndPlanTermuxTask() },
                    onPendingCommandChange = viewModel::updatePendingTermuxCommand,
                    onApproveAndExecuteCurrentStep = viewModel::approveAndExecuteCurrentTermuxStep,
                    onRejectCurrentStep = viewModel::rejectCurrentTermuxStep,
                    onResetWorkflow = viewModel::resetTermuxWorkflow
                )
            }

            composable(TohidRoutes.WEBSITE_BUILDER) {
                WebsiteBuilderScreen(
                    state = uiState.websiteBuilder,
                    onBackClick = navigateBackToHome,
                    onMenuClick = openDrawer,
                    onProjectNameChange = viewModel::updateWebsiteProjectName,
                    onTargetDirectoryChange = viewModel::updateWebsiteDirectory,
                    onSelectStack = viewModel::selectWebsiteStack,
                    onPromptChange = viewModel::updateWebsitePrompt,
                    onGenerateBlueprint = viewModel::generateWebsiteBlueprint,
                    onCreateAndRunInTermux = {
                        val instruction = viewModel.buildWebsiteTermuxInstruction()
                        viewModel.analyzeAndPlanTermuxTask(instruction)
                        navigateTo(TohidRoutes.TERMUX_POWER)
                    },
                    onSaveToNotes = {
                        viewModel.saveWebsiteBlueprintToNotes()
                        navigateTo(TohidRoutes.NOTES)
                    }
                )
            }

            composable(TohidRoutes.ANDROID_APP_BUILDER) {
                AndroidAppBuilderScreen(
                    state = uiState.androidAppBuilder,
                    onBackClick = navigateBackToHome,
                    onMenuClick = openDrawer,
                    onAppNameChange = viewModel::updateAndroidAppName,
                    onPackageNameChange = viewModel::updateAndroidPackageName,
                    onTargetDirectoryChange = viewModel::updateAndroidDirectory,
                    onSelectTemplate = viewModel::selectAndroidTemplate,
                    onPromptChange = viewModel::updateAndroidPrompt,
                    onGenerateSpec = viewModel::generateAndroidAppSpec,
                    onBuildApkInTermux = {
                        val instruction = viewModel.buildAndroidTermuxInstruction()
                        viewModel.analyzeAndPlanTermuxTask(instruction)
                        navigateTo(TohidRoutes.TERMUX_POWER)
                    },
                    onSaveToNotes = {
                        viewModel.saveAndroidSpecToNotes()
                        navigateTo(TohidRoutes.NOTES)
                    }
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
        }
    }

    if (uiState.showMicRationaleDialog) {
        val isPermanentDenial = uiState.micPermissionState == MicPermissionState.PERMANENTLY_DENIED
        AlertDialog(
            onDismissRequest = viewModel::dismissMicRationaleDialog,
            containerColor = DeepAmethyst,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            modifier = Modifier.testTag("mic_permission_dialog"),
            title = {
                Text(
                    text = if (isPermanentDenial) {
                        "মাইক্রোফোন অনুমতি চালু করুন"
                    } else {
                        "মাইক্রোফোন অনুমতি প্রয়োজন"
                    },
                    fontFamily = HindSiliguriFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (isPermanentDenial) {
                        "আপনি আগে মাইক্রোফোন অনুমতি স্থায়ীভাবে বন্ধ করেছিলেন। কণ্ঠে কথা বলতে App Settings > Permissions থেকে Microphone চালু করুন।"
                    } else {
                        "বাংলা ও ইংরেজিতে আপনার কণ্ঠ শুনে উত্তর দেওয়ার জন্য TOHID AI-এর শুধুমাত্র কথা বলার সময় মাইক্রোফোন অনুমতি প্রয়োজন।"
                    },
                    fontFamily = HindSiliguriFontFamily
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.dismissMicRationaleDialog()
                        if (isPermanentDenial) {
                            val settingsIntent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null)
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            runCatching { context.startActivity(settingsIntent) }
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonPink),
                    modifier = Modifier.testTag("mic_permission_confirm_button")
                ) {
                    Text(
                        text = if (isPermanentDenial) "Settings খুলুন" else "অনুমতি দিন",
                        fontFamily = HindSiliguriFontFamily,
                        color = Color.White
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::dismissMicRationaleDialog,
                    modifier = Modifier.testTag("mic_permission_dismiss_button")
                ) {
                    Text(
                        text = "বাতিল",
                        fontFamily = HindSiliguriFontFamily,
                        color = TextSecondary
                    )
                }
            }
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
