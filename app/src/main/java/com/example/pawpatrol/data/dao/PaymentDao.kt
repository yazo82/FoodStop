package com.example.pawpatrol.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.pawpatrol.models.Payment
import kotlinx.coroutines.flow.Flow

@Dao
interface PaymentDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: Payment): Long

    @Update
    suspend fun updatePayment(payment: Payment)

    @Delete
    suspend fun deletePayment(payment: Payment)

    @Query("SELECT * FROM payments WHERE paymentId = :paymentId")
    suspend fun getPaymentById(paymentId: Long): Payment?

    @Query("SELECT * FROM payments WHERE walkId = :walkId")
    fun getPaymentsByWalk(walkId: Long): Flow<List<Payment>>

    @Query("SELECT * FROM payments WHERE customerPhone = :customerPhone")
    fun getPaymentsByCustomer(customerPhone: String): Flow<List<Payment>>

    @Query("SELECT * FROM payments WHERE amountOutstanding > 0 ORDER BY paymentDate DESC")
    fun getPendingPayments(): Flow<List<Payment>>

    @Query("SELECT * FROM payments WHERE amountOutstanding <= 0 ORDER BY paymentDate DESC")
    fun getCompletedPayments(): Flow<List<Payment>>

    @Query("SELECT * FROM payments ORDER BY paymentDate DESC")
    fun getAllPayments(): Flow<List<Payment>>
    
    @Query("SELECT * FROM payments WHERE amountOutstanding <= 0 ORDER BY paymentDate DESC")
    fun getFullyPaidPayments(): Flow<List<Payment>>
    
    @Query("SELECT * FROM payments WHERE amountOutstanding > 0 ORDER BY paymentDate DESC")
    fun getOutstandingPayments(): Flow<List<Payment>>

    /**
     * Updates all payment customer references from oldCustomerPhone to newCustomerPhone
     */
    @Query("UPDATE payments SET customerPhone = :newCustomerPhone WHERE customerPhone = :oldCustomerPhone")
    suspend fun updatePaymentCustomerReferences(oldCustomerPhone: String, newCustomerPhone: String)
}