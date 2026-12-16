package com.hz_apps.foldershare.core.explorer.model

enum class SortField {
    NAME,
    SIZE,
    DATE,
    TYPE;

    companion object {
        fun fromStorageValue(value: String?): SortField {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: NAME
        }
    }
}

enum class SortDirection {
    ASCENDING,
    DESCENDING;

    companion object {
        fun fromStorageValue(value: String?): SortDirection {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: ASCENDING
        }
    }
}

data class FileSortOption(
    val field: SortField = SortField.NAME,
    val direction: SortDirection = SortDirection.ASCENDING,
    val directoriesFirst: Boolean = true,
    val showHiddenFiles: Boolean = false
)
