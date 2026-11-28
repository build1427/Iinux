package com.tawfiq.linux

enum class NetHunterRootfsProfile(
    val displayName: String,
    val installerChoice: String,
    val requiredFreeStorageMb: Long,
    val includesKexDesktop: Boolean,
    val notes: String
) {
    NANO(
        displayName = "Nano (CLI Core)",
        installerChoice = "3 (Nano)",
        requiredFreeStorageMb = 1800L,
        includesKexDesktop = false,
        notes = "Smallest Kali rootfs (~350 MB compressed / ~1.8 GB unpacked). No preinstalled XFCE desktop."
    ),
    MINIMAL(
        displayName = "Minimal (CLI + Core Tools)",
        installerChoice = "2 (Minimal)",
        requiredFreeStorageMb = 3500L,
        includesKexDesktop = false,
        notes = "Lightweight Kali CLI toolset (~600 MB compressed / ~3.5 GB unpacked)."
    ),
    FULL(
        displayName = "Full (XFCE + KeX + Full Toolset)",
        installerChoice = "1 (Full)",
        requiredFreeStorageMb = 9000L,
        includesKexDesktop = true,
        notes = "Complete Kali NetHunter Rootless (~2 GB compressed / ~9+ GB unpacked with XFCE and KeX)."
    )
}

sealed interface VerificationParseResult {
    data class VerifiedInstalled(
        val detectedPrettyName: String,
        val measuredFootprintMb: Long?,
        val nethunterCliDetected: Boolean,
        val kexConfigured: Boolean
    ) : VerificationParseResult

    data class FailureDetected(
        val phase: InstallPhase,
        val errorTitle: String,
        val remediation: String
    ) : VerificationParseResult

    data class Unrecognized(
        val reason: String
    ) : VerificationParseResult
}

/**
 * Parses real user-provided output from Termux verification commands.
 * Never simulates or fabricates a successful Linux installation.
 */
object KaliVerificationParser {

    const val VERIFY_COMMAND =
        "which nethunter && nethunter -c \"cat /etc/os-release\" && du -sm ~/kali-* 2>/dev/null || true"

    fun parse(rawOutput: String, expectedDistro: DistroType): VerificationParseResult {
        val text = rawOutput.trim()
        if (text.isBlank()) {
            return VerificationParseResult.Unrecognized(
                "No Termux output provided. Run the verification command inside Termux and paste the actual output."
            )
        }

        val lower = text.lowercase()

        // 1. Detect real runtime / download / kernel errors first
        when {
            "no space left on device" in lower || "enospc" in lower -> {
                return VerificationParseResult.FailureDetected(
                    phase = InstallPhase.FAILED,
                    errorTitle = "Storage Exhausted During Extraction (ENOSPC)",
                    remediation = "Free internal storage, remove partial ~/kali-* directories in Termux, or pick Nano/Minimal rootfs."
                )
            }
            "signal 9" in lower || "process completed (signal 9" in lower || "killed" in lower -> {
                return VerificationParseResult.FailureDetected(
                    phase = InstallPhase.INTERRUPTED,
                    errorTitle = "Android Phantom Process Killer Terminated Session (Signal 9)",
                    remediation = "On Android 12+, disable child process restrictions via Developer Options or ADB (`max_phantom_processes 2147483647`)."
                )
            }
            "sha512sum" in lower && ("did not match" in lower || "checksum" in lower || "failed" in lower) -> {
                return VerificationParseResult.FailureDetected(
                    phase = InstallPhase.FAILED,
                    errorTitle = "Rootfs Archive SHA-512 Checksum Verification Failed",
                    remediation = "The downloaded archive was corrupted or incomplete. Delete ~/kali-*.tar.xz and re-run ./install-nethunter-termux on stable Wi-Fi."
                )
            }
            "404 not found" in lower || "failed: connection" in lower || "unable to resolve host" in lower -> {
                return VerificationParseResult.FailureDetected(
                    phase = InstallPhase.FAILED,
                    errorTitle = "Network Download Error From Kali Mirror",
                    remediation = "Verify active internet access and confirm Termux was installed from F-Droid/GitHub (not Play Store)."
                )
            }
            "command not found" in lower && "nethunter" in lower -> {
                return VerificationParseResult.FailureDetected(
                    phase = InstallPhase.NOT_INSTALLED,
                    errorTitle = "`nethunter` Launcher Not Found in Termux PATH",
                    remediation = "Run `./install-nethunter-termux` inside Termux to install the NetHunter Rootless rootfs and CLI wrapper."
                )
            }
            "permission denied" in lower -> {
                return VerificationParseResult.FailureDetected(
                    phase = InstallPhase.FAILED,
                    errorTitle = "Permission Denied in Termux",
                    remediation = "Run `chmod +x install-nethunter-termux` and ensure `termux-setup-storage` was granted."
                )
            }
        }

        // 2. Verify genuine /etc/os-release identity matching selected distro
        val expectedToken = when (expectedDistro) {
            DistroType.KALI_LINUX -> "kali"
            DistroType.UBUNTU -> "ubuntu"
            DistroType.DEBIAN -> "debian"
        }

        val prettyNameLine = text.lines()
            .firstOrNull { it.trim().startsWith("PRETTY_NAME=", ignoreCase = true) }
            ?.substringAfter("=")
            ?.trim()
            ?.trim('"')

        val idLine = text.lines()
            .firstOrNull { it.trim().startsWith("ID=", ignoreCase = true) }
            ?.substringAfter("=")
            ?.trim()
            ?.trim('"')
            ?.lowercase()

        val matchesOsRelease = (idLine == expectedToken) ||
            (prettyNameLine?.lowercase()?.contains(expectedToken) == true)

        if (!matchesOsRelease) {
            return VerificationParseResult.Unrecognized(
                "Could not verify ${expectedDistro.displayName} in /etc/os-release output. Installation cannot be marked complete without valid OS identity output."
            )
        }

        // Parse optional `du -sm` output line such as "3420\t/data/data/com.termux/files/home/kali-arm64"
        val duRegex = Regex("""^\s*(\d+)\s+\S*kali\S*""", RegexOption.MULTILINE)
        val parsedMb = duRegex.find(text)?.groupValues?.getOrNull(1)?.toLongOrNull()

        val hasCli = "/usr/bin/nethunter" in lower || "/bin/nethunter" in lower || "nethunter" in lower
        val hasKex = "tigervnc" in lower || "kex" in lower

        return VerificationParseResult.VerifiedInstalled(
            detectedPrettyName = prettyNameLine ?: expectedDistro.displayName,
            measuredFootprintMb = parsedMb,
            nethunterCliDetected = hasCli,
            kexConfigured = hasKex
        )
    }
}
