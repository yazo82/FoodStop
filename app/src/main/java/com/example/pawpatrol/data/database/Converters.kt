package com.example.pawpatrol.data.database

import androidx.room.TypeConverter
import com.example.pawpatrol.models.WalkStatus
import java.time.LocalDate
import java.time.LocalTime

class Converters {
    @TypeConverter
    fun fromLocalDate(value: LocalDate?): String? {
        return value?.toString()
    }
    
    @TypeConverter
    fun toLocalDate(value: String?): LocalDate? {
        return value?.let { LocalDate.parse(it) }
    }
    
    @TypeConverter
    fun fromLocalTime(value: LocalTime?): String? {
        return value?.toString()
    }
    
    @TypeConverter
    fun toLocalTime(value: String?): LocalTime? {
        return value?.let { LocalTime.parse(it) }
    }
    
    @TypeConverter
    fun fromWalkStatus(value: WalkStatus): String {
        return value.name
    }
    
    @TypeConverter
    fun toWalkStatus(value: String): WalkStatus {
        return WalkStatus.valueOf(value)
    }
}