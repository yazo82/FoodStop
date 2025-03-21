package com.example.pawpatrol.models

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "customers")
data class Customer(
    val name: String,
    @PrimaryKey
    val phone: String,
    val email: String?,  // Changed from String to String?
    val address: String
)