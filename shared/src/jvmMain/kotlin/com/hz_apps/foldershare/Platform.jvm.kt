package com.hz_apps.foldershare

import com.hz_apps.foldershare.core.discovery.DeviceCategory
import com.hz_apps.foldershare.core.discovery.DevicePlatformType
import java.io.File
import java.net.InetAddress
import java.util.concurrent.TimeUnit

class JVMPlatform : Platform {
    private val osName = System.getProperty("os.name") ?: "Desktop"
    private val osLower = osName.lowercase()

    override val platformType: DevicePlatformType = when {
        osLower.contains("win") -> DevicePlatformType.WINDOWS
        osLower.contains("mac") || osLower.contains("darwin") -> DevicePlatformType.MACOS
        osLower.contains("linux") || osLower.contains("nix") || osLower.contains("nux") -> DevicePlatformType.LINUX
        else -> DevicePlatformType.UNKNOWN
    }

    override val category: DeviceCategory = DeviceCategory.COMPUTER

    override val name: String = when (platformType) {
        DevicePlatformType.WINDOWS -> "Windows"
        DevicePlatformType.MACOS -> "macOS"
        DevicePlatformType.LINUX -> "Linux"
        else -> osName
    }

    override val defaultDeviceName: String by lazy {
        resolveJvmDeviceName(
            platformType = platformType,
            osDisplayName = name,
            userName = System.getProperty("user.name"),
            linuxMachineInfo = { readFileText("/etc/machine-info") },
            linuxEtcHostname = { readFirstLine("/etc/hostname") },
            linuxProcHostname = { readFirstLine("/proc/sys/kernel/hostname") },
            envVar = { key -> System.getenv(key) },
            macComputerName = { runCommandOutput("scutil", "--get", "ComputerName") },
            macLocalHostName = { runCommandOutput("scutil", "--get", "LocalHostName") },
            inetHostName = { runCatching { InetAddress.getLocalHost().hostName }.getOrNull() }
        )
    }

    override val appVersion: String =
        System.getProperty("foldershare.version")?.takeIf { it.isNotBlank() } ?: AppBuildInfo.VERSION
}

private val GENERIC_HOST_NAMES = setOf(
    "localhost",
    "localhost.localdomain",
    "ip6-localhost",
    "ip6-loopback",
    "127.0.0.1",
    "::1",
    "0.0.0.0",
    "unknown"
)

internal fun parsePrettyHostname(machineInfoContent: String?): String? {
    if (machineInfoContent.isNullOrBlank()) return null
    for (rawLine in machineInfoContent.lineSequence()) {
        val line = rawLine.trim()
        if (line.isEmpty() || line.startsWith("#")) continue
        if (!line.startsWith("PRETTY_HOSTNAME=")) continue
        var value = line.substringAfter("PRETTY_HOSTNAME=").trim()
        if (value.length >= 2 &&
            ((value.startsWith("\"") && value.endsWith("\"")) ||
                (value.startsWith("'") && value.endsWith("'")))
        ) {
            value = value.substring(1, value.length - 1)
        }
        value = value.replace("\\\"", "\"").replace("\\\\", "\\").trim()
        if (value.isNotEmpty()) return value
    }
    return null
}

internal fun sanitizeHostName(raw: String?): String? {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty()) return null
    val withoutLocal = if (trimmed.endsWith(".local", ignoreCase = true)) {
        trimmed.dropLast(6).trim()
    } else {
        trimmed
    }
    if (withoutLocal.isEmpty() || withoutLocal.lowercase() in GENERIC_HOST_NAMES) {
        return null
    }
    return withoutLocal
}

internal fun resolveJvmDeviceName(
    platformType: DevicePlatformType,
    osDisplayName: String,
    userName: String?,
    linuxMachineInfo: () -> String?,
    linuxEtcHostname: () -> String?,
    linuxProcHostname: () -> String?,
    envVar: (String) -> String?,
    macComputerName: () -> String?,
    macLocalHostName: () -> String?,
    inetHostName: () -> String?
): String {
    val resolved = when (platformType) {
        DevicePlatformType.LINUX -> {
            parsePrettyHostname(linuxMachineInfo())
                ?: sanitizeHostName(linuxEtcHostname())
                ?: sanitizeHostName(linuxProcHostname())
                ?: sanitizeHostName(envVar("HOSTNAME"))
                ?: sanitizeHostName(inetHostName())
        }
        DevicePlatformType.WINDOWS -> {
            sanitizeHostName(envVar("COMPUTERNAME"))
                ?: sanitizeHostName(inetHostName())
        }
        DevicePlatformType.MACOS -> {
            macComputerName()?.trim()?.takeIf { it.isNotEmpty() }
                ?: sanitizeHostName(macLocalHostName())
                ?: sanitizeHostName(inetHostName())
        }
        else -> sanitizeHostName(inetHostName())
    }
    if (resolved != null) return resolved

    val user = userName?.trim()
    val pcType = when (platformType) {
        DevicePlatformType.WINDOWS -> "PC"
        DevicePlatformType.MACOS -> "Mac"
        DevicePlatformType.LINUX -> "Linux PC"
        else -> "Computer"
    }
    return if (!user.isNullOrBlank()) "$user's $pcType" else osDisplayName
}

private fun readFileText(path: String): String? = runCatching {
    val file = File(path)
    if (file.isFile && file.canRead()) file.readText(Charsets.UTF_8) else null
}.getOrNull()

private fun readFirstLine(path: String): String? = runCatching {
    val file = File(path)
    if (file.isFile && file.canRead()) {
        file.useLines(Charsets.UTF_8) { lines ->
            lines.firstOrNull { it.isNotBlank() }?.trim()
        }
    } else {
        null
    }
}.getOrNull()

private fun runCommandOutput(vararg command: String): String? = runCatching {
    val process = ProcessBuilder(*command)
        .redirectErrorStream(true)
        .start()
    val finished = process.waitFor(1, TimeUnit.SECONDS)
    if (!finished) {
        process.destroyForcibly()
        return@runCatching null
    }
    if (process.exitValue() != 0) return@runCatching null
    process.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }.trim().takeIf { it.isNotEmpty() }
}.getOrNull()

actual fun getPlatform(): Platform = JVMPlatform()