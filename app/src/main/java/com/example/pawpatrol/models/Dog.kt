package com.example.pawpatrol.models

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "dogs",
    foreignKeys = [
        ForeignKey(
            entity = Customer::class,
            parentColumns = ["phone"],
            childColumns = ["customerPhone"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("customerPhone")]
)
data class Dog(
    @PrimaryKey
    val dogId: Long,
    val name: String,
    val breed: String,
    val size: String,
    val customerPhone: String,
    val specialInstructions: String = "" // Added this property with a default empty string
)