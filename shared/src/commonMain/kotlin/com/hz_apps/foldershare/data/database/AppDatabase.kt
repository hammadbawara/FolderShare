package com.hz_apps.foldershare.data.database

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.Dispatchers

@Database(
    entities = [
        FolderConfigEntity::class,
        ServerConfigEntity::class,
        DeviceCredentialEntity::class,
        ClientPreferenceEntity::class
    ],
    version = 9,
    exportSchema = false
)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun folderConfigDao(): FolderConfigDao
    abstract fun serverConfigDao(): ServerConfigDao
    abstract fun deviceCredentialDao(): DeviceCredentialDao
    abstract fun clientPreferenceDao(): ClientPreferenceDao
}

// The Room compiler generates the actual implementation of this constructor.
@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase>

private val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `client_preference` (`id` INTEGER NOT NULL, `isTransferShowMoreExpanded` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )
    }
}

private val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "ALTER TABLE `client_preference` ADD COLUMN `hasCompletedOnboarding` INTEGER NOT NULL DEFAULT 0"
        )
    }
}

private val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "ALTER TABLE `client_preference` ADD COLUMN `explorerItemSize` TEXT NOT NULL DEFAULT 'MEDIUM'"
        )
        connection.execSQL(
            "ALTER TABLE `client_preference` ADD COLUMN `showExplorerStatusBar` INTEGER NOT NULL DEFAULT 0"
        )
    }
}

private val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `client_preference_new` (
                `id` INTEGER NOT NULL,
                `isTransferShowMoreExpanded` INTEGER NOT NULL,
                `hasCompletedOnboarding` INTEGER NOT NULL,
                `explorerItemSize` TEXT NOT NULL,
                `explorerViewMode` TEXT NOT NULL,
                `explorerSortField` TEXT NOT NULL,
                `explorerSortDirection` TEXT NOT NULL,
                `explorerDirectoriesFirst` INTEGER NOT NULL,
                `explorerShowHiddenFiles` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        connection.execSQL(
            """
            INSERT INTO `client_preference_new` (
                `id`, `isTransferShowMoreExpanded`, `hasCompletedOnboarding`, `explorerItemSize`,
                `explorerViewMode`, `explorerSortField`, `explorerSortDirection`, `explorerDirectoriesFirst`, `explorerShowHiddenFiles`
            )
            SELECT `id`, `isTransferShowMoreExpanded`, `hasCompletedOnboarding`, `explorerItemSize`,
                'COMPACT', 'NAME', 'ASCENDING', 1, 0
            FROM `client_preference`
            """.trimIndent()
        )
        connection.execSQL("DROP TABLE `client_preference`")
        connection.execSQL("ALTER TABLE `client_preference_new` RENAME TO `client_preference`")
    }
}

fun getRoomDatabase(
    builder: RoomDatabase.Builder<AppDatabase>
): AppDatabase {
    return builder
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .addMigrations(MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9)
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()
}
