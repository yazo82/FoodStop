package com.example.pawpatrol.data.repository

import androidx.room.withTransaction
import com.example.pawpatrol.data.database.AppDatabase
import com.example.pawpatrol.models.Customer
import com.example.pawpatrol.models.Dog
import com.example.pawpatrol.models.Payment
import com.example.pawpatrol.models.Walk
import com.example.pawpatrol.models.WalkDogCrossRef
import com.example.pawpatrol.models.WalkStatus
import com.example.pawpatrol.models.WalkWithDogs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PawPatrolRepository @Inject constructor(
    private val database: AppDatabase
) : IPawPatrolRepository {
    
    // Customer operations
    override suspend fun insertCustomer(customer: Customer) {
        database.customerDao().insert(customer)
    }

    override suspend fun updateCustomer(customer: Customer) {
        database.customerDao().update(customer)
    }

    override suspend fun deleteCustomer(customer: Customer) {
        database.customerDao().delete(customer)
    }

    override fun getCustomerByPhone(phone: String): Flow<Customer?> {
        return database.customerDao().getCustomerByPhone(phone)
    }

    // Add these methods to your CustomerDao if they don't exist
    override fun checkCustomerExists(phone: String): Flow<Boolean> {
        return database.customerDao().getCustomerByPhone(phone).map { it != null }
    }

    override fun getAllCustomers(): Flow<List<Customer>> {
        return database.customerDao().getAllCustomers()
    }

    override fun searchCustomers(query: String): Flow<List<Customer>> {
        val searchQuery = "%$query%"
        // Add this method to your CustomerDao
        return database.customerDao().searchCustomers(searchQuery)
    }

    // Dog operations
    override suspend fun insertDog(dog: Dog) {
        database.dogDao().insertDog(dog)
    }

    override suspend fun updateDog(dog: Dog) {
        database.dogDao().updateDog(dog)
    }

    override suspend fun deleteDog(dog: Dog) {
        database.dogDao().deleteDog(dog)
    }

    override suspend fun getDogById(dogId: String): Dog? {
        return database.dogDao().getDogById(dogId)
    }

    override fun getDogsByOwner(ownerPhone: String): Flow<List<Dog>> {
        return database.dogDao().getDogsByOwner(ownerPhone)
    }

    override suspend fun getDogsByOwnerSync(ownerPhone: String): List<Dog> {
        return database.dogDao().getDogsByOwnerSync(ownerPhone)
    }

    override suspend fun getDogsForCustomer(ownerPhone: String): List<Dog> {
        return database.dogDao().getDogsByOwnerSync(ownerPhone)
    }

    override fun getAllDogs(): Flow<List<Dog>> {
        return database.dogDao().getAllDogs()
    }

    // Walk operations
    override suspend fun getWalkWithDogs(walkId: Long): WalkWithDogs? {
        return database.walkDao().getWalkById(walkId)  // Changed from getWalkWithDogs to getWalkById
    }

    override suspend fun insertWalk(walk: Walk): Long {
        return database.walkDao().insertWalk(walk)
    }

    override suspend fun updateWalk(walk: Walk) {
        database.walkDao().updateWalk(walk)
    }

    // Add the missing methods to your PawPatrolRepository class
    // Fix the missing methods to use database.walkDao() instead of walkDao
    override suspend fun insertWalkDogCrossRefs(crossRefs: List<WalkDogCrossRef>) {
        database.walkDao().insertWalkDogCrossRefs(crossRefs)
    }

    override suspend fun deleteWalk(walk: Walk) {
        database.walkDao().deleteWalk(walk)
    }

    override suspend fun deleteWalkDogCrossRefsByWalkId(walkId: Long) {
        database.walkDao().deleteWalkDogCrossRefsByWalkId(walkId)
    }

    override fun getAllWalks(): Flow<List<Walk>> {
        return database.walkDao().getAllWalks().map { walkWithDogsList ->
            walkWithDogsList.map { it.walk }
        }
    }
    
    override fun getWalksByStatus(status: WalkStatus): Flow<List<Walk>> {
        return database.walkDao().getWalksByStatus(status).map { walkWithDogsList ->
            walkWithDogsList.map { it.walk }
        }
    }
    
    // Add this method to get a walk by ID
    override suspend fun getWalkById(walkId: Long): Walk? {
        return database.walkDao().getWalkById(walkId)?.walk
    }
    
    // Transaction support
    override suspend fun runInTransaction(block: suspend () -> Unit) {
        database.withTransaction {
            block()
        }
    }

    // Add these implementations to your existing repository class

    // Payment methods
    override suspend fun insertPayment(payment: Payment): Long {
        return database.paymentDao().insertPayment(payment)
    }
    
    override suspend fun updatePayment(payment: Payment) {
        database.paymentDao().updatePayment(payment)
    }
    
    override suspend fun deletePayment(payment: Payment) {
        database.paymentDao().deletePayment(payment)
    }
    
    override suspend fun getPaymentById(paymentId: Long): Payment? {
        return database.paymentDao().getPaymentById(paymentId)
    }
    
    override fun getPaymentsByWalk(walkId: Long): Flow<List<Payment>> {
        return database.paymentDao().getPaymentsByWalk(walkId)
    }
    
    override fun getPaymentsByCustomer(customerPhone: String): Flow<List<Payment>> {
        return database.paymentDao().getPaymentsByCustomer(customerPhone)
    }
    
    override fun getAllPayments(): Flow<List<Payment>> {
        return database.paymentDao().getAllPayments()
    }
    
    override fun getPaymentsByStatus(isPaid: Boolean): Flow<List<Payment>> {
        return if (isPaid) {
            // Fully paid payments (amountOutstanding <= 0)
            database.paymentDao().getFullyPaidPayments()
        } else {
            // Outstanding payments (amountOutstanding > 0)
            database.paymentDao().getOutstandingPayments()
        }
    }
    
    // Update these methods to correctly filter payments based on outstanding amounts
    
    override fun getPendingPayments(): Flow<List<Payment>> {
        // Return payments where amountOutstanding > 0
        return database.paymentDao().getAllPayments().map { payments ->
            payments.filter { it.amountOutstanding > 0 }
        }
    }
    
    override fun getCompletedPayments(): Flow<List<Payment>> {
        // Return payments where amountOutstanding <= 0
        return database.paymentDao().getAllPayments().map { payments ->
            payments.filter { it.amountOutstanding <= 0 }
        }
    }

    // Add this method to implement the missing abstract function
    override fun getWalksByCustomer(customerPhone: String): Flow<List<Walk>> {
        return database.walkDao().getWalksByCustomer(customerPhone).map { walkWithDogsList ->
            walkWithDogsList.map { it.walk }
        }
    }
    
    // Add this method to your PawPatrolRepository class
    override fun getAllWalkDogCrossRefs(): Flow<List<WalkDogCrossRef>> {
        return database.walkDao().getAllWalkDogCrossRefs()
    }
    
    override suspend fun updateCustomerReferences(oldPhone: String, newPhone: String) {
        database.withTransaction {
            // Update dogs owner references
            database.dogDao().updateDogOwnerReferences(oldPhone, newPhone)
            
            // Update walks customer references
            database.walkDao().updateWalkCustomerReferences(oldPhone, newPhone)
            
            // Update payments customer references
            database.paymentDao().updatePaymentCustomerReferences(oldPhone, newPhone)
        }
    }
    
    // Example of proper usage of 'it' in a lambda
    override suspend fun deleteCustomerByPhone(phone: String) {
        database.withTransaction {
            val customer = database.customerDao().getCustomerByPhoneSync(phone)
            // Here 'it' refers to the non-null customer inside the let lambda
            customer?.let { nonNullCustomer ->
                database.customerDao().delete(nonNullCustomer)
            }
        }
    }
    
    // Add this method to implement the direct customer lookup
    override suspend fun getCustomerByPhoneDirectly(phone: String): Customer? {
        return database.customerDao().getCustomerByPhoneSync(phone)
    }
}