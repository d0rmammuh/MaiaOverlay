package com.maiavision.assets

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlin.coroutines.coroutineContext

enum class ModelType(val fileName: String, val displayName: String) {
    MAIA3("maia3_5m.onnx", "Maia-3 ONNX Model"),
    PIECE_CLASSIFIER("piece_classifier.onnx", "13-Class Piece Classifier ONNX")
}

/**
 * 3-Slot Multi-Model architecture for Maia Vision v19.0:
 * - FAST (5M, 21 MB)     -> Bullet (1+0, 2+1), 4 threads
 * - BALANCED (23M, 91 MB)-> Blitz (3+0, 5+0), 4 threads
 * - PRO (79M, 312 MB)    -> Rapid / Classical (10+0+), 6 threads (tuned for Snapdragon 8 Elite Gen 5 / 8-core tablets)
 */
enum class MaiaModelSlot(
    val slotKey: String,
    val title: String,
    val shortTag: String,
    val badgeEmoji: String,
    val fileName: String,
    val downloadUrl: String,
    val sha256: String,
    val approxSizeMb: Int,
    val recommendedTc: String,
    val recommendedThreads: Int,
    val legacyFileNames: List<String> = emptyList()
) {
    FAST(
        slotKey = "fast",
        title = "Fast (5M)",
        shortTag = "5M",
        badgeEmoji = "⚡",
        fileName = "maia3-5m.fp32.onnx",
        downloadUrl = "https://huggingface.co/bqrio/maia3-onnx/resolve/{commit}/maia3-5m.fp32.onnx",
        sha256 = "02944645ab2454f628aa814887e5d4bdcd1b4f58b1aed6cfdbd1bbfbc55b7e4a",
        approxSizeMb = 21,
        recommendedTc = "Bullet",
        recommendedThreads = 4
    ),
    BALANCED(
        slotKey = "balanced",
        title = "Balanced (23M FP16)",
        shortTag = "23M",
        badgeEmoji = "⚖️",
        fileName = "maia3-23m.fp16.onnx",
        downloadUrl = "https://huggingface.co/bqrio/maia3-onnx/resolve/{commit}/maia3-23m.fp16.onnx",
        sha256 = "c093e4c54ead1ca51a4a52135c0f21f64b8639a0469d128fea0d0cdeb6fac1c7",
        approxSizeMb = 46,
        recommendedTc = "Blitz",
        recommendedThreads = 4,
        legacyFileNames = listOf("maia3-23m.fp32.onnx")
    ),
    PRO(
        slotKey = "pro",
        title = "Pro (79M History)",
        shortTag = "79M-H",
        badgeEmoji = "🧠",
        fileName = "maia3-79m.fp16.history.onnx",
        downloadUrl = "https://huggingface.co/bqrio/maia3-onnx/resolve/{commit}/maia3-79m.fp16.history.onnx",
        sha256 = "7cbad622698119e446a86ba9be8b50c0164c1755c8ac8a3a8fea478859f1df51",
        approxSizeMb = 156,
        recommendedTc = "Rapid",
        recommendedThreads = 6,
        legacyFileNames = listOf("maia3-79m.fp32.onnx", "maia3-79m.fp16.onnx")
    );

    companion object {
        fun fromKey(key: String?): MaiaModelSlot =
            entries.firstOrNull { it.slotKey.equals(key, ignoreCase = true) } ?: BALANCED
    }
}

data class MaiaSlotStatus(
    val slot: MaiaModelSlot,
    val isInstalled: Boolean,
    val fileName: String,
    val sizeBytes: Long = 0L
) {
    val sizeLabel: String
        get() = if (sizeBytes > 0L) {
            String.format("%.1f MB", sizeBytes / (1024.0 * 1024.0))
        } else {
            "~${slot.approxSizeMb} MB"
        }
}

