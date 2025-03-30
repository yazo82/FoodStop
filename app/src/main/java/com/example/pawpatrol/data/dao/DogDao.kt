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
    
    // Change this query to use customerPhone instead of ownerPhone
    @Query("SELECT * FROM dogs WHERE customerPhone = :ownerPhone")
    fun getDogsByOwner(ownerPhone: String): Flow<List<Dog>>
    
    // Also fix this query if it exists
    @Query("SELECT * FROM dogs WHERE customerPhone = :ownerPhone")
    suspend fun getDogsByOwnerSync(ownerPhone: String): List<Dog>
    
    @Query("SELECT * FROM dogs ORDER BY name ASC")
    fun getAllDogs(): Flow<List<Dog>>
    
    /**
     * Updates all dog owner references from oldOwnerPhone to newOwnerPhone
     */
    @Query("UPDATE dogs SET customerPhone = :newOwnerPhone WHERE customerPhone = :oldOwnerPhone")
    suspend fun updateDogOwnerReferences(oldOwnerPhone: String, newOwnerPhone: String)
}