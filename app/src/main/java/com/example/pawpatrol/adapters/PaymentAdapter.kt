package com.example.pawpatrol.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.pawpatrol.databinding.ItemPaymentBinding
import com.example.pawpatrol.models.Payment
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.util.Locale

class PaymentAdapter(
    private val onEditClick: (Payment) -> Unit = {},
    private val onDeleteClick: (Payment) -> Unit = {}
) : ListAdapter<Payment, PaymentAdapter.PaymentViewHolder>(PaymentDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PaymentViewHolder {
        val binding = ItemPaymentBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return PaymentViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PaymentViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class PaymentViewHolder(private val binding: ItemPaymentBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(payment: Payment) {
            val dateFormatter = DateTimeFormatter.ofPattern("MMM dd, yyyy")
            val currencyFormat = NumberFormat.getCurrencyInstance()

            binding.tvPaymentCustomer.text = payment.customerPhone
            binding.tvPaymentDate.text = "Date: ${payment.paymentDate.format(dateFormatter)}"
            binding.tvPaymentAmount.text = "Amount: ${currencyFormat.format(payment.rateCharged)}"
            binding.tvPaymentOutstanding.text = "Outstanding: ${currencyFormat.format(payment.amountOutstanding)}"
            
            // Set visibility of outstanding amount
            if (payment.amountOutstanding <= 0) {
                binding.tvPaymentOutstanding.visibility = View.GONE
            } else {
                binding.tvPaymentOutstanding.visibility = View.VISIBLE
            }

            // Set up button click listeners
            binding.btnEditPayment.setOnClickListener {
                onEditClick(payment)
            }
            
            binding.btnDeletePayment.setOnClickListener {
                onDeleteClick(payment)
            }
        }
    }

    class PaymentDiffCallback : DiffUtil.ItemCallback<Payment>() {
        override fun areItemsTheSame(oldItem: Payment, newItem: Payment): Boolean {
            return oldItem.paymentId == newItem.paymentId
        }

        override fun areContentsTheSame(oldItem: Payment, newItem: Payment): Boolean {
            return oldItem == newItem
        }
    }
}