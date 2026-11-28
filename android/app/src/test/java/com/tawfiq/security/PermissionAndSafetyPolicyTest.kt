package com.tawfiq.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PermissionAndSafetyPolicyTest {

    @Test
    fun `baseline security audit guarantees no exploit bundle and no selinux or bootloader tampering`() {
        val report = DestructiveActionGate.baselineSecurityAudit()
        assertEqualsSafePosture(report)
    }

    @Test
    fun `integrity verifier rejects mismatched sha256 checksums`() {
        val digest = IntegrityVerifier.sha256Hex("official-nethunter-image".toByteArray())
        assertTrue(IntegrityVerifier.matchesChecksum(digest, digest.uppercase()))
        assertFalse(IntegrityVerifier.matchesChecksum(digest, "0".repeat(64)))
        assertFalse(IntegrityVerifier.matchesChecksum(digest, "too-short"))
    }

    private fun assertEqualsSafePosture(report: SecurityValidationReport) {
        assertTrue(report.noExploitBundlePresent)
        assertTrue(report.noSilentRemoteExecution)
        assertTrue(report.selinuxUntouched)
        assertTrue(report.bootloaderUntouched)
        assertTrue(report.verificationNotes.isNotEmpty())
    }
}
