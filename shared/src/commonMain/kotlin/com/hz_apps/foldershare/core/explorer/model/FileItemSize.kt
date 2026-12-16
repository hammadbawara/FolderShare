package com.hz_apps.foldershare.core.explorer.model

enum class FileItemSize(val label: String) {
    SMALL("Small"),
    MEDIUM("Medium"),
    LARGE("Large");

    companion object {
        fun fromStorageValue(value: String?): FileItemSize {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: MEDIUM
        }
    }
}
