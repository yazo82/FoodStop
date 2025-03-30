package com.example.pawpatrol.models

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.LocalTime

enum class WalkStatus {
    SCHEDULED,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED
}

@Entity(
    tableName = "walks",
    indices = [
        Index("customerPhone")
    ]
)
data class Walk(
    @PrimaryKey
    val walkId: Long,
    val customerPhone: String,
    val walkDate: LocalDate,
    val walkTime: String,
    val walkDuration: Int,
    val status: WalkStatus,
    val notes: String,  // Added comma here
    val completionNotes: String = ""
)

