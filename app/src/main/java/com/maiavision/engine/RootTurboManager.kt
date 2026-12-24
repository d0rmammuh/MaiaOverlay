package com.maiavision.engine

import android.os.Process
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * Maia Vision v20.2 — Optional Root Turbo Manager (Su).
 *
 * Provides safe, non-destructive OS-level performance optimizations on rooted Android devices
 * (e.g., OnePlus Pad 4 / Snapdragon 8 Elite Gen 5):
 * 1) Anti-Kill RAM Lock (`oom_score_adj = -500`) to keep large 79M ONNX models alive in RAM.
 * 2) Prime-Core CPU Pinning + Priority Boost (`taskset` upper performance cores + `renice -10`).
 * 3) 144Hz Refresh Rate Lock (`settings put system min/peak_refresh_rate`) with automatic restore on exit.
 *
 * Gracefully no-ops on non-rooted devices without crashing or blocking the UI thread.
 */
object RootTurboManager {
    private const val TAG = "RootTurboManager"

    @Volatile
    var isRootAvailable: Boolean? = null
        private set

    @Volatile
    private var savedMinRefreshRate: String? = null

    @Volatile
    private var savedPeakRefreshRate: String? = null

    @Volatile
    private var refreshRateLockedByUs: Boolean = false

    suspend fun checkRootAvailable(forceRecheck: Boolean = false): Boolean = withContext(Dispatchers.IO) {
        if (!forceRecheck && isRootAvailable != null) return@withContext isRootAvailable == true
        val out = runSuCommand("id", timeoutMs = 1500L)
        val ok = out != null && out.contains("uid=0")
        isRootAvailable = ok
        Log.i(TAG, "Root check: available=$ok")
        ok
    }

    suspend fun applyAntiKillRamLock(enabled: Boolean): Boolean = withContext(Dispatchers.IO) {
        if (!checkRootAvailable()) return@withContext false
        val pid = Process.myPid()
        val score = if (enabled) -500 else 0
        val res = runSuCommand("echo $score > /proc/$pid/oom_score_adj && cat /proc/$pid/oom_score_adj")
        val ok = res != null
        Log.i(TAG, "Anti-Kill RAM lock ($enabled, score=$score): ok=$ok")
        ok
    }

    suspend fun applyCpuPerformanceBoost(enabled: Boolean): Boolean = withContext(Dispatchers.IO) {
        if (!checkRootAvailable()) return@withContext false
        val pid = Process.myPid()
        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(2)
        val allMask = ((1L shl cores.coerceAtMost(30)) - 1L).toString(16)
        // Pin to upper half (Performance + Prime cores on big.LITTLE / Snapdragon 8 Elite) when enabled
        val perfStart = (cores / 2).coerceAtLeast(1)
        var perfMaskVal = 0L
        for (c in perfStart until cores.coerceAtMost(30)) {
            perfMaskVal = perfMaskVal or (1L shl c)
        }
        val targetMask = if (enabled && perfMaskVal > 0L) perfMaskVal.toString(16) else allMask
        val niceVal = if (enabled) -10 else 0
        val cmd = "renice -n $niceVal -p $pid 2>/dev/null; taskset -ap $targetMask $pid 2>/dev/null; echo ok"
        val res = runSuCommand(cmd)
        val ok = res != null && res.contains("ok")
        Log.i(TAG, "CPU Performance Boost ($enabled, mask=0x$targetMask, nice=$niceVal): ok=$ok")
        ok
    }

    suspend fun applyRefreshRate144Lock(enabled: Boolean): Boolean = withContext(Dispatchers.IO) {
        if (!checkRootAvailable()) return@withContext false
        if (enabled) {
            if (!refreshRateLockedByUs) {
                savedMinRefreshRate = runSuCommand("settings get system min_refresh_rate")?.trim()
                savedPeakRefreshRate = runSuCommand("settings get system peak_refresh_rate")?.trim()
            }
            val res = runSuCommand(
                "settings put system peak_refresh_rate 144.0 && settings put system min_refresh_rate 144.0 && echo ok"
            )
            val ok = res != null && res.contains("ok")
            if (ok) refreshRateLockedByUs = true
            Log.i(TAG, "144Hz Refresh Lock ON: ok=$ok (saved min=$savedMinRefreshRate, peak=$savedPeakRefreshRate)")
            ok
        } else {
            restoreRefreshRateIfLocked()
        }
    }

    suspend fun restoreRefreshRateIfLocked(): Boolean = withContext(Dispatchers.IO) {
        if (!refreshRateLockedByUs) return@withContext true
        if (isRootAvailable != true) return@withContext false
        val restoreMin = savedMinRefreshRate?.takeIf { it.isNotBlank() && it != "null" }
        val restorePeak = savedPeakRefreshRate?.takeIf { it.isNotBlank() && it != "null" }
        val cmdParts = ArrayList<String>(3)
        if (restoreMin != null) {
            cmdParts.add("settings put system min_refresh_rate $restoreMin")
        } else {
            cmdParts.add("settings delete system min_refresh_rate")
        }
        if (restorePeak != null) {
            cmdParts.add("settings put system peak_refresh_rate $restorePeak")
        } else {
            cmdParts.add("settings delete system peak_refresh_rate")
        }
        cmdParts.add("echo ok")
        val res = runSuCommand(cmdParts.joinToString(" && "))
        refreshRateLockedByUs = false
        val ok = res != null && res.contains("ok")
        Log.i(TAG, "144Hz Refresh Lock restored: ok=$ok")
        ok
    }

    private fun runSuCommand(cmd: String, timeoutMs: Long = 2000L): String? {
        var proc: java.lang.Process? = null
        return try {
            proc = ProcessBuilder("su", "-c", cmd)
                .redirectErrorStream(true)
                .start()
            val finished = proc.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
            if (!finished) {
                proc.destroyForcibly()
                return null
            }
            val output = proc.inputStream.bufferedReader().use { it.readText() }
            if (proc.exitValue() == 0) output else null
        } catch (e: Exception) {
            Log.d(TAG, "su command skipped: ${e.message}")
            null
        } finally {
            try {
                proc?.destroy()
            } catch (_: Exception) {
            }
        }
    }
}
