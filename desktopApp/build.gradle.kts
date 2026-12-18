import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

configurations.configureEach {
    // Ktor Server Netty transitively pulls in native QUIC libraries for all 5 OS/arch targets (~11.7 MiB).
    // FolderShare only uses HTTP/1.1 + HTTPS/TLS connectors (no HTTP/3 / QUIC).
    exclude(group = "io.netty", module = "netty-codec-native-quic")
}

dependencies {
    implementation(project(":shared"))

    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutinesSwing)
    implementation(libs.jna.platform)

    implementation(libs.compose.uiToolingPreview)
}

val appRawVersion = (project.findProperty("appVersion") as? String)
    ?: System.getenv("APP_VERSION")
    ?: "1.0.0"
// jpackage on Windows strictly requires numeric version format (major.minor.build)
val appNumericVersion = Regex("""^(\d+(\.\d+){1,2})""").find(appRawVersion)?.value ?: "1.0.0"

val isAlphaBuild = (project.findProperty("alphaBuild") as? String)?.toBoolean()
    ?: System.getenv("ALPHA_BUILD")?.toBoolean()
    ?: false

val appPackageName = if (isAlphaBuild) "Folder Share Alpha" else "Folder Share"
val appArchiveBaseName = if (isAlphaBuild) "foldershare-alpha" else "foldershare"

compose.desktop {
    application {
        mainClass = "com.hz_apps.foldershare.MainKt"
        jvmArgs("-Dfoldershare.version=$appRawVersion")
        if (isAlphaBuild) {
            jvmArgs("-Dfoldershare.alpha=true")
        }

        buildTypes.release.proguard {
            isEnabled.set(true)
            optimize.set(false)
            obfuscate.set(false)
            configurationFiles.from(
                project.file("proguard-rules.pro"),
                project(":shared").file("proguard-rules.pro")
            )
        }

        nativeDistributions {
            targetFormats(TargetFormat.Deb, TargetFormat.Rpm, TargetFormat.AppImage, TargetFormat.Msi)
            packageName = appPackageName
            packageVersion = appNumericVersion
            description = "Folder Share - Zero-touch local network folder sharing & streaming"
            vendor = "HZ Apps"
            copyright = "© 2026 HZ Apps"

            modules(
                "java.instrument",
                "java.management",
                "java.naming",
                "jdk.jfr",
                "jdk.net",
                "jdk.security.auth",
                "jdk.unsupported"
            )

            linux {
                iconFile.set(
                    project.file(
                        if (isAlphaBuild) "src/main/resources/icons/icon-alpha.png"
                        else "src/main/resources/icons/icon.png"
                    )
                )
                menuGroup = "Network"
                debMaintainer = "HZ Apps <contact@hzapps.com>"
                rpmLicenseType = "GPL-3.0"
                shortcut = true
            }

            windows {
                iconFile.set(
                    project.file(
                        if (isAlphaBuild) "src/main/resources/icons/icon-alpha.ico"
                        else "src/main/resources/icons/icon.ico"
                    )
                )
                menuGroup = appPackageName
                shortcut = true
                dirChooser = true
                // Install under the current user's profile so the MSI does not
                // require administrator privileges or write to Program Files.
                perUserInstall = true
                menu = true
                upgradeUuid = if (isAlphaBuild) {
                    "a8c4e210-3b7d-4e92-8f11-9c2a5d6e7b30"
                } else {
                    "d7b5f543-9821-48cf-9a99-4c9182390f77"
                }
            }
        }
    }
}

val packageLinuxTarGz = tasks.register<Tar>("packageLinuxTarGz") {
    group = "distribution"
    description = "Packs the standalone Linux release distributable into a tar.gz archive."
    dependsOn("createReleaseDistributable")
    archiveBaseName.set(appArchiveBaseName)
    archiveVersion.set(appRawVersion)
    archiveClassifier.set("linux-x64")
    archiveExtension.set("tar.gz")
    compression = Compression.GZIP
    destinationDirectory.set(layout.buildDirectory.dir("release"))

    from(layout.buildDirectory.dir("compose/binaries/main-release/app/$appPackageName")) {
        into(appArchiveBaseName)
    }
}

val copyReleaseDeb = tasks.register<Copy>("copyReleaseDeb") {
    group = "distribution"
    description = "Copies the generated Debian installer package to build/release/"
    dependsOn("packageReleaseDeb")
    from(layout.buildDirectory.dir("compose/binaries/main-release/deb")) {
        include("*.deb")
    }
    into(layout.buildDirectory.dir("release"))
}

tasks.register("packageLinux") {
    group = "distribution"
    description = "Builds all optimized Linux release packages (.deb and .tar.gz) into build/release/"
    dependsOn(copyReleaseDeb, packageLinuxTarGz)
}

val packageWindowsZip = tasks.register<Zip>("packageWindowsZip") {
    group = "distribution"
    description = "Packs the standalone Windows release distributable into a zip archive."
    dependsOn("createReleaseDistributable")
    archiveBaseName.set(appArchiveBaseName)
    archiveVersion.set(appRawVersion)
    archiveClassifier.set("windows-x64")
    archiveExtension.set("zip")
    destinationDirectory.set(layout.buildDirectory.dir("release"))

    from(layout.buildDirectory.dir("compose/binaries/main-release/app/$appPackageName")) {
        into(appArchiveBaseName)
    }
}

val copyReleaseMsi = tasks.register<Copy>("copyReleaseMsi") {
    group = "distribution"
    description = "Copies the generated Windows MSI installer package to build/release/"
    dependsOn("packageReleaseMsi")
    from(layout.buildDirectory.dir("compose/binaries/main-release/msi")) {
        include("*.msi")
    }
    into(layout.buildDirectory.dir("release"))
}

tasks.register("packageWindows") {
    group = "distribution"
    description = "Builds all optimized Windows release packages (.msi and .zip) into build/release/"
    dependsOn(copyReleaseMsi, packageWindowsZip)
}
