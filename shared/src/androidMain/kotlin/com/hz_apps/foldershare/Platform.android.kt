package com.hz_apps.foldershare

import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.provider.Settings
import com.hz_apps.foldershare.core.discovery.AndroidContextProvider
import com.hz_apps.foldershare.core.discovery.DeviceCategory
import com.hz_apps.foldershare.core.discovery.DevicePlatformType

class AndroidPlatform : Platform {
    override val isTv: Boolean by lazy {
        val context = AndroidContextProvider.applicationContext
        val uiModeManager = context?.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        val isTelevisionMode = uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
        val hasLeanback = context?.packageManager?.let { pm ->
            pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK) ||
                @Suppress("DEPRECATION")
                pm.hasSystemFeature(PackageManager.FEATURE_TELEVISION)
        } == true
        val devInfo = "${Build.BRAND} ${Build.MANUFACTURER} ${Build.MODEL} ${Build.DEVICE} ${Build.PRODUCT}".lowercase()
        val devMatches = devInfo.contains("tv") || devInfo.contains("box") || devInfo.contains("shield") ||
            devInfo.contains("bravia") || devInfo.contains("firetv") || devInfo.contains("googletv")
        isTelevisionMode || hasLeanback || devMatches
    }

    override val platformType: DevicePlatformType = if (isTv) DevicePlatformType.ANDROID_TV else DevicePlatformType.ANDROID

    override val category: DeviceCategory = if (isTv) DeviceCategory.TV else DeviceCategory.PHONE

    override val name: String = if (isTv) "Android TV" else "Android"

    override val defaultDeviceName: String by lazy {
        val contentResolver = AndroidContextProvider.applicationContext?.contentResolver
        val globalDeviceName = contentResolver?.let { cr ->
            runCatching { Settings.Global.getString(cr, Settings.Global.DEVICE_NAME) }.getOrNull()
        }
        val bluetoothName = contentResolver?.let { cr ->
            runCatching { Settings.Secure.getString(cr, "bluetooth_name") }.getOrNull()
        }
        resolveAndroidDeviceName(
            globalDeviceName = globalDeviceName,
            bluetoothName = bluetoothName,
            manufacturer = Build.MANUFACTURER.orEmpty(),
            model = Build.MODEL.orEmpty(),
            isTv = isTv
        )
    }

    override val appVersion: String by lazy {
        val context = AndroidContextProvider.applicationContext
        val versionName = if (context != null) {
            runCatching {
                val pm = context.packageManager
                val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(context.packageName, 0)
                }
                packageInfo.versionName
            }.getOrNull()
        } else {
            null
        }
        versionName?.takeIf { it.isNotBlank() } ?: AppBuildInfo.VERSION
    }
}

internal fun resolveAndroidDeviceName(
    globalDeviceName: String?,
    bluetoothName: String?,
    manufacturer: String,
    model: String,
    isTv: Boolean
): String {
    val configuredName = globalDeviceName?.trim()?.takeIf {
        it.isNotEmpty() && !it.equals("null", ignoreCase = true)
    }
    if (configuredName != null) return configuredName

    val btName = bluetoothName?.trim()?.takeIf {
        it.isNotEmpty() && !it.equals("null", ignoreCase = true)
    }
    if (btName != null) return btName

    val trimmedModel = model.trim()
    val trimmedManufacturer = manufacturer.trim()
    if (trimmedModel.isNotEmpty()) {
        return if (trimmedManufacturer.isNotEmpty() && !trimmedModel.startsWith(trimmedManufacturer, ignoreCase = true)) {
            val formattedManufacturer = trimmedManufacturer.replaceFirstChar {
                if (it.isLowerCase()) it.titlecase() else it.toString()
            }
            "$formattedManufacturer $trimmedModel"
        } else {
            trimmedModel
        }
    }
    return if (isTv) "Android TV" else "Android Device"
}

actual fun getPlatform(): Platform = AndroidPlatform()