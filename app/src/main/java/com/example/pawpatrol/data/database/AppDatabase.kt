package com.example.pawpatrol.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.pawpatrol.data.converter.Converters
import com.example.pawpatrol.data.dao.CustomerDao
import com.example.pawpatrol.data.dao.DogDao
import com.example.pawpatrol.data.dao.WalkDao
import com.example.pawpatrol.models.Customer
import com.example.pawpatrol.models.Dog
import com.example.pawpatrol.models.Walk
import com.example.pawpatrol.models.WalkDogCrossRef

@Database(
    entities = [
        Customer::class,
        Dog::class,
        Walk::class,
        WalkDogCrossRef::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun customerDao(): CustomerDao
    abstract fun dogDao(): DogDao
    abstract fun walkDao(): WalkDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "pawpatrol_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}