package com.tawfiq.storage

import android.content.Context
import android.net.Uri
import com.tawfiq.core.AppResult
import com.tawfiq.security.IntegrityVerifier
import java.io.File
import java.security.MessageDigest

data class AppSandboxStorageSummary(
    val appFilesMb: Long,
    val backupExportsCount: Int,
    val lastOperationMessage: String? = null
)

data class ImportedFileInspection(
    val displayName: String,
    val sizeBytes: Long,
    val sha256Hex: String
)

interface StorageManager {
    fun inspectSandboxStorage(): AppSandboxStorageSummary
    fun exportDiagnosticBundleToUri(uri: Uri, content: String): AppResult<String>
    fun verifyImportedFileViaSaf(uri: Uri, displayName: String): AppResult<ImportedFileInspection>
}

/**
 * Manages safe file import/export via Android's Storage Access Framework (SAF)
 * without requesting MANAGE_EXTERNAL_STORAGE or exposing private app directories.
 */
class StorageAccessManager(
    private val context: Context
) : StorageManager {
    override fun inspectSandboxStorage(): AppSandboxStorageSummary {
        val filesBytes = directorySizeBytes(context.filesDir)
        val backupDir = File(context.filesDir, "backups").apply { mkdirs() }
        val backupCount = backupDir.listFiles()?.size ?: 0
        return AppSandboxStorageSummary(
            appFilesMb = filesBytes / (1024L * 1024L),
            backupExportsCount = backupCount
        )
    }

    override fun exportDiagnosticBundleToUri(uri: Uri, content: String): AppResult<String> {
        return runCatching {
            val payloadBytes = content.toByteArray(Charsets.UTF_8)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(payloadBytes)
                out.flush()
            } ?: error("Unable to open destination URI via Storage Access Framework.")
            val digest = IntegrityVerifier.sha256Hex(payloadBytes)
            "Exported diagnostics bundle (SHA-256: ${digest.take(16)}...)"
        }.fold(
            onSuccess = { AppResult.Success(it) },
            onFailure = { AppResult.Error(it.message ?: "Export failed", it) }
        )
    }

    override fun verifyImportedFileViaSaf(uri: Uri, displayName: String): AppResult<ImportedFileInspection> {
        return runCatching {
            val stream = context.contentResolver.openInputStream(uri)
                ?: error("Cannot read selected document URI.")
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(DEFAULT_STREAM_BUFFER_BYTES)
            var totalBytes = 0L
            stream.use { input ->
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    digest.update(buffer, 0, read)
                    totalBytes += read
                }
            }
            val sha = digest.digest().joinToString("") { "%02x".format(it) }
            ImportedFileInspection(
                displayName = displayName,
                sizeBytes = totalBytes,
                sha256Hex = sha
            )
        }.fold(
            onSuccess = { AppResult.Success(it) },
            onFailure = { AppResult.Error(it.message ?: "Import verification failed", it) }
        )
    }

    private fun directorySizeBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    private companion object {
        const val DEFAULT_STREAM_BUFFER_BYTES = 8192
    }
}
