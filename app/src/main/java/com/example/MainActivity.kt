package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.ArenaScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.theme.NeonPolyTheme
import com.example.ui.viewmodel.GameEngineViewModel

const val ROUTE_LOBBY = "lobby"
const val ROUTE_ARENA = "arena"
const val ROUTE_HISTORY = "history"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NeonPolyTheme {
                val navController = rememberNavController()
                val viewModel: GameEngineViewModel = viewModel()

                val savedMatch by viewModel.savedMatchSummary.collectAsStateWithLifecycle()
                val matchHistory by viewModel.matchHistory.collectAsStateWithLifecycle()
                val gameState by viewModel.gameState.collectAsStateWithLifecycle()
                val cameraState by viewModel.cameraState.collectAsStateWithLifecycle()
                val selectedTileIndex by viewModel.selectedTileIndex.collectAsStateWithLifecycle()
                val diceAnim by viewModel.diceAnim.collectAsStateWithLifecycle()
                val tokenHop by viewModel.tokenHop.collectAsStateWithLifecycle()
                val burstFxList by viewModel.burstFxList.collectAsStateWithLifecycle()
                val autoFollow by viewModel.autoFollowCamera.collectAsStateWithLifecycle()
                val soundEnabled by viewModel.soundEnabled.collectAsStateWithLifecycle()
                val bgmEnabled by viewModel.bgmEnabled.collectAsStateWithLifecycle()

                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_RESUME -> viewModel.onAppForegroundChanged(true)
                            Lifecycle.Event.ON_PAUSE -> viewModel.onAppForegroundChanged(false)
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_LOBBY
                ) {
                    composable(ROUTE_LOBBY) {
                        LobbyScreen(
                            savedMatch = savedMatch,
                            bgmEnabled = bgmEnabled,
                            soundEnabled = soundEnabled,
                            onToggleBgm = viewModel::toggleBgm,
                            onToggleSound = viewModel::toggleSound,
                            onResumeMatch = {
                                viewModel.resumeSavedMatch {
                                    navController.navigate(ROUTE_ARENA) {
                                        launchSingleTop = true
                                    }
                                }
                            },
                            onStartMatch = { config ->
                                viewModel.startNewMatch(config)
                                navController.navigate(ROUTE_ARENA) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenHistory = {
                                navController.navigate(ROUTE_HISTORY) {
                                    launchSingleTop = true
                                }
                            }
                        )
                    }

                    composable(ROUTE_ARENA) {
                        BackHandler {
                            viewModel.leaveArena()
                            navController.popBackStack()
                        }
                        val activeGame = gameState
                        if (activeGame != null) {
                            ArenaScreen(
                                gameState = activeGame,
                                cameraState = cameraState,
                                selectedTileIndex = selectedTileIndex,
                                diceAnim = diceAnim,
                                tokenHop = tokenHop,
                                burstFxList = burstFxList,
                                autoFollowCamera = autoFollow,
                                bgmEnabled = bgmEnabled,
                                soundEnabled = soundEnabled,
                                onCameraTransform = viewModel::updateCameraOrbit,
                                onResetCamera = viewModel::resetCamera,
                                onToggleTopView = viewModel::toggleTopView,
                                onToggleAutoFollow = viewModel::toggleAutoFollow,
                                onToggleBgm = viewModel::toggleBgm,
                                onToggleSound = viewModel::toggleSound,
                                onSelectTile = viewModel::selectTile,
                                onConfirmPassHandoff = viewModel::confirmPassHandoff,
                                onRollDice = viewModel::rollDice,
                                onBuyProperty = viewModel::buyProperty,
                                onUpgradeTile = viewModel::upgradeTile,
                                onToggleMortgage = viewModel::toggleMortgage,
                                onBuyShares = viewModel::buyShares,
                                onSellShares = viewModel::sellShares,
                                onConvertNcrToAec = viewModel::convertNcrToAec,
                                onConvertAecToNcr = viewModel::convertAecToNcr,
                                onEndTurn = viewModel::endTurn,
                                onTogglePause = viewModel::togglePause,
                                onFinishByNetWorth = viewModel::finishMatchNowByNetWorth,
                                onExitToLobby = {
                                    viewModel.leaveArena()
                                    navController.popBackStack()
                                }
                            )
                        }
                    }

                    composable(ROUTE_HISTORY) {
                        HistoryScreen(
                            history = matchHistory,
                            onClearHistory = viewModel::clearHistory,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
