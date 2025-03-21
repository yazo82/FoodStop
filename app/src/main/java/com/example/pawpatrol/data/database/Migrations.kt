package com.example.pawpatrol.data.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object Migrations {
    
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(database: SupportSQLiteDatabase) {
            // Create Walk table if it doesn't exist
            database.execSQL(
                "CREATE TABLE IF NOT EXISTS `walks` (" +
                "`walkId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`customerPhone` TEXT NOT NULL, " +
                "`walkDate` TEXT NOT NULL, " +
                "`walkTime` TEXT NOT NULL, " +
                "`duration` INTEGER NOT NULL, " +
                "`status` TEXT NOT NULL, " +
                "`notes` TEXT NOT NULL DEFAULT '', " +
                "`completionNotes` TEXT NOT NULL DEFAULT '')"
            )
            
            // Create WalkDogCrossRef table for many-to-many relationship
            database.execSQL(
                "CREATE TABLE IF NOT EXISTS `walk_dog_cross_ref` (" +
                "`walkId` INTEGER NOT NULL, " +
                "`dogId` INTEGER NOT NULL, " +
                "PRIMARY KEY(`walkId`, `dogId`))"
            )
            
            // Add foreign key constraints in a separate statement (optional but recommended)
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_walk_dog_cross_ref_walkId` ON `walk_dog_cross_ref` (`walkId`)"
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_walk_dog_cross_ref_dogId` ON `walk_dog_cross_ref` (`dogId`)"
            )
            
            // Create indices for walks table
            database.execSQL("CREATE INDEX IF NOT EXISTS `index_walks_customerPhone` ON `walks` (`customerPhone`)")
            database.execSQL("CREATE INDEX IF NOT EXISTS `index_walks_status` ON `walks` (`status`)")
        }
    }
}