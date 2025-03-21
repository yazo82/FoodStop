package com.example.pawpatrol.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.pawpatrol.models.Dog
import kotlinx.coroutines.flow.Flow

@Dao
interface DogDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDog(dog: Dog)
    
    @Update
    suspend fun updateDog(dog: Dog)
    
    @Delete
    suspend fun deleteDog(dog: Dog)
    
    @Query("SELECT * FROM dogs WHERE dogId = :dogId")
    suspend fun getDogById(dogId: String): Dog?
    
    @Query("SELECT * FROM dogs WHERE ownerPhone = :ownerPhone")
    fun getDogsByOwner(ownerPhone: String): Flow<List<Dog>>
    
    @Query("SELECT * FROM dogs WHERE ownerPhone = :ownerPhone")
    suspend fun getDogsByOwnerSync(ownerPhone: String): List<Dog>
    
    @Query("SELECT * FROM dogs ORDER BY name ASC")
    fun getAllDogs(): Flow<List<Dog>>
}