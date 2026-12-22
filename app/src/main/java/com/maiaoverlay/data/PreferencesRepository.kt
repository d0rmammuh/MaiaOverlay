package com.maiaoverlay.data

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
    AUTO("Auto (Cloud + Offline)"),
    CLOUD_FIRST("Cloud First"),
    OFFLINE_ONLY("Offline Only");

    companion object {
        fun fromString(value: String?): EngineMode =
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
    val stockfishMoveTimeMs: Int = 450,
    val useStockfishMoveTime: Boolean = true,
    val engineMode: EngineMode = EngineMode.AUTO,
    val pollingIntervalMs: Int = 350,
    val arrowOpacity: Float = 0.85f,
    val showMaia1: Boolean = true,
    val showMaia2: Boolean = true,
    val showStockfish: Boolean = true,
    val showEvalTags: Boolean = true,
    val showEvalBar: Boolean = true,
    val showThreatArrow: Boolean = false,
    val maiaModelDownloadUrl: String = "",
    val classifierModelDownloadUrl: String = ""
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
        val POLLING_INTERVAL_MS = intPreferencesKey("polling_interval_ms")
        val ARROW_OPACITY = floatPreferencesKey("arrow_opacity")
        val SHOW_MAIA_1 = booleanPreferencesKey("show_maia_1")
        val SHOW_MAIA_2 = booleanPreferencesKey("show_maia_2")
        val SHOW_STOCKFISH = booleanPreferencesKey("show_stockfish")
        val SHOW_EVAL_TAGS = booleanPreferencesKey("show_eval_tags")
        val SHOW_EVAL_BAR = booleanPreferencesKey("show_eval_bar")
        val SHOW_THREAT_ARROW = booleanPreferencesKey("show_threat_arrow")
        val MAIA_DOWNLOAD_URL = stringPreferencesKey("maia_download_url")
        val CLASSIFIER_DOWNLOAD_URL = stringPreferencesKey("classifier_download_url")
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
            stockfishMoveTimeMs = (prefs[Keys.STOCKFISH_MOVETIME_MS] ?: 450).coerceIn(100, 5000),
            useStockfishMoveTime = prefs[Keys.USE_STOCKFISH_MOVETIME] ?: true,
            engineMode = EngineMode.fromString(prefs[Keys.ENGINE_MODE]),
            pollingIntervalMs = (prefs[Keys.POLLING_INTERVAL_MS] ?: 350).coerceIn(200, 2000),
            arrowOpacity = (prefs[Keys.ARROW_OPACITY] ?: 0.85f).coerceIn(0.2f, 1.0f),
            showMaia1 = prefs[Keys.SHOW_MAIA_1] ?: true,
            showMaia2 = prefs[Keys.SHOW_MAIA_2] ?: true,
            showStockfish = prefs[Keys.SHOW_STOCKFISH] ?: true,
            showEvalTags = prefs[Keys.SHOW_EVAL_TAGS] ?: true,
            showEvalBar = prefs[Keys.SHOW_EVAL_BAR] ?: true,
            showThreatArrow = prefs[Keys.SHOW_THREAT_ARROW] ?: false,
            maiaModelDownloadUrl = prefs[Keys.MAIA_DOWNLOAD_URL] ?: "",
            classifierModelDownloadUrl = prefs[Keys.CLASSIFIER_DOWNLOAD_URL] ?: ""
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
            prefs[Keys.STOCKFISH_MOVETIME_MS] = moveTimeMs.coerceIn(100, 5000)
            prefs[Keys.USE_STOCKFISH_MOVETIME] = useMoveTime
        }
    }

    suspend fun setEngineMode(mode: EngineMode) {
        context.dataStore.edit { it[Keys.ENGINE_MODE] = mode.name }
    }

    suspend fun setPollingIntervalMs(intervalMs: Int) {
        context.dataStore.edit { it[Keys.POLLING_INTERVAL_MS] = intervalMs.coerceIn(200, 2000) }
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
        showThreatArrow: Boolean? = null
    ) {
        context.dataStore.edit { prefs ->
            showMaia1?.let { prefs[Keys.SHOW_MAIA_1] = it }
            showMaia2?.let { prefs[Keys.SHOW_MAIA_2] = it }
            showStockfish?.let { prefs[Keys.SHOW_STOCKFISH] = it }
            showEvalTags?.let { prefs[Keys.SHOW_EVAL_TAGS] = it }
            showEvalBar?.let { prefs[Keys.SHOW_EVAL_BAR] = it }
            showThreatArrow?.let { prefs[Keys.SHOW_THREAT_ARROW] = it }
        }
    }

    suspend fun setDownloadUrls(maiaUrl: String, classifierUrl: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.MAIA_DOWNLOAD_URL] = maiaUrl.trim()
            prefs[Keys.CLASSIFIER_DOWNLOAD_URL] = classifierUrl.trim()
        }
    }
}