data class AssetEntryStatus(
    val name: String,
    val isPresent: Boolean,
    val filePath: String? = null,
    val sizeBytes: Long = 0L,
    val note: String = ""
)

data class ModelAssetsStatus(
    val maia3: AssetEntryStatus,
    val pieceClassifier: AssetEntryStatus,
    val stockfish: AssetEntryStatus
) {
    val allCoreReady: Boolean
        get() = maia3.isPresent && pieceClassifier.isPresent && stockfish.isPresent

    val anyEngineReady: Boolean
        get() = maia3.isPresent || stockfish.isPresent
}

/**
 * Manages local 3-Slot Maia-3 ONNX models, legacy single-file migration,
 * atomic HuggingFace downloads, SAF imports, and native Stockfish binary.
 */
class ModelManager(private val context: Context) {

    private val modelsDir: File = File(context.filesDir, "models").apply { mkdirs() }

    private val _status = MutableStateFlow(inspectStatus())
    val status: StateFlow<ModelAssetsStatus> = _status.asStateFlow()

    fun refreshStatus(): ModelAssetsStatus {
        extractBundledAssetIfPresent("maia3_5m.onnx")
        extractBundledAssetIfPresent("maia3.onnx")
        extractBundledAssetIfPresent("piece_classifier.onnx")
        migrateLegacyMaiaIfNeeded()
        val updated = inspectStatus()
        _status.value = updated
        return updated
    }

    /**
     * Seamlessly migrates a legacy single-slot maia3_5m.onnx / maia3.onnx into the matching
     * v19.0 slot (BALANCED if >= 50 MB, FAST if < 50 MB) so existing users never lose their model.
     */
    private fun migrateLegacyMaiaIfNeeded() {
        val legacy = listOf(File(modelsDir, "maia3_5m.onnx"), File(modelsDir, "maia3.onnx"))
            .firstOrNull { it.exists() && it.length() > 1024L } ?: return
        val anySlotPresent = MaiaModelSlot.entries.any {
            val f = File(modelsDir, it.fileName)
            f.exists() && f.length() > 1024L
        }
        if (anySlotPresent) return
        val targetSlot = when {
            legacy.length() >= 200L * 1024L * 1024L -> MaiaModelSlot.PRO
            legacy.length() >= 50L * 1024L * 1024L -> MaiaModelSlot.BALANCED
            else -> MaiaModelSlot.FAST
        }
        val dest = File(modelsDir, targetSlot.fileName)
        if (!legacy.renameTo(dest)) {
            runCatching {
                legacy.copyTo(dest, overwrite = true)
                legacy.delete()
            }
        }
    }

    fun getSlotFile(slot: MaiaModelSlot): File? {
        val primary = File(modelsDir, slot.fileName)
        if (primary.exists() && primary.length() > 1024L) return primary
        for (legacy in slot.legacyFileNames) {
            val lf = File(modelsDir, legacy)
            if (lf.exists() && lf.length() > 1024L) return lf
        }
        return null
    }

    fun getAllSlotStatuses(): List<MaiaSlotStatus> {
        migrateLegacyMaiaIfNeeded()
        return MaiaModelSlot.entries.map { slot ->
            val f = getSlotFile(slot)
            MaiaSlotStatus(
                slot = slot,
                isInstalled = f != null,
                fileName = f?.name ?: slot.fileName,
                sizeBytes = f?.length() ?: 0L
            )
        }
    }

    /**
     * Graceful fallback order: requested slot -> BALANCED -> FAST -> PRO.
     */
    fun getFirstAvailableSlot(preferred: MaiaModelSlot): Pair<MaiaModelSlot, File>? {
        migrateLegacyMaiaIfNeeded()
        val order = listOf(preferred, MaiaModelSlot.BALANCED, MaiaModelSlot.FAST, MaiaModelSlot.PRO).distinct()
        for (slot in order) {
            val f = getSlotFile(slot)
            if (f != null) return slot to f
        }
        return null
    }

    fun getMaiaModelFile(): File? {
        return getFirstAvailableSlot(MaiaModelSlot.BALANCED)?.second
    }

    fun deleteSlot(slot: MaiaModelSlot): Boolean {
        var deleted = false
        val allNames = listOf(slot.fileName) + slot.legacyFileNames
        for (name in allNames) {
            val f = File(modelsDir, name)
            if (f.exists() && f.delete()) deleted = true
            val part = File(modelsDir, "$name.part")
            if (part.exists()) part.delete()
            val tmp = File(modelsDir, "$name.tmp")
            if (tmp.exists()) tmp.delete()
        }
        refreshStatus()
        return deleted
    }

    fun deleteModel(type: ModelType): Boolean {
        var deleted = false
        when (type) {
            ModelType.MAIA3 -> {
                MaiaModelSlot.entries.forEach { slot ->
                    (listOf(slot.fileName) + slot.legacyFileNames).forEach { name ->
                        val f = File(modelsDir, name)
                        if (f.exists() && f.delete()) deleted = true
                    }
                }
                val primary = File(modelsDir, "maia3_5m.onnx")
                val alias = File(modelsDir, "maia3.onnx")
                if (primary.exists() && primary.delete()) deleted = true
                if (alias.exists() && alias.delete()) deleted = true
            }
            ModelType.PIECE_CLASSIFIER -> {
                val file = File(modelsDir, ModelType.PIECE_CLASSIFIER.fileName)
                if (file.exists() && file.delete()) deleted = true
            }
        }
        refreshStatus()
        return deleted
    }

    fun getPieceClassifierFile(): File? {
        val file = File(modelsDir, ModelType.PIECE_CLASSIFIER.fileName)
        return if (file.exists() && file.length() > 1024L) file else null
    }

    fun getStockfishBinaryFile(): File? {
        val nativeDir = context.applicationInfo.nativeLibraryDir ?: return null
        val file = File(nativeDir, "libstockfish.so")
        return if (file.exists() && file.canExecute()) file else null
    }

    suspend fun importSlotFromUri(uri: Uri, slot: MaiaModelSlot): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val targetFile = File(modelsDir, slot.fileName)
                val tempFile = File(modelsDir, "${slot.fileName}.tmp")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        input.copyTo(output, bufferSize = 64 * 1024)
                    }
                } ?: error("Unable to open selected file stream")

                if (tempFile.length() < 1024L) {
                    tempFile.delete()
                    error("Imported file is too small to be a valid ONNX model")
                }

                atomicReplace(tempFile, targetFile)
                refreshStatus()
                targetFile
            }
        }

    /**
     * Atomic cancellable download into `.part`, SHA-256 verified before final rename.
     */
    suspend fun downloadSlotFromHuggingFace(
        slot: MaiaModelSlot,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> }
    ): Result<File> = withContext(Dispatchers.IO) {
        val targetFile = File(modelsDir, slot.fileName)
        val partFile = File(modelsDir, "${slot.fileName}.part")
        runCatching {
            val totalHint = slot.approxSizeMb.toLong() * 1024L * 1024L
            val fetched = fetchHttpsToFile(
                urlString = slot.downloadUrl,
                destination = partFile,
                connectTimeoutMs = 20_000,
                readTimeoutMs = 45_000,
                minBytes = 1024L * 1024L,
                userAgent = "MaiaVision-Android/23.0",
                onBytes = { downloaded, total -> onProgress(downloaded, if (total > 0L) total else totalHint) }
            )
            require(fetched.sha256.equals(slot.sha256, ignoreCase = true)) {
                "SHA-256 mismatch for ${slot.title}: expected ${slot.sha256}, got ${fetched.sha256}"
            }
            onProgress(fetched.bytes, fetched.bytes)
            atomicReplace(partFile, targetFile)
            refreshStatus()
            targetFile
        }.onFailure {
            if (partFile.exists()) partFile.delete()
        }
    }

    suspend fun importModelFromUri(uri: Uri, type: ModelType): Result<File> =
        when (type) {
            ModelType.MAIA3 -> importSlotFromUri(uri, MaiaModelSlot.BALANCED)
            ModelType.PIECE_CLASSIFIER -> withContext(Dispatchers.IO) {
                runCatching {
                    val targetFile = File(modelsDir, type.fileName)
                    val tempFile = File(modelsDir, "${type.fileName}.tmp")
                    try {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            FileOutputStream(tempFile).use { output ->
                                input.copyTo(output, bufferSize = 64 * 1024)
                            }
                        } ?: error("Unable to open selected file stream")
                        require(tempFile.length() >= 1024L) { "Imported file is too small to be a valid ONNX model" }
                        atomicReplace(tempFile, targetFile)
                        refreshStatus()
                        targetFile
                    } catch (t: Throwable) {
                        if (tempFile.exists()) tempFile.delete()
                        throw t
                    }
                }
            }
        }

    /**
     * Custom model downloads require HTTPS for every redirect hop and a pinned SHA-256.
     * Official slot URLs automatically use their known SHA-256; other URLs must pass expectedSha256.
     */
    suspend fun downloadModelFromUrl(
        urlString: String,
        type: ModelType,
        onProgress: (Float) -> Unit = {},
        expectedSha256: String? = null
    ): Result<File> = withContext(Dispatchers.IO) {
        val targetName = if (type == ModelType.MAIA3) MaiaModelSlot.BALANCED.fileName else type.fileName
        val tempFile = File(modelsDir, "$targetName.download")
        runCatching {
            val normalizedUrl = urlString.trim()
            val officialSlot = MaiaModelSlot.entries.firstOrNull { it.downloadUrl.equals(normalizedUrl, ignoreCase = true) }
            val expected = (expectedSha256?.trim()?.takeIf { it.isNotEmpty() } ?: officialSlot?.sha256)?.lowercase()
            require(expected != null && SHA256_REGEX.matches(expected)) {
                "Custom HTTPS model URL requires a 64-character expected SHA-256"
            }
            val targetFile = File(modelsDir, targetName)
            val fetched = fetchHttpsToFile(
                urlString = normalizedUrl,
                destination = tempFile,
                connectTimeoutMs = 15_000,
                readTimeoutMs = 30_000,
                minBytes = 1024L,
                userAgent = "MaiaVision-Android/23.0",
                onBytes = { downloaded, total ->
                    if (total > 0L) onProgress((downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                }
            )
            require(fetched.sha256 == expected) {
                "SHA-256 mismatch for ${type.displayName}: expected $expected, got ${fetched.sha256}"
            }
            atomicReplace(tempFile, targetFile)
            onProgress(1f)
            refreshStatus()
            targetFile
        }.onFailure {
            if (tempFile.exists()) tempFile.delete()
        }
    }

    private data class FetchedFile(val sha256: String, val bytes: Long)

    private fun openHttpsConnection(urlString: String, connectTimeoutMs: Int, readTimeoutMs: Int, userAgent: String): HttpURLConnection {
        var current = URL(urlString)
        repeat(6) {
            require(current.protocol.equals("https", ignoreCase = true)) { "Only HTTPS model URLs are allowed" }
            val conn = (current.openConnection() as HttpURLConnection).apply {
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", userAgent)
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                require(!location.isNullOrBlank()) { "Redirect without Location" }
                current = URL(current, location)
            } else {
                return conn
            }
        }
        error("Too many redirects while downloading model")
    }

    private suspend fun fetchHttpsToFile(
        urlString: String,
        destination: File,
        connectTimeoutMs: Int,
        readTimeoutMs: Int,
        minBytes: Long,
        userAgent: String,
        onBytes: (Long, Long) -> Unit
    ): FetchedFile {
        val digest = MessageDigest.getInstance("SHA-256")
        var downloaded = 0L
        var lastReportMs = 0L
        val connection = openHttpsConnection(urlString, connectTimeoutMs, readTimeoutMs, userAgent)
        try {
            require(connection.url.protocol.equals("https", ignoreCase = true)) { "Refusing non-HTTPS final URL" }
            val code = connection.responseCode
            if (code !in 200..299) error("HTTP $code while downloading model")
            val totalBytes = connection.contentLengthLong
            connection.inputStream.use { input ->
                FileOutputStream(destination).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        coroutineContext.ensureActive()
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (now - lastReportMs >= 120L) {
                            lastReportMs = now
                            onBytes(downloaded, totalBytes)
                        }
                    }
                    output.fd.sync()
                }
            }
        } finally {
            connection.disconnect()
        }
        require(downloaded >= minBytes && destination.length() == downloaded) { "Downloaded file is incomplete" }
        val hex = digest.digest().joinToString("") { b -> "%02x".format(b) }
        return FetchedFile(hex, downloaded)
    }

    private fun atomicReplace(source: File, target: File) {
        try {
            Files.move(
                source.toPath(),
                target.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE
            )
        } catch (_: Exception) {
            try {
                Files.move(source.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
            } catch (_: Exception) {
                source.copyTo(target, overwrite = true)
                source.delete()
            }
        }
    }

    private fun extractBundledAssetIfPresent(fileName: String) {
        val target = File(modelsDir, fileName)
        if (target.exists() && target.length() > 1024L) return
        try {
            val assetList = context.assets.list("models") ?: return
            if (fileName !in assetList) return
            context.assets.open("models/$fileName").use { input ->
                FileOutputStream(target).use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            }
        } catch (_: Exception) {
            // Optional bundled assets not present
        }
    }

    private fun inspectStatus(): ModelAssetsStatus {
        val maiaFile = getMaiaModelFile()
        val classifierFile = getPieceClassifierFile()
        val stockfishFile = getStockfishBinaryFile()
        val installedCount = MaiaModelSlot.entries.count { getSlotFile(it) != null }

        return ModelAssetsStatus(
            maia3 = AssetEntryStatus(
                name = maiaFile?.name ?: "Maia-3 Multi-Model (0/3 Slots)",
                isPresent = maiaFile != null,
                filePath = maiaFile?.absolutePath,
                sizeBytes = maiaFile?.length() ?: 0L,
                note = if (maiaFile != null) {
                    "$installedCount/3 slots ready • ${maiaFile.name} (${formatMb(maiaFile.length())})"
                } else {
                    "Download or import 5M / 23M / 79M ONNX"
                }
            ),
            pieceClassifier = AssetEntryStatus(
                name = "Piece Classifier (piece_classifier.onnx)",
                isPresent = classifierFile != null,
                filePath = classifierFile?.absolutePath,
                sizeBytes = classifierFile?.length() ?: 0L,
                note = if (classifierFile != null) "Ready (${formatMb(classifierFile.length())})" else "Import 13-class .onnx"
            ),
            stockfish = AssetEntryStatus(
                name = "Stockfish Native (libstockfish.so)",
                isPresent = stockfishFile != null,
                filePath = stockfishFile?.absolutePath,
                sizeBytes = stockfishFile?.length() ?: 0L,
                note = if (stockfishFile != null) {
                    "Executable in nativeLibraryDir (${formatMb(stockfishFile.length())})"
                } else {
                    "Place ARM64 binary in app/src/main/jniLibs/arm64-v8a/libstockfish.so"
                }
            )
        )
    }

    companion object {
        private val SHA256_REGEX = Regex("^[0-9a-f]{64}$")
    }

    private fun formatMb(bytes: Long): String {
        val mb = bytes / (1024.0 * 1024.0)
        return String.format("%.1f MB", mb)
    }
}
