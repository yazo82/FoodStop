package com.example.pawpatrol.models

import androidx.room.Embedded
import androidx.room.Relation

data class CustomerWithDogs(
    @Embedded
    val customer: Customer,
    @Relation(
        parentColumn = "phone",
        entityColumn = "owner_phone"
    )
    val dogs: List<Dog>
)