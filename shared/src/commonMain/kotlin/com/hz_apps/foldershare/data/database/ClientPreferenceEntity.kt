package com.hz_apps.foldershare.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "client_preference")
data class ClientPreferenceEntity(
    @PrimaryKey val id: Int = 1,
    val isTransferShowMoreExpanded: Boolean = false,
    val hasCompletedOnboarding: Boolean = false,
    val explorerItemSize: String = "MEDIUM",
    val explorerViewMode: String = "COMPACT",
    val explorerSortField: String = "NAME",
    val explorerSortDirection: String = "ASCENDING",
    val explorerDirectoriesFirst: Boolean = true,
    val explorerShowHiddenFiles: Boolean = false
)
