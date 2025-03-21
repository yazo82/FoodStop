package com.example.pawpatrol.models

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "walk_dog_cross_ref",
    primaryKeys = ["walkId", "dogId"],
    indices = [
        Index("walkId"),
        Index("dogId")
    ]
)
data class WalkDogCrossRef(
    val walkId: Long,
    val dogId: Long
)