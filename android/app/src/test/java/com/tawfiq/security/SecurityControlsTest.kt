package com.tawfiq.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityControlsTest {

    @Test
    fun `destructive action gate blocks when compatibility or checksum is unverified`() {
        val decision = DestructiveActionGate.evaluate(
            DestructiveOperationRequest(
                operationName = "Flash Boot Image",
                deviceCodename = "unknown",
                verifiedImageSource = "http://untrusted.example.com/boot.img",
                expectedSha256 = "short",
                actualSha256 = null,
                isCompatibilityVerified = false,
                userConfirmedBackupChecklist = false,
                userExplicitConfirmation = false
            )
        )
        assertTrue(decision is GateDecision.Blocked)
        assertEquals(6, (decision as GateDecision.Blocked).reasons.size)
    }

    @Test
    fun `destructive action gate allows only when all verification invariants pass`() {
        val payload = "verified-kernel-payload".toByteArray()
        val sha = IntegrityVerifier.sha256Hex(payload)
        val decision = DestructiveActionGate.evaluate(
            DestructiveOperationRequest(
                operationName = "Native Port Guide",
                deviceCodename = "enchilada",
                verifiedImageSource = "https://wiki.postmarketos.org/wiki/Devices",
                expectedSha256 = sha,
                actualSha256 = sha,
                isCompatibilityVerified = true,
                userConfirmedBackupChecklist = true,
                userExplicitConfirmation = true
            )
        )
        assertEquals(GateDecision.Allowed, decision)
    }

    @Test
    fun `external url validation accepts https and rejects javascript, http, and file schemes`() {
        assertTrue(com.tawfiq.terminal.TermuxBridge.isSafeExternalUrl("https://www.kali.org/docs/nethunter/"))
        assertTrue(com.tawfiq.terminal.TermuxBridge.isSafeExternalUrl("https://f-droid.org/en/packages/com.termux/"))

        org.junit.Assert.assertFalse(com.tawfiq.terminal.TermuxBridge.isSafeExternalUrl("http://www.kali.org/"))
        org.junit.Assert.assertFalse(com.tawfiq.terminal.TermuxBridge.isSafeExternalUrl("javascript:alert(1)"))
        org.junit.Assert.assertFalse(com.tawfiq.terminal.TermuxBridge.isSafeExternalUrl("file:///etc/passwd"))
        org.junit.Assert.assertFalse(com.tawfiq.terminal.TermuxBridge.isSafeExternalUrl("   "))
    }

    @Test
    fun `streaming input stream sha256 matches byte array sha256 without buffering full file`() {
        val sample = "tawfiq-streaming-saf-verification-payload".repeat(512).toByteArray()
        val expected = IntegrityVerifier.sha256Hex(sample)
        val streamed = java.io.ByteArrayInputStream(sample).use { IntegrityVerifier.sha256Hex(it) }
        assertEquals(expected, streamed)
    }
}
