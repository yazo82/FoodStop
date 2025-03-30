package com.example.pawpatrol.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.pawpatrol.data.converter.Converters
import com.example.pawpatrol.data.dao.CustomerDao
import com.example.pawpatrol.data.dao.DogDao
import com.example.pawpatrol.data.dao.PaymentDao
import com.example.pawpatrol.data.dao.WalkDao
import com.example.pawpatrol.models.Customer
import com.example.pawpatrol.models.Dog
import com.example.pawpatrol.models.Payment
import com.example.pawpatrol.models.Walk
import com.example.pawpatrol.models.WalkDogCrossRef

@Database(
    entities = [Customer::class, Dog::class, Walk::class, WalkDogCrossRef::class, Payment::class],
    version = 2,  // Increment this from 1 to 2
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun customerDao(): CustomerDao
    abstract fun dogDao(): DogDao
    abstract fun walkDao(): WalkDao
    abstract fun paymentDao(): PaymentDao  // Add this line
    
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
                .fallbackToDestructiveMigration() // This will handle the version change
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}