package com.hz_apps.foldershare.core.explorer.model

enum class FileViewMode(val label: String) {
    COMPACT("Compact"),
    DETAILED("Detailed");

    companion object {
        fun fromStorageValue(value: String?): FileViewMode {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: COMPACT
        }
    }
}
