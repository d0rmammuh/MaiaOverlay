package com.maiaoverlay.assets

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

enum class ModelType(val fileName: String, val displayName: String) {
    MAIA3("maia3_5m.onnx", "Maia-3 ONNX Model"),
    PIECE_CLASSIFIER("piece_classifier.onnx", "13-Class Piece Classifier ONNX")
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
 * Manages local ONNX models and the native Stockfish binary.
 * Supports inspecting status, copying bundled assets if present,
 * importing .onnx files via SAF (OpenDocument), and downloading from URLs.
 */
class ModelManager(private val context: Context) {

    private val modelsDir: File = File(context.filesDir, "models").apply { mkdirs() }

    private val _status = MutableStateFlow(inspectStatus())
    val status: StateFlow<ModelAssetsStatus> = _status.asStateFlow()

    fun refreshStatus(): ModelAssetsStatus {
        extractBundledAssetIfPresent("maia3_5m.onnx")
        extractBundledAssetIfPresent("maia3.onnx")
        extractBundledAssetIfPresent("piece_classifier.onnx")
        val updated = inspectStatus()
        _status.value = updated
        return updated
    }

    fun getMaiaModelFile(): File? {
        val primary = File(modelsDir, "maia3_5m.onnx")
        if (primary.exists() && primary.length() > 1024L) return primary
        val alias = File(modelsDir, "maia3.onnx")
        if (alias.exists() && alias.length() > 1024L) return alias
        return null
    }

    fun deleteModel(type: ModelType): Boolean {
        var deleted = false
        when (type) {
            ModelType.MAIA3 -> {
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

    suspend fun importModelFromUri(uri: Uri, type: ModelType): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val targetFile = File(modelsDir, type.fileName)
                val tempFile = File(modelsDir, "${type.fileName}.tmp")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        input.copyTo(output, bufferSize = 64 * 1024)
                    }
                } ?: error("Unable to open selected file stream")

                if (tempFile.length() < 1024L) {
                    tempFile.delete()
                    error("Imported file is too small to be a valid ONNX model")
                }

                if (targetFile.exists()) targetFile.delete()
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }
                refreshStatus()
                targetFile
            }
        }

    suspend fun downloadModelFromUrl(
        urlString: String,
        type: ModelType,
        onProgress: (Float) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            require(urlString.startsWith("https://") || urlString.startsWith("http://")) {
                "URL must start with http:// or https://"
            }
            val targetFile = File(modelsDir, type.fileName)
            val tempFile = File(modelsDir, "${type.fileName}.download")

            val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true
            }

            try {
                val code = connection.responseCode
                if (code !in 200..299) {
                    error("HTTP $code while downloading ${type.displayName}")
                }
                val totalBytes = connection.contentLengthLong
                var downloaded = 0L

                connection.inputStream.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0L) {
                                onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                    }
                }
            } finally {
                connection.disconnect()
            }

            if (tempFile.length() < 1024L) {
                tempFile.delete()
                error("Downloaded file is invalid or empty")
            }

            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            onProgress(1f)
            refreshStatus()
            targetFile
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
            // Optional bundled assets not present; user can import via SAF or URL
        }
    }

    private fun inspectStatus(): ModelAssetsStatus {
        val maiaFile = getMaiaModelFile()
        val classifierFile = getPieceClassifierFile()
        val stockfishFile = getStockfishBinaryFile()

        return ModelAssetsStatus(
            maia3 = AssetEntryStatus(
                name = "Maia-3 ONNX (maia3_5m.onnx)",
                isPresent = maiaFile != null,
                filePath = maiaFile?.absolutePath,
                sizeBytes = maiaFile?.length() ?: 0L,
                note = if (maiaFile != null) "Ready (${formatMb(maiaFile.length())})" else "Import .onnx or download"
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

    private fun formatMb(bytes: Long): String {
        val mb = bytes / (1024.0 * 1024.0)
        return String.format("%.1f MB", mb)
    }
}
