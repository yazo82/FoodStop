package com.example.pawpatrol.models

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation

data class WalkWithDogs(
    @Embedded val walk: Walk,
    @Relation(
        parentColumn = "walkId",
        entityColumn = "dogId",
        associateBy = Junction(WalkDogCrossRef::class)
    )
    val dogs: List<Dog>
)