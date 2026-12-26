package com.elektron.pisti

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val random = Random.Default
    private val store = SettingsStore(application)
    private val statsStore = StatsStore(application)
    private val feedback = FeedbackPlayer(application)
    private val _state = MutableStateFlow(Engine.newGame(random, GameSettings().length.target))
    private val _settings = MutableStateFlow(GameSettings())
    private val _stats = MutableStateFlow(Stats())
    private val _screen = MutableStateFlow(Screen.HOME)
    private val _canContinue = MutableStateFlow(false)
    private var settingsOpenedFrom = Screen.HOME
    private var botJob: Job? = null

    val state: StateFlow<GameState> = _state.asStateFlow()
    val settings: StateFlow<GameSettings> = _settings.asStateFlow()
    val stats: StateFlow<Stats> = _stats.asStateFlow()
    val screen: StateFlow<Screen> = _screen.asStateFlow()
    /** Ana menüde "Devam et" yalnız başlatılmış ve bitmemiş bir oyun varken görünür. */
    val canContinue: StateFlow<Boolean> = _canContinue.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) { store.load() }
            _stats.value = withContext(Dispatchers.IO) { statsStore.load() }
            _settings.value = saved
            // Ana menüdeyken ses/titreşim çalmasın diye doğrudan atanır; oyun "Yeni oyun" ile başlar.
            _state.value = Engine.newGame(random, saved.length.target)
        }
    }

    /** Pişti'de her kart oynanabilir; yalnızca sıranın oyuncuda olması gerekir. */
    fun play(card: Card) {
        val current = _state.value
        if (current.phase != Phase.PLAYING || current.turn != HUMAN_SEAT) return
        if (card !in current.hands[HUMAN_SEAT]) return
        setState(Engine.playCard(current, card))
        runBots()
    }

    fun nextRound() {
        setState(Engine.nextRound(_state.value, random))
        runBots()
    }

    fun newGame() {
        if (_canContinue.value) saveStats(_stats.value.afterAbandon())
        setState(Engine.newGame(random, _settings.value.length.target))
        _canContinue.value = true
        show(Screen.GAME)
    }

    fun continueGame() {
        if (_canContinue.value) show(Screen.GAME)
    }

    fun openSettings() {
        settingsOpenedFrom = _screen.value
        show(Screen.SETTINGS)
    }

    fun openAbout() {
        show(Screen.ABOUT)
    }

    fun openStats() {
        show(Screen.STATS)
    }

    fun resetStats() {
        saveStats(Stats())
    }

    private fun saveStats(stats: Stats) {
        _stats.value = stats
        statsStore.save(stats)
    }

    fun openHome() {
        show(Screen.HOME)
    }

    /** Geri tuşu ve ekranlardaki "Tamam" düğmesi; ana menüde çağrılmaz (orada geri uygulamayı kapatır). */
    fun back() {
        backTarget(_screen.value, settingsOpenedFrom)?.let(::show)
    }

    /** Oyun ekranı dışındayken rakip bekler; masaya dönülünce kaldığı yerden sürer. */
    private fun show(screen: Screen) {
        _screen.value = screen
        if (screen == Screen.GAME) runBots() else botJob?.cancel()
    }

    fun updateSettings(settings: GameSettings) {
        _settings.value = settings
        store.save(settings)
    }

    override fun onCleared() {
        feedback.release()
    }

    /** Durumu değiştirir ve geçişteki anları (sıra sende, pişti…) sesle/titreşimle bildirir. */
    private fun setState(new: GameState) {
        val old = _state.value
        _state.value = new
        if (new.phase == Phase.GAME_OVER) _canContinue.value = false
        val stats = _stats.value.afterTransition(old, new, _settings.value.difficulty)
        if (stats != _stats.value) saveStats(stats)
        for (event in feedbackEvents(old, new)) {
            playFeedback(event)
        }
    }

    private fun playFeedback(event: FeedbackEvent) {
        val wait = soundDelayMs(event, _settings.value.animationsOn)
        if (wait == 0L) {
            feedback.play(event, _settings.value)
            return
        }
        viewModelScope.launch {
            delay(wait)
            feedback.play(event, _settings.value)
        }
    }

    private fun runBots() {
        botJob?.cancel()
        if (_screen.value != Screen.GAME) return
        botJob = viewModelScope.launch {
            while (isActive && advanceOneStep()) {
                // Her adım kendi gecikmesini advanceOneStep içinde bekler.
            }
        }
    }

    /** Yığın toplanacaksa ya da sıra rakipteyse bir adım atar; insan sırasında false döner. */
    private suspend fun advanceOneStep(): Boolean {
        val current = _state.value
        val settings = _settings.value
        return when {
            current.phase == Phase.CAPTURING -> {
                // Alan kart yığının üstünde biraz durur: kimin neyle aldığı görülsün.
                delay(settings.speed.trickPauseMs)
                setState(Engine.collect(current))
                true
            }
            current.phase == Phase.PLAYING && current.turn == BOT_SEAT -> {
                delay(settings.speed.moveDelayMs)
                setState(Engine.playCard(current, Bot.chooseCard(current, settings.difficulty, random)))
                true
            }
            else -> false
        }
    }
}
