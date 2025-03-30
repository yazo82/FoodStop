package com.example.pawpatrol.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.pawpatrol.models.Walk
import com.example.pawpatrol.models.WalkDogCrossRef
import com.example.pawpatrol.models.WalkStatus
import com.example.pawpatrol.models.WalkWithDogs
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface WalkDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWalk(walk: Walk): Long
    
    @Update
    suspend fun updateWalk(walk: Walk)
    
    @Delete
    suspend fun deleteWalk(walk: Walk)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWalkDogCrossRefs(crossRefs: List<WalkDogCrossRef>)
    
    @Query("DELETE FROM walk_dog_cross_ref WHERE walkId = :walkId")
    suspend fun deleteWalkDogCrossRefsByWalkId(walkId: Long)
    
    @Transaction
    @Query("SELECT * FROM walks WHERE walkId = :walkId")
    suspend fun getWalkById(walkId: Long): WalkWithDogs?
    
    @Transaction
    @Query("SELECT * FROM walks WHERE status = :status ORDER BY walkDate, walkTime")
    fun getWalksByStatus(status: WalkStatus): Flow<List<WalkWithDogs>>
    
    @Transaction
    @Query("SELECT * FROM walks ORDER BY walkDate, walkTime")
    fun getAllWalks(): Flow<List<WalkWithDogs>>
    
    @Transaction
    // Fix the field names to match your Walk entity
    @Query("SELECT * FROM walks WHERE customerPhone = :customerPhone ORDER BY walkDate DESC")
    fun getWalksByCustomer(customerPhone: String): Flow<List<WalkWithDogs>>
    
    @Transaction
    @Query("SELECT * FROM walks WHERE walkDate = :date ORDER BY walkTime")
    fun getWalksByDate(date: LocalDate): Flow<List<WalkWithDogs>>
    
    @Transaction
    @Query("SELECT * FROM walks WHERE walkDate >= :today AND status = :status ORDER BY walkDate, walkTime")
    fun getUpcomingWalks(today: LocalDate, status: WalkStatus = WalkStatus.SCHEDULED): Flow<List<WalkWithDogs>>
    
    @Query("SELECT * FROM walk_dog_cross_ref")
    fun getAllWalkDogCrossRefs(): Flow<List<WalkDogCrossRef>>
    
    /**
     * Updates all walk customer references from oldCustomerPhone to newCustomerPhone
     */
    @Query("UPDATE walks SET customerPhone = :newCustomerPhone WHERE customerPhone = :oldCustomerPhone")
    suspend fun updateWalkCustomerReferences(oldCustomerPhone: String, newCustomerPhone: String)
}