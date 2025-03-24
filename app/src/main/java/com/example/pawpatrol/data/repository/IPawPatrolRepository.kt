package com.example.pawpatrol.data.repository

import com.example.pawpatrol.models.Customer
import com.example.pawpatrol.models.Dog
import com.example.pawpatrol.models.Walk
import com.example.pawpatrol.models.WalkDogCrossRef
import com.example.pawpatrol.models.WalkStatus
import com.example.pawpatrol.models.WalkWithDogs
import kotlinx.coroutines.flow.Flow

interface IPawPatrolRepository {
    // Customer operations
    suspend fun insertCustomer(customer: Customer)
    suspend fun updateCustomer(customer: Customer)
    suspend fun deleteCustomer(customer: Customer)
    fun getCustomerByPhone(phone: String): Flow<Customer?>
    fun checkCustomerExists(phone: String): Flow<Boolean>
    fun getAllCustomers(): Flow<List<Customer>>
    fun searchCustomers(query: String): Flow<List<Customer>>

    // Dog operations
    suspend fun insertDog(dog: Dog)
    suspend fun updateDog(dog: Dog)
    suspend fun deleteDog(dog: Dog)
    suspend fun getDogById(dogId: String): Dog?
    fun getDogsByOwner(ownerPhone: String): Flow<List<Dog>>
    suspend fun getDogsByOwnerSync(ownerPhone: String): List<Dog>
    suspend fun getDogsForCustomer(ownerPhone: String): List<Dog>
    fun getAllDogs(): Flow<List<Dog>>

    // Walk operations
    suspend fun getWalkWithDogs(walkId: Long): WalkWithDogs?
    suspend fun insertWalk(walk: Walk): Long
    suspend fun updateWalk(walk: Walk)
    suspend fun insertWalkDogCrossRefs(crossRefs: List<WalkDogCrossRef>)
    fun getAllWalks(): Flow<List<Walk>>
    fun getWalksByStatus(status: WalkStatus): Flow<List<Walk>>

    // Transaction support
    suspend fun runInTransaction(block: suspend () -> Unit)
    
    // Add these methods to your interface
    suspend fun getWalkById(walkId: Long): Walk?
    suspend fun deleteWalk(walk: Walk)
    suspend fun deleteWalkDogCrossRefsByWalkId(walkId: Long)
}