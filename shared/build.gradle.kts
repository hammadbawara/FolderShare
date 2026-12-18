import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

abstract class GenerateAppBuildInfoTask : DefaultTask() {
    @get:Input
    abstract val appVersion: Property<String>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val dir = outputDir.get().asFile.resolve("com/hz_apps/foldershare")
        dir.mkdirs()
        val escapedVersion = appVersion.get().replace("\"", "\\\"")
        dir.resolve("AppBuildInfo.kt").writeText(
            """
            package com.hz_apps.foldershare

            internal object AppBuildInfo {
                const val VERSION: String = "$escapedVersion"
            }
            """.trimIndent() + "\n"
        )
    }
}

val appVersionProvider = providers.gradleProperty("appVersion")
    .orElse(providers.environmentVariable("APP_VERSION"))
    .orElse("1.0.0")

val generateAppBuildInfo = tasks.register<GenerateAppBuildInfoTask>("generateAppBuildInfo") {
    appVersion.set(appVersionProvider)
    outputDir.set(layout.buildDirectory.dir("generated/source/buildInfo/commonMain/kotlin"))
}

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

val isDesktopOnly = providers.gradleProperty("desktopOnly").orNull?.toBoolean() == true

if (!isDesktopOnly) {
    apply(plugin = libs.plugins.androidMultiplatformLibrary.get().pluginId)
}

kotlin {
    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    jvm()
    
    if (!isDesktopOnly) {
        (this as org.gradle.api.plugins.ExtensionAware).extensions.configure<com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget>("android") {
            namespace = "com.hz_apps.foldershare.shared"
            compileSdk {
                version = release(libs.versions.android.compileSdk.get().toInt()) {
                    minorApiLevel = 1
                }
            }
            minSdk = libs.versions.android.minSdk.get().toInt()

            compilerOptions {
                jvmTarget.set(JvmTarget.JVM_11)
            }
            androidResources {
                enable = true
            }
            withHostTest {
                isIncludeAndroidResources = true
            }
            withDeviceTestBuilder {
                sourceSetTreeName = "test"
            }.configure {
                instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
            }
        }
    }
    
    sourceSets {
        commonMain.get().kotlin.srcDir(generateAppBuildInfo)

        val jvmAndAndroidMain = create("jvmAndAndroidMain") {
            dependsOn(commonMain.get())
        }
        if (!isDesktopOnly) {
            findByName("androidMain")?.dependsOn(jvmAndAndroidMain)
        }
        
        val desktopMain = create("desktopMain") {
            dependsOn(jvmAndAndroidMain)
        }
        val linuxMain = create("linuxMain") {
            dependsOn(desktopMain)
        }
        jvmMain.get().dependsOn(linuxMain)

        jvmAndAndroidMain.dependencies {
            implementation(libs.ktor.server.netty)
            implementation(libs.ktor.network.tls.certificates)
            implementation(libs.ktor.client.okhttp)
        }

        if (!isDesktopOnly) {
            findByName("androidMain")?.dependencies {
                implementation(libs.compose.uiToolingPreview)
                implementation(libs.compose.uiTooling)
                implementation(libs.koin.android)
                implementation(libs.jmdns)
                implementation(libs.androidx.activity.compose)
            }
        }
        jvmMain.dependencies {
            implementation(libs.jmdns)
        }

        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.material.icons.extended)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)

            // Navigation 3 (JetBrains Compose Multiplatform)
            implementation(libs.jetbrains.navigation3.ui)
            implementation(libs.jetbrains.lifecycle.viewmodelNavigation3)
            implementation(libs.jetbrains.material3.adaptiveNavigation3)
            implementation(libs.compose.material3.adaptive.navigation.suite)

            // Koin
            api(libs.koin.core)
            api(libs.koin.compose)
            api(libs.koin.compose.viewmodel)

            // Ktor
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.kotlinx.json)
            implementation(libs.ktor.client.logging)
            implementation(libs.kotlinx.serialization.json)
            
            // Ktor Server Core
            implementation(libs.ktor.server.core)
            implementation(libs.ktor.server.partial.content)
            implementation(libs.ktor.server.cors)

            // KSoup XML Parser
            implementation(libs.ksoup)

            // Room KMP
            implementation(libs.room.runtime)
            implementation(libs.sqlite.bundled)

            // FileKit
            api(libs.filekit.core)
            api(libs.filekit.dialogs.compose)

            // Okio
            api(libs.okio)

            // Logging
            api(libs.kermit)

            // Material Color Utilities (seed-based M3 scheme generation)
            implementation(libs.materialkolor.material3)
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    if (!isDesktopOnly) {
        add("androidRuntimeClasspath", libs.compose.uiTooling)
        add("kspAndroid", libs.room.compiler)
    }
    add("kspJvm", libs.room.compiler)
}