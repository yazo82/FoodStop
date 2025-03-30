package com.example.pawpatrol.dialogs

import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.view.Window
import com.example.pawpatrol.databinding.DialogEditPaymentBinding
import com.example.pawpatrol.models.Payment
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.util.Locale

class EditPaymentDialog(
    context: Context,
    private val payment: Payment,
    private val onSave: (Payment) -> Unit
) : Dialog(context) {

    private lateinit var binding: DialogEditPaymentBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        
        binding = DialogEditPaymentBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        // Set up the dialog
        setupDialog()
    }
    
    private fun setupDialog() {
        val currencyFormat = NumberFormat.getCurrencyInstance()
        val dateFormatter = DateTimeFormatter.ofPattern("MMM dd, yyyy")
        
        // Display payment info
        binding.tvCustomerName.text = payment.customerPhone
        binding.tvPaymentDate.text = payment.paymentDate.format(dateFormatter)
        binding.tvTotalAmount.text = "Total: ${currencyFormat.format(payment.rateCharged)}"
        
        // Set current outstanding amount
        binding.etOutstandingAmount.setText(payment.amountOutstanding.toString())
        
        // Set up buttons
        binding.btnCancel.setOnClickListener {
            dismiss()
        }
        
        binding.btnSave.setOnClickListener {
            try {
                val newOutstandingAmount = binding.etOutstandingAmount.text.toString().toDouble()
                
                // Ensure outstanding amount is not negative or greater than original
                if (newOutstandingAmount < 0) {
                    binding.tilOutstandingAmount.error = "Amount cannot be negative"
                    return@setOnClickListener
                }
                
                if (newOutstandingAmount > payment.rateCharged) {
                    binding.tilOutstandingAmount.error = "Cannot exceed total amount"
                    return@setOnClickListener
                }
                
                // Calculate new amount paid based on outstanding change
                val newAmountPaid = payment.rateCharged - newOutstandingAmount
                
                // Create updated payment
                val updatedPayment = payment.copy(
                    amountOutstanding = newOutstandingAmount,
                    amountPaid = newAmountPaid
                )
                onSave(updatedPayment)
                dismiss()
                
            } catch (e: NumberFormatException) {
                binding.tilOutstandingAmount.error = "Please enter a valid amount"
            }
        }
    }
}