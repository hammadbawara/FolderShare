package com.hz_apps.foldershare

import com.hz_apps.foldershare.core.discovery.DevicePlatformType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlatformJvmTest {

    @Test
    fun parsePrettyHostname_parsesQuotedUnquotedAndEscapedValues() {
        assertEquals(
            "Hammad's ThinkPad",
            parsePrettyHostname("ICON=computer-laptop\nPRETTY_HOSTNAME=\"Hammad's ThinkPad\"\n")
        )
        assertEquals(
            "Studio Workstation",
            parsePrettyHostname("PRETTY_HOSTNAME='Studio Workstation'")
        )
        assertEquals(
            "DevBox",
            parsePrettyHostname("PRETTY_HOSTNAME=DevBox")
        )
        assertEquals(
            "Quote \"Test\" \\ Box",
            parsePrettyHostname("PRETTY_HOSTNAME=\"Quote \\\"Test\\\" \\\\ Box\"")
        )
        assertNull(parsePrettyHostname("# PRETTY_HOSTNAME=\"Ignored\"\nICON=computer\n"))
        assertNull(parsePrettyHostname("PRETTY_HOSTNAME=\"   \""))
        assertNull(parsePrettyHostname(null))
    }

    @Test
    fun sanitizeHostName_stripsLocalAndRejectsGenericLoopbackValues() {
        assertEquals("workstation", sanitizeHostName("  workstation.local  "))
        assertEquals("office-pc", sanitizeHostName("office-pc.LOCAL"))
        assertEquals("archbox", sanitizeHostName("archbox"))
        assertNull(sanitizeHostName("localhost"))
        assertNull(sanitizeHostName("localhost.localdomain"))
        assertNull(sanitizeHostName("127.0.0.1"))
        assertNull(sanitizeHostName("::1"))
        assertNull(sanitizeHostName("   "))
        assertNull(sanitizeHostName(null))
    }

    @Test
    fun resolveJvmDeviceName_linuxFollowsExpectedPriority() {
        assertEquals(
            "My Pretty Laptop",
            resolveJvmDeviceName(
                platformType = DevicePlatformType.LINUX,
                osDisplayName = "Linux",
                userName = "alice",
                linuxMachineInfo = { "PRETTY_HOSTNAME=\"My Pretty Laptop\"" },
                linuxEtcHostname = { "thinkpad-x1" },
                linuxProcHostname = { "proc-host" },
                envVar = { "env-host" },
                macComputerName = { null },
                macLocalHostName = { null },
                inetHostName = { "inet-host" }
            )
        )

        assertEquals(
            "thinkpad-x1",
            resolveJvmDeviceName(
                platformType = DevicePlatformType.LINUX,
                osDisplayName = "Linux",
                userName = "alice",
                linuxMachineInfo = { null },
                linuxEtcHostname = { "thinkpad-x1.local" },
                linuxProcHostname = { "proc-host" },
                envVar = { "env-host" },
                macComputerName = { null },
                macLocalHostName = { null },
                inetHostName = { "inet-host" }
            )
        )

        assertEquals(
            "alice's Linux PC",
            resolveJvmDeviceName(
                platformType = DevicePlatformType.LINUX,
                osDisplayName = "Linux",
                userName = "alice",
                linuxMachineInfo = { null },
                linuxEtcHostname = { "localhost" },
                linuxProcHostname = { null },
                envVar = { null },
                macComputerName = { null },
                macLocalHostName = { null },
                inetHostName = { "127.0.0.1" }
            )
        )
    }

    @Test
    fun resolveJvmDeviceName_windowsAndMacFollowExpectedPriority() {
        assertEquals(
            "GAMING-RIG",
            resolveJvmDeviceName(
                platformType = DevicePlatformType.WINDOWS,
                osDisplayName = "Windows",
                userName = "bob",
                linuxMachineInfo = { null },
                linuxEtcHostname = { null },
                linuxProcHostname = { null },
                envVar = { if (it == "COMPUTERNAME") "GAMING-RIG" else null },
                macComputerName = { null },
                macLocalHostName = { null },
                inetHostName = { "fallback-host" }
            )
        )

        assertEquals(
            "MacBook Pro",
            resolveJvmDeviceName(
                platformType = DevicePlatformType.MACOS,
                osDisplayName = "macOS",
                userName = "carol",
                linuxMachineInfo = { null },
                linuxEtcHostname = { null },
                linuxProcHostname = { null },
                envVar = { null },
                macComputerName = { "MacBook Pro" },
                macLocalHostName = { "MacBook-Pro.local" },
                inetHostName = { "inet-host" }
            )
        )
    }

    @Test
    fun jvmPlatform_defaultDeviceNameIsNonBlank() {
        val deviceName = JVMPlatform().defaultDeviceName
        assertTrue(deviceName.isNotBlank())
    }
}
