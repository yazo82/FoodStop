package com.example.pawpatrol.viewmodels

import androidx.lifecycle.ViewModel
import com.example.pawpatrol.data.repository.IPawPatrolRepository
import com.example.pawpatrol.models.Customer
import com.example.pawpatrol.models.Payment
import com.example.pawpatrol.models.Walk
import com.example.pawpatrol.models.WalkWithDogs
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

@HiltViewModel
class PaymentViewModel @Inject constructor(
    private val repository: IPawPatrolRepository
) : ViewModel() {
    
    // Customer operations
    fun getAllCustomers(): Flow<List<Customer>> {
        return repository.getAllCustomers()
    }
    
    fun getCustomerByPhone(phone: String): Flow<Customer?> {
        return repository.getCustomerByPhone(phone)
    }
    
    fun searchCustomers(query: String): Flow<List<Customer>> {
        return repository.searchCustomers(query)
    }
    
    // Walk operations
    suspend fun getWalkWithDogs(walkId: Long): WalkWithDogs? {
        return repository.getWalkWithDogs(walkId)
    }
    
    fun getWalksForCustomer(customerPhone: String): Flow<List<Walk>> {
        return repository.getWalksByCustomer(customerPhone)
    }
    
    // Payment operations
    suspend fun insertPayment(payment: Payment): Long {
        // Ensure the payment has the correct outstanding amount
        val validatedPayment = validatePaymentAmount(payment)
        return repository.insertPayment(validatedPayment)
    }
    
    suspend fun updatePayment(payment: Payment) {
        // Ensure the payment has the correct outstanding amount
        val validatedPayment = validatePaymentAmount(payment)
        repository.updatePayment(validatedPayment)
    }
    
    // Helper method to ensure payment amounts are consistent
    private fun validatePaymentAmount(payment: Payment): Payment {
        // Calculate outstanding amount based on total and paid amounts
        val calculatedOutstanding = payment.rateCharged - payment.amountPaid
        
        // If the outstanding amount doesn't match the calculated value, update it
        return if (payment.amountOutstanding != calculatedOutstanding) {
            payment.copy(amountOutstanding = calculatedOutstanding)
        } else {
            payment
        }
    }

    
    suspend fun deletePayment(payment: Payment) {
        repository.deletePayment(payment)
    }
    
    suspend fun getPaymentById(paymentId: Long): Payment? {
        return repository.getPaymentById(paymentId)
    }
    
    fun getPaymentsByWalk(walkId: Long): Flow<List<Payment>> {
        return repository.getPaymentsByWalk(walkId)
    }
    
    fun getPaymentsByCustomer(customerPhone: String): Flow<List<Payment>> {
        return repository.getPaymentsByCustomer(customerPhone)
    }
    
    // Get all payments
    fun getAllPayments(): Flow<List<Payment>> {
        return repository.getAllPayments()
    }
    
    // Get fully paid payments (where amountOutstanding <= 0)
    fun getFullyPaidPayments(): Flow<List<Payment>> {
        return repository.getPaymentsByStatus(true)
    }
    
    // Get outstanding payments (where amountOutstanding > 0)
    fun getOutstandingPayments(): Flow<List<Payment>> {
        return repository.getPaymentsByStatus(false)
    }
    
    // New methods for the tabbed interface
    fun getPendingPayments(): Flow<List<Payment>> {
        return repository.getPendingPayments()
    }
    
    fun getCompletedPayments(): Flow<List<Payment>> {
        return repository.getCompletedPayments()
    }
}