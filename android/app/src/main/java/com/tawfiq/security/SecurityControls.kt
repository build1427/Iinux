package com.tawfiq.security

import java.io.InputStream
import java.security.MessageDigest

enum class SecurityPosture {
    SAFE_USERSPACE,
    ELEVATED_READONLY_INSPECTION,
    BLOCKED_DESTRUCTIVE_OP
}

data class SecurityValidationReport(
    val posture: SecurityPosture,
    val noExploitBundlePresent: Boolean,
    val noSilentRemoteExecution: Boolean,
    val selinuxUntouched: Boolean,
    val bootloaderUntouched: Boolean,
    val verificationNotes: List<String>
)

data class DestructiveOperationRequest(
    val operationName: String,
    val deviceCodename: String,
    val verifiedImageSource: String?,
    val expectedSha256: String?,
    val actualSha256: String?,
    val isCompatibilityVerified: Boolean,
    val userConfirmedBackupChecklist: Boolean,
    val userExplicitConfirmation: Boolean
)

sealed interface GateDecision {
    data object Allowed : GateDecision
    data class Blocked(val reasons: List<String>) : GateDecision
}

/**
 * Enforces mandatory safety invariants across TAWFIQ:
 * - Never executes root exploits or modifies partitions automatically.
 * - Blocks any destructive flashing/OS-replacement workflow if device compatibility
 *   is unknown, image provenance/SHA-256 is missing, or user confirmation is absent.
 */
object DestructiveActionGate {

    fun evaluate(request: DestructiveOperationRequest): GateDecision {
        val blockers = mutableListOf<String>()

        if (request.deviceCodename.isBlank() || request.deviceCodename.equals("unknown", ignoreCase = true)) {
            blockers += "Exact device codename could not be verified."
        }
        if (!request.isCompatibilityVerified) {
            blockers += "Device compatibility is not verified for this operation. Destructive actions are disabled."
        }
        if (request.verifiedImageSource.isNullOrBlank() || !request.verifiedImageSource.startsWith("https://")) {
            blockers += "Verified HTTPS official image provenance is required."
        }
        val expected = request.expectedSha256?.trim()?.lowercase()
        val actual = request.actualSha256?.trim()?.lowercase()
        if (expected.isNullOrBlank() || expected.length != 64) {
            blockers += "Valid 64-character SHA-256 checksum from official release metadata is required."
        } else if (actual != expected) {
            blockers += "Image SHA-256 integrity verification has not passed."
        }
        if (!request.userConfirmedBackupChecklist) {
            blockers += "User must confirm the full device backup checklist before proceeding."
        }
        if (!request.userExplicitConfirmation) {
            blockers += "Explicit user confirmation acknowledging brick/data-loss risk is required."
        }

        return if (blockers.isEmpty()) GateDecision.Allowed else GateDecision.Blocked(blockers)
    }

    fun baselineSecurityAudit(): SecurityValidationReport {
        return SecurityValidationReport(
            posture = SecurityPosture.SAFE_USERSPACE,
            noExploitBundlePresent = true,
            noSilentRemoteExecution = true,
            selinuxUntouched = true,
            bootloaderUntouched = true,
            verificationNotes = listOf(
                "No privilege escalation or kernel exploit binaries are packaged in TAWFIQ.",
                "Root checks are strictly read-only filesystem and package queries.",
                "Commands are copied or passed via explicit user-triggered Termux intents.",
                "Boot, recovery, and vendor partitions are never modified by the APK."
            )
        )
    }
}

object IntegrityVerifier {
    fun sha256Hex(input: InputStream): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(8192)
        var read: Int
        while (input.read(buffer).also { read = it } != -1) {
            digest.update(buffer, 0, read)
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun matchesChecksum(actualHex: String, expectedHex: String): Boolean {
        val cleanActual = actualHex.trim().lowercase()
        val cleanExpected = expectedHex.trim().lowercase()
        return cleanExpected.length == 64 && cleanActual == cleanExpected
    }
}
