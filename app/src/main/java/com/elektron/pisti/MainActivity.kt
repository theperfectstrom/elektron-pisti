package com.elektron.pisti

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import com.elektron.pisti.update.UpdateDialog
import com.elektron.pisti.update.UpdateViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels()
    private val updates: UpdateViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                val state by viewModel.state.collectAsState()
                val settings by viewModel.settings.collectAsState()
                val stats by viewModel.stats.collectAsState()
                val screen by viewModel.screen.collectAsState()
                val canContinue by viewModel.canContinue.collectAsState()
                val update by updates.ui.collectAsState()
                val background = Color(settings.tableTheme.argb)
                // Ana menüde geri tuşu sistemin varsayılanıyla uygulamayı kapatır.
                BackHandler(enabled = screen != Screen.HOME, onBack = viewModel::back)
                // Güncelleme penceresi yalnızca ana menüde çıkar: oyunun ortasında araya girmesin.
                val pendingUpdate = update
                if (screen == Screen.HOME && pendingUpdate != null) {
                    UpdateDialog(
                        ui = pendingUpdate,
                        onDownload = updates::download,
                        onInstall = { updates.install(this@MainActivity) },
                        onDismiss = updates::dismiss,
                    )
                }
                when (screen) {
                    Screen.HOME -> HomeScreen(
                        state = state,
                        background = background,
                        canContinue = canContinue,
                        onContinue = viewModel::continueGame,
                        onNewGame = viewModel::newGame,
                        onSettings = viewModel::openSettings,
                        onStats = viewModel::openStats,
                        onAbout = viewModel::openAbout,
                    )
                    Screen.SETTINGS -> SettingsScreen(
                        settings = settings,
                        onChange = viewModel::updateSettings,
                        onNewGame = viewModel::newGame,
                        onClose = viewModel::back,
                    )
                    Screen.STATS -> StatsScreen(
                        stats = stats,
                        background = background,
                        onReset = viewModel::resetStats,
                        onBack = viewModel::back,
                    )
                    Screen.ABOUT -> AboutScreen(
                        versionName = appVersion(),
                        background = background,
                        onBack = viewModel::back,
                    )
                    Screen.GAME -> GameScreen(
                        state = state,
                        settings = settings,
                        actions = GameActions(
                            onPlay = viewModel::play,
                            onNextRound = viewModel::nextRound,
                            onNewGame = viewModel::newGame,
                            onHome = viewModel::openHome,
                            onOpenSettings = viewModel::openSettings,
                        ),
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updates.onResume()
    }

    private fun appVersion(): String =
        packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
}
