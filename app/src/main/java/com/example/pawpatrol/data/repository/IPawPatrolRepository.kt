package com.example.pawpatrol.data.repository

import com.example.pawpatrol.models.Customer
import com.example.pawpatrol.models.Dog
import com.example.pawpatrol.models.Payment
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
    suspend fun getCustomerByPhoneDirectly(phone: String): Customer?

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
    
    // Walk methods
    suspend fun getWalkById(walkId: Long): Walk?
    suspend fun deleteWalk(walk: Walk)
    suspend fun deleteWalkDogCrossRefsByWalkId(walkId: Long)
    fun getWalksByCustomer(customerPhone: String): Flow<List<Walk>>
    
    // Payment operations
    suspend fun insertPayment(payment: Payment): Long
    suspend fun updatePayment(payment: Payment)
    suspend fun deletePayment(payment: Payment)
    suspend fun getPaymentById(paymentId: Long): Payment?
    fun getPaymentsByWalk(walkId: Long): Flow<List<Payment>>
    fun getPaymentsByCustomer(customerPhone: String): Flow<List<Payment>>
    // Add these methods to the interface
    fun getPendingPayments(): Flow<List<Payment>>
    fun getCompletedPayments(): Flow<List<Payment>>
    
    // Get all payments
    fun getAllPayments(): Flow<List<Payment>>
    
    // Get payments by status (paid or outstanding)
    fun getPaymentsByStatus(isPaid: Boolean): Flow<List<Payment>>
    
    // Add this method to get all walk-dog cross references
    fun getAllWalkDogCrossRefs(): Flow<List<WalkDogCrossRef>>
    suspend fun updateCustomerReferences(oldPhone: String, newPhone: String)
        suspend fun deleteCustomerByPhone(phone: String)
}