package com.example.pawpatrol.models

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = Walk::class,
            parentColumns = ["walkId"],
            childColumns = ["walkId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Customer::class,
            parentColumns = ["phone"],
            childColumns = ["customerPhone"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("walkId"),
        Index("customerPhone")
    ]
)
data class Payment(
    @PrimaryKey(autoGenerate = true)
    val paymentId: Long = 0,
    val walkId: Long,
    val customerPhone: String,
    val rateCharged: Double,
    val amountPaid: Double,
    val amountOutstanding: Double,
    val paymentDate: LocalDate,
    val paymentMethod: String,
    val notes: String? = null
)