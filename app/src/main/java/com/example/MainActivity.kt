package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.DeveloperIntroScreen
import com.example.ui.screens.ModeSelectionScreen
import com.example.ui.screens.ReceiverModeScreen
import com.example.ui.screens.RemoteMainScreen
import com.example.ui.screens.SplashLogoScreen
import com.example.ui.theme.Tx20ProTheme
import com.example.viewmodel.LaunchStage
import com.example.viewmodel.RemoteViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Tx20ProTheme {
                val remoteViewModel: RemoteViewModel = viewModel()
                val uiState by remoteViewModel.uiState.collectAsStateWithLifecycle()

                AnimatedContent(
                    targetState = uiState.launchStage,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(480)) togetherWith fadeOut(animationSpec = tween(360))
                    },
                    label = "tx20_launch_flow"
                ) { stage ->
                    when (stage) {
                        LaunchStage.SPLASH_LOGO -> {
                            SplashLogoScreen(
                                onSkip = { remoteViewModel.advanceFromSplash() }
                            )
                        }
                        LaunchStage.DEVELOPER_INTRO -> {
                            BackHandler { remoteViewModel.proceedFromDeveloperIntro() }
                            DeveloperIntroScreen(
                                onContinue = { remoteViewModel.proceedFromDeveloperIntro() }
                            )
                        }
                        LaunchStage.MODE_SELECTION -> {
                            ModeSelectionScreen(
                                detectedIsTvBox = uiState.detectedIsTvBox,
                                onSelectMode = { remoteViewModel.selectOperatingMode(it) }
                            )
                        }
                        LaunchStage.REMOTE_MODE -> {
                            RemoteMainScreen(
                                uiState = uiState,
                                viewModel = remoteViewModel
                            )
                        }
                        LaunchStage.RECEIVER_MODE -> {
                            ReceiverModeScreen(
                                uiState = uiState,
                                viewModel = remoteViewModel
                            )
                        }
                    }
                }
            }
        }
    }
}
