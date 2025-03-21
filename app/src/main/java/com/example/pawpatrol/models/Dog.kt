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
            childColumns = ["ownerPhone"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("ownerPhone")]
)
data class Dog(
    @PrimaryKey
    val dogId: Long, // This is Long, not String
    val name: String,
    val breed: String,
    val size: String,
    val ownerPhone: String,
    val specialInstructions: String = ""
    // Note: There's no 'age' field here
)