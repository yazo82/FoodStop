package com.example.pawpatrol.models

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.LocalTime

enum class WalkStatus {
    SCHEDULED,
    COMPLETED,
    CANCELLED
}

@Entity(
    tableName = "walks",
    indices = [
        Index("customerPhone"),
        Index("status")
    ]
)
data class Walk(
    @PrimaryKey(autoGenerate = true)
    val walkId: Long = 0,
    val customerPhone: String,
    val walkDate: LocalDate,
    val walkTime: LocalTime,
    val duration: Int,  // in minutes
    val status: WalkStatus,
    val notes: String = "",
    val completionNotes: String = ""
)

