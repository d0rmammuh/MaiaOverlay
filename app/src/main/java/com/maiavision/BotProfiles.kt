package com.maiavision

import android.content.SharedPreferences
import com.maiavision.data.BotEngineStyle
import com.maiavision.data.BotPlayMode
import org.json.JSONArray
import org.json.JSONObject

internal data class BotProfileSpec(
    val id: String,
    val title: String,
    val playMode: BotPlayMode = BotPlayMode.MY_SIDE,
    val engineStyle: BotEngineStyle = BotEngineStyle.HYBRID,
    val moveDelayMs: Int = 300,
    val blunderGuard: Boolean = true,
    val humanVariation: Boolean = true,
    val bulletTurbo: Boolean = false,
    val humanEnhance: Boolean = true,
    val instantAnim: Boolean = false,
    val openingBook: Boolean = true,
    val humanTimeManagement: Boolean = true,
    val useStockfish: Boolean = true,
    val isCustom: Boolean = false
)

internal object BotProfiles {
    val builtIns: List<BotProfileSpec> = listOf(
        BotProfileSpec(
            id = "bullet_human",
            title = "Bullet Human",
            engineStyle = BotEngineStyle.HYBRID,
            moveDelayMs = 160,
            blunderGuard = true,
            humanVariation = true,
            bulletTurbo = false,
            humanEnhance = true,
            instantAnim = true,
            openingBook = true,
            humanTimeManagement = true
        ),
        BotProfileSpec(
            id = "bullet_turbo",
            title = "Bullet Turbo",
            engineStyle = BotEngineStyle.HYBRID,
            moveDelayMs = 75,
            blunderGuard = true,
            humanVariation = false,
            bulletTurbo = true,
            humanEnhance = true,
            instantAnim = true,
            openingBook = true,
            humanTimeManagement = true
        ),
        BotProfileSpec(
            id = "blitz_safe",
            title = "Blitz Safe",
            engineStyle = BotEngineStyle.HYBRID,
            moveDelayMs = 700,
            blunderGuard = true,
            humanVariation = false,
            bulletTurbo = false,
            humanEnhance = true,
            instantAnim = false,
            openingBook = true,
            humanTimeManagement = true
        ),
        BotProfileSpec(
            id = "maia_pure",
            title = "Maia Pure (No Stockfish)",
            engineStyle = BotEngineStyle.MAIA_HUMAN,
            moveDelayMs = 320,
            blunderGuard = true,
            humanVariation = true,
            bulletTurbo = false,
            humanEnhance = true,
            instantAnim = true,
            openingBook = true,
            humanTimeManagement = true,
            useStockfish = false
        )
    )

    private const val CUSTOM_KEY = "custom_bot_profiles_json"

    fun loadCustom(sp: SharedPreferences): List<BotProfileSpec> {
        val raw = sp.getString(CUSTOM_KEY, null) ?: return emptyList()
        return decode(raw).take(8)
    }

    fun saveCustom(sp: SharedPreferences, profiles: List<BotProfileSpec>) {
        sp.edit().putString(CUSTOM_KEY, encode(profiles.take(8))).apply()
    }

    internal fun encode(profiles: List<BotProfileSpec>): String {
        val arr = JSONArray()
        profiles.filter { it.isCustom }.take(8).forEach { p ->
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("title", p.title.take(28))
                    .put("playMode", p.playMode.name)
                    .put("engineStyle", p.engineStyle.name)
                    .put("moveDelayMs", p.moveDelayMs.coerceIn(50, 5000))
                    .put("blunderGuard", p.blunderGuard)
                    .put("humanVariation", p.humanVariation)
                    .put("bulletTurbo", p.bulletTurbo)
                    .put("humanEnhance", p.humanEnhance)
                    .put("instantAnim", p.instantAnim)
                    .put("openingBook", p.openingBook)
                    .put("humanTimeManagement", p.humanTimeManagement)
                    .put("useStockfish", p.useStockfish)
            )
        }
        return arr.toString()
    }

    internal fun decode(raw: String): List<BotProfileSpec> = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until minOf(arr.length(), 8)) {
                val o = arr.optJSONObject(i) ?: continue
                val title = o.optString("title", "").trim().take(28)
                if (title.isEmpty()) continue
                add(
                    BotProfileSpec(
                        id = o.optString("id", "custom_$i").take(48),
                        title = title,
                        playMode = runCatching { BotPlayMode.valueOf(o.optString("playMode")) }.getOrDefault(BotPlayMode.MY_SIDE),
                        engineStyle = runCatching { BotEngineStyle.valueOf(o.optString("engineStyle")) }.getOrDefault(BotEngineStyle.HYBRID),
                        moveDelayMs = o.optInt("moveDelayMs", 300).coerceIn(50, 5000),
                        blunderGuard = o.optBoolean("blunderGuard", true),
                        humanVariation = o.optBoolean("humanVariation", true),
                        bulletTurbo = o.optBoolean("bulletTurbo", false),
                        humanEnhance = o.optBoolean("humanEnhance", true),
                        instantAnim = o.optBoolean("instantAnim", false),
                        openingBook = o.optBoolean("openingBook", true),
                        humanTimeManagement = o.optBoolean("humanTimeManagement", true),
                        useStockfish = o.optBoolean("useStockfish", true),
                        isCustom = true
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}
