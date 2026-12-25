package com.maiavision.data

import android.content.Context
import android.graphics.Rect
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "maia_overlay_prefs")

enum class EngineMode(val label: String) {
    AUTO("Auto Hybrid"),
    CLOUD_FIRST("Cloud First"),
    OFFLINE_ONLY("Offline Only");

    companion object {
        fun fromString(value: String?): EngineMode =
            entries.firstOrNull { it.name == value } ?: AUTO
    }
}

enum class BotPlayMode(val label: String) {
    MY_SIDE("My Side"),
    WHITE("White Only"),
    BLACK("Black Only"),
    BOTH("Bot vs Bot");

    companion object {
        fun fromString(value: String?): BotPlayMode =
            entries.firstOrNull { it.name == value } ?: MY_SIDE
    }
}

enum class BotEngineStyle(val label: String) {
    HYBRID("Maia + Guard"),
    MAIA_HUMAN("Maia Human"),
    STOCKFISH("Stockfish Max");

    companion object {
        fun fromString(value: String?): BotEngineStyle =
            entries.firstOrNull { it.name == value } ?: HYBRID
    }
}

enum class SpeedPreset(
    val shortLabel: String,
    val pollingMs: Int,
    val debounceMs: Long,
    val sfMoveTimeMs: Int,
    val sfDepth: Int
) {
    AUTO("Auto", 200, 100L, 240, 16),
    BULLET("Bullet", 130, 60L, 140, 14),
    BLITZ("Blitz", 200, 100L, 260, 16),
    RAPID("Rapid", 340, 160L, 550, 20);

    companion object {
        fun fromString(value: String?): SpeedPreset =
            entries.firstOrNull { it.name == value } ?: AUTO
    }
}

data class OverlayPreferences(
    val boardLeft: Int = 60,
    val boardTop: Int = 360,
    val boardRight: Int = 1020,
    val boardBottom: Int = 1320,
    val isCalibrated: Boolean = false,
    val isBoardFlipped: Boolean = false,
    val maiaElo1: Int = 1500,
    val maiaElo2: Int = 2100,
    val stockfishDepth: Int = 14,
    val stockfishMoveTimeMs: Int = 300,
    val useStockfishMoveTime: Boolean = true,
    val engineMode: EngineMode = EngineMode.AUTO,
    val speedPreset: SpeedPreset = SpeedPreset.AUTO,
    val pollingIntervalMs: Int = 250,
    val arrowOpacity: Float = 0.96f,
    val showMaia1: Boolean = true,
    val showMaia2: Boolean = true,
    val showStockfish: Boolean = true,
    val showEvalTags: Boolean = true,
    val showEvalBar: Boolean = true,
    val showThreatArrow: Boolean = true,
    val showHangingPieces: Boolean = true,
    val stealthDotMode: Boolean = false,
    val blunderVibrationEnabled: Boolean = true,
    val blunderShieldEnabled: Boolean = true,
    val maiaHumanLookahead: Boolean = true,
    val maiaProOpponentLock: Boolean = true,
    val maiaLookaheadCandidates: Int = 5,
    val maiaLookaheadPolicyPct: Int = 72,
    val stockfishFullStrength: Boolean = true,
    val stockfishCustomElo: Int = 3190,
    val maiaModelDownloadUrl: String = "",
    val classifierModelDownloadUrl: String = "",
    val botPlayMode: BotPlayMode = BotPlayMode.MY_SIDE,
    val botEngineStyle: BotEngineStyle = BotEngineStyle.HYBRID,
    val botMoveDelayMs: Int = 1200,
    val botBlunderGuard: Boolean = true,
    val botHumanVariation: Boolean = true,
    val botAutoStartNewGame: Boolean = false,
    val bulletTurboMode: Boolean = false,
    val botHumanEnhance: Boolean = true,
    val botInstantMoveAnim: Boolean = false,
    val botOpeningBookEnabled: Boolean = true,
    val botHumanTimeManagement: Boolean = true,
    // Non-persisted runtime hints computed from live game/bot state
    val botActiveForEngine: Boolean = false,
    val bulletBotFastPath: Boolean = false
) {
    fun boardRect(): Rect = Rect(boardLeft, boardTop, boardRight, boardBottom)
}

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val BOARD_LEFT = intPreferencesKey("board_left")
        val BOARD_TOP = intPreferencesKey("board_top")
        val BOARD_RIGHT = intPreferencesKey("board_right")
        val BOARD_BOTTOM = intPreferencesKey("board_bottom")
        val IS_CALIBRATED = booleanPreferencesKey("is_calibrated")
        val IS_BOARD_FLIPPED = booleanPreferencesKey("is_board_flipped")
        val MAIA_ELO_1 = intPreferencesKey("maia_elo_1")
        val MAIA_ELO_2 = intPreferencesKey("maia_elo_2")
        val STOCKFISH_DEPTH = intPreferencesKey("stockfish_depth")
        val STOCKFISH_MOVETIME_MS = intPreferencesKey("stockfish_movetime_ms")
        val USE_STOCKFISH_MOVETIME = booleanPreferencesKey("use_stockfish_movetime")
        val ENGINE_MODE = stringPreferencesKey("engine_mode")
        val SPEED_PRESET = stringPreferencesKey("speed_preset")
        val POLLING_INTERVAL_MS = intPreferencesKey("polling_interval_ms")
        val ARROW_OPACITY = floatPreferencesKey("arrow_opacity")
        val SHOW_MAIA_1 = booleanPreferencesKey("show_maia_1")
        val SHOW_MAIA_2 = booleanPreferencesKey("show_maia_2")
        val SHOW_STOCKFISH = booleanPreferencesKey("show_stockfish")
        val SHOW_EVAL_TAGS = booleanPreferencesKey("show_eval_tags")
        val SHOW_EVAL_BAR = booleanPreferencesKey("show_eval_bar")
        val SHOW_THREAT_ARROW = booleanPreferencesKey("show_threat_arrow")
        val SHOW_HANGING_PIECES = booleanPreferencesKey("show_hanging_pieces")
        val STEALTH_DOT_MODE = booleanPreferencesKey("stealth_dot_mode")
        val BLUNDER_VIBRATION = booleanPreferencesKey("blunder_vibration")
        val BLUNDER_SHIELD = booleanPreferencesKey("blunder_shield")
        val MAIA_HUMAN_LOOKAHEAD = booleanPreferencesKey("maia_human_lookahead")
        val MAIA_PRO_OPPONENT_LOCK = booleanPreferencesKey("maia_pro_opponent_lock")
        val MAIA_LOOKAHEAD_CANDIDATES = intPreferencesKey("maia_lookahead_candidates")
        val MAIA_LOOKAHEAD_POLICY_PCT = intPreferencesKey("maia_lookahead_policy_pct")
        val SF_FULL_STRENGTH = booleanPreferencesKey("sf_full_strength")
        val SF_CUSTOM_ELO = intPreferencesKey("sf_custom_elo")
        val MAIA_DOWNLOAD_URL = stringPreferencesKey("maia_download_url")
        val CLASSIFIER_DOWNLOAD_URL = stringPreferencesKey("classifier_download_url")
        val BOT_PLAY_MODE = stringPreferencesKey("bot_play_mode")
        val BOT_ENGINE_STYLE = stringPreferencesKey("bot_engine_style")
        val BOT_MOVE_DELAY_MS = intPreferencesKey("bot_move_delay_ms")
        val BOT_BLUNDER_GUARD = booleanPreferencesKey("bot_blunder_guard")
        val BOT_HUMAN_VARIATION = booleanPreferencesKey("bot_human_variation")
        val BOT_AUTO_START_NEW_GAME = booleanPreferencesKey("bot_auto_start_new_game")
        val BULLET_TURBO_MODE = booleanPreferencesKey("bullet_turbo_mode")
        val BOT_HUMAN_ENHANCE = booleanPreferencesKey("bot_human_enhance")
        val BOT_INSTANT_MOVE_ANIM = booleanPreferencesKey("bot_instant_move_anim")
        val BOT_OPENING_BOOK = booleanPreferencesKey("bot_opening_book")
        val BOT_HUMAN_TIME_MANAGEMENT = booleanPreferencesKey("bot_human_time_management")
    }

    val preferencesFlow: Flow<OverlayPreferences> = context.dataStore.data.map { prefs ->
        OverlayPreferences(
            boardLeft = prefs[Keys.BOARD_LEFT] ?: 60,
            boardTop = prefs[Keys.BOARD_TOP] ?: 360,
            boardRight = prefs[Keys.BOARD_RIGHT] ?: 1020,
            boardBottom = prefs[Keys.BOARD_BOTTOM] ?: 1320,
            isCalibrated = prefs[Keys.IS_CALIBRATED] ?: false,
            isBoardFlipped = prefs[Keys.IS_BOARD_FLIPPED] ?: false,
            maiaElo1 = (prefs[Keys.MAIA_ELO_1] ?: 1500).coerceIn(600, 2600),
            maiaElo2 = (prefs[Keys.MAIA_ELO_2] ?: 2100).coerceIn(600, 2600),
            stockfishDepth = (prefs[Keys.STOCKFISH_DEPTH] ?: 14).coerceIn(6, 26),
            stockfishMoveTimeMs = (prefs[Keys.STOCKFISH_MOVETIME_MS] ?: 300).coerceIn(80, 5000),
            useStockfishMoveTime = prefs[Keys.USE_STOCKFISH_MOVETIME] ?: true,
            engineMode = EngineMode.fromString(prefs[Keys.ENGINE_MODE]),
            speedPreset = SpeedPreset.fromString(prefs[Keys.SPEED_PRESET]),
            pollingIntervalMs = (prefs[Keys.POLLING_INTERVAL_MS] ?: 250).coerceIn(120, 2000),
            arrowOpacity = (prefs[Keys.ARROW_OPACITY] ?: 0.96f).coerceIn(0.45f, 1.0f),
            showMaia1 = prefs[Keys.SHOW_MAIA_1] ?: true,
            showMaia2 = prefs[Keys.SHOW_MAIA_2] ?: true,
            showStockfish = prefs[Keys.SHOW_STOCKFISH] ?: true,
            showEvalTags = prefs[Keys.SHOW_EVAL_TAGS] ?: true,
            showEvalBar = prefs[Keys.SHOW_EVAL_BAR] ?: true,
            showThreatArrow = prefs[Keys.SHOW_THREAT_ARROW] ?: true,
            showHangingPieces = prefs[Keys.SHOW_HANGING_PIECES] ?: true,
            stealthDotMode = prefs[Keys.STEALTH_DOT_MODE] ?: false,
            blunderVibrationEnabled = prefs[Keys.BLUNDER_VIBRATION] ?: true,
            blunderShieldEnabled = prefs[Keys.BLUNDER_SHIELD] ?: true,
            maiaHumanLookahead = prefs[Keys.MAIA_HUMAN_LOOKAHEAD] ?: true,
            maiaProOpponentLock = prefs[Keys.MAIA_PRO_OPPONENT_LOCK] ?: true,
            maiaLookaheadCandidates = (prefs[Keys.MAIA_LOOKAHEAD_CANDIDATES] ?: 5).coerceIn(2, 5),
            maiaLookaheadPolicyPct = (prefs[Keys.MAIA_LOOKAHEAD_POLICY_PCT] ?: 72).coerceIn(55, 85),
            stockfishFullStrength = prefs[Keys.SF_FULL_STRENGTH] ?: true,
            stockfishCustomElo = (prefs[Keys.SF_CUSTOM_ELO] ?: 3190).coerceIn(1320, 3190),
            maiaModelDownloadUrl = prefs[Keys.MAIA_DOWNLOAD_URL] ?: "",
            classifierModelDownloadUrl = prefs[Keys.CLASSIFIER_DOWNLOAD_URL] ?: "",
            botPlayMode = BotPlayMode.fromString(prefs[Keys.BOT_PLAY_MODE]),
            botEngineStyle = BotEngineStyle.fromString(prefs[Keys.BOT_ENGINE_STYLE]),
            botMoveDelayMs = (prefs[Keys.BOT_MOVE_DELAY_MS] ?: 1200).coerceIn(50, 5000),
            botBlunderGuard = prefs[Keys.BOT_BLUNDER_GUARD] ?: true,
            botHumanVariation = prefs[Keys.BOT_HUMAN_VARIATION] ?: true,
            botAutoStartNewGame = prefs[Keys.BOT_AUTO_START_NEW_GAME] ?: false,
            bulletTurboMode = prefs[Keys.BULLET_TURBO_MODE] ?: false,
            botHumanEnhance = prefs[Keys.BOT_HUMAN_ENHANCE] ?: true,
            botInstantMoveAnim = prefs[Keys.BOT_INSTANT_MOVE_ANIM] ?: false,
            botOpeningBookEnabled = prefs[Keys.BOT_OPENING_BOOK] ?: true,
            botHumanTimeManagement = prefs[Keys.BOT_HUMAN_TIME_MANAGEMENT] ?: true
        )
    }

    suspend fun saveBoardCalibration(rect: Rect, isFlipped: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BOARD_LEFT] = rect.left
            prefs[Keys.BOARD_TOP] = rect.top
            prefs[Keys.BOARD_RIGHT] = rect.right
            prefs[Keys.BOARD_BOTTOM] = rect.bottom
            prefs[Keys.IS_CALIBRATED] = true
            prefs[Keys.IS_BOARD_FLIPPED] = isFlipped
        }
    }

    suspend fun setBoardFlipped(flipped: Boolean) {
        context.dataStore.edit { it[Keys.IS_BOARD_FLIPPED] = flipped }
    }

    suspend fun setMaiaElos(elo1: Int, elo2: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.MAIA_ELO_1] = elo1.coerceIn(600, 2600)
            prefs[Keys.MAIA_ELO_2] = elo2.coerceIn(600, 2600)
        }
    }

    suspend fun setStockfishConfig(depth: Int, moveTimeMs: Int, useMoveTime: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.STOCKFISH_DEPTH] = depth.coerceIn(6, 26)
            prefs[Keys.STOCKFISH_MOVETIME_MS] = moveTimeMs.coerceIn(80, 5000)
            prefs[Keys.USE_STOCKFISH_MOVETIME] = useMoveTime
        }
    }

    suspend fun setEngineMode(mode: EngineMode) {
        context.dataStore.edit { it[Keys.ENGINE_MODE] = mode.name }
    }

    suspend fun setSpeedPreset(preset: SpeedPreset) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SPEED_PRESET] = preset.name
            if (preset != SpeedPreset.AUTO) {
                prefs[Keys.POLLING_INTERVAL_MS] = preset.pollingMs
                prefs[Keys.STOCKFISH_MOVETIME_MS] = preset.sfMoveTimeMs
                prefs[Keys.STOCKFISH_DEPTH] = preset.sfDepth
            }
        }
    }

    suspend fun setPollingIntervalMs(intervalMs: Int) {
        context.dataStore.edit { it[Keys.POLLING_INTERVAL_MS] = intervalMs.coerceIn(120, 2000) }
    }

    suspend fun setArrowOpacity(opacity: Float) {
        context.dataStore.edit { it[Keys.ARROW_OPACITY] = opacity.coerceIn(0.2f, 1.0f) }
    }

    suspend fun setArrowVisibility(
        showMaia1: Boolean? = null,
        showMaia2: Boolean? = null,
        showStockfish: Boolean? = null,
        showEvalTags: Boolean? = null,
        showEvalBar: Boolean? = null,
        showThreatArrow: Boolean? = null,
        showHangingPieces: Boolean? = null,
        stealthDotMode: Boolean? = null,
        blunderVibrationEnabled: Boolean? = null,
        blunderShieldEnabled: Boolean? = null,
        maiaHumanLookahead: Boolean? = null,
        maiaProOpponentLock: Boolean? = null,
        maiaLookaheadCandidates: Int? = null,
        maiaLookaheadPolicyPct: Int? = null,
        stockfishFullStrength: Boolean? = null,
        stockfishCustomElo: Int? = null
    ) {
        context.dataStore.edit { prefs ->
            showMaia1?.let { prefs[Keys.SHOW_MAIA_1] = it }
            showMaia2?.let { prefs[Keys.SHOW_MAIA_2] = it }
            showStockfish?.let { prefs[Keys.SHOW_STOCKFISH] = it }
            showEvalTags?.let { prefs[Keys.SHOW_EVAL_TAGS] = it }
            showEvalBar?.let { prefs[Keys.SHOW_EVAL_BAR] = it }
            showThreatArrow?.let { prefs[Keys.SHOW_THREAT_ARROW] = it }
            showHangingPieces?.let { prefs[Keys.SHOW_HANGING_PIECES] = it }
            stealthDotMode?.let { prefs[Keys.STEALTH_DOT_MODE] = it }
            blunderVibrationEnabled?.let { prefs[Keys.BLUNDER_VIBRATION] = it }
            blunderShieldEnabled?.let { prefs[Keys.BLUNDER_SHIELD] = it }
            maiaHumanLookahead?.let { prefs[Keys.MAIA_HUMAN_LOOKAHEAD] = it }
            maiaProOpponentLock?.let { prefs[Keys.MAIA_PRO_OPPONENT_LOCK] = it }
            maiaLookaheadCandidates?.let { prefs[Keys.MAIA_LOOKAHEAD_CANDIDATES] = it.coerceIn(2, 5) }
            maiaLookaheadPolicyPct?.let { prefs[Keys.MAIA_LOOKAHEAD_POLICY_PCT] = it.coerceIn(55, 85) }
            stockfishFullStrength?.let { prefs[Keys.SF_FULL_STRENGTH] = it }
            stockfishCustomElo?.let { prefs[Keys.SF_CUSTOM_ELO] = it.coerceIn(1320, 3190) }
        }
    }

    suspend fun setBotConfig(
        botPlayMode: BotPlayMode? = null,
        botEngineStyle: BotEngineStyle? = null,
        botMoveDelayMs: Int? = null,
        botBlunderGuard: Boolean? = null,
        botHumanVariation: Boolean? = null,
        botAutoStartNewGame: Boolean? = null,
        bulletTurboMode: Boolean? = null,
        botHumanEnhance: Boolean? = null,
        botInstantMoveAnim: Boolean? = null,
        botOpeningBookEnabled: Boolean? = null,
        botHumanTimeManagement: Boolean? = null
    ) {
        context.dataStore.edit { prefs ->
            botPlayMode?.let { prefs[Keys.BOT_PLAY_MODE] = it.name }
            botEngineStyle?.let { prefs[Keys.BOT_ENGINE_STYLE] = it.name }
            botMoveDelayMs?.let { prefs[Keys.BOT_MOVE_DELAY_MS] = it.coerceIn(50, 5000) }
            botBlunderGuard?.let { prefs[Keys.BOT_BLUNDER_GUARD] = it }
            botHumanVariation?.let { prefs[Keys.BOT_HUMAN_VARIATION] = it }
            botAutoStartNewGame?.let { prefs[Keys.BOT_AUTO_START_NEW_GAME] = it }
            bulletTurboMode?.let { prefs[Keys.BULLET_TURBO_MODE] = it }
            botHumanEnhance?.let { prefs[Keys.BOT_HUMAN_ENHANCE] = it }
            botInstantMoveAnim?.let { prefs[Keys.BOT_INSTANT_MOVE_ANIM] = it }
            botOpeningBookEnabled?.let { prefs[Keys.BOT_OPENING_BOOK] = it }
            botHumanTimeManagement?.let { prefs[Keys.BOT_HUMAN_TIME_MANAGEMENT] = it }
        }
    }

    suspend fun applyFullBotConfig(config: OverlayPreferences) {
        setBotConfig(
            botPlayMode = config.botPlayMode,
            botEngineStyle = config.botEngineStyle,
            botMoveDelayMs = config.botMoveDelayMs,
            botBlunderGuard = config.botBlunderGuard,
            botHumanVariation = config.botHumanVariation,
            botAutoStartNewGame = config.botAutoStartNewGame,
            bulletTurboMode = config.bulletTurboMode,
            botHumanEnhance = config.botHumanEnhance,
            botInstantMoveAnim = config.botInstantMoveAnim,
            botOpeningBookEnabled = config.botOpeningBookEnabled,
            botHumanTimeManagement = config.botHumanTimeManagement
        )
    }

    suspend fun setDownloadUrls(maiaUrl: String, classifierUrl: String) {
        fun cleanHttps(value: String): String {
            val trimmed = value.trim()
            require(trimmed.isEmpty() || trimmed.startsWith("https://", ignoreCase = true)) {
                "Model download URLs must use HTTPS"
            }
            return trimmed
        }
        val cleanMaia = cleanHttps(maiaUrl)
        val cleanClassifier = cleanHttps(classifierUrl)
        context.dataStore.edit { prefs ->
            prefs[Keys.MAIA_DOWNLOAD_URL] = cleanMaia
            prefs[Keys.CLASSIFIER_DOWNLOAD_URL] = cleanClassifier
        }
    }
}

