package com.example.pawpatrol.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.pawpatrol.adapters.PaymentAdapter
import com.example.pawpatrol.databinding.FragmentPaymentListBinding
import com.example.pawpatrol.dialogs.EditPaymentDialog
import com.example.pawpatrol.models.Payment
import com.example.pawpatrol.viewmodels.PaymentViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class PaymentListFragment : Fragment() {
    private var _binding: FragmentPaymentListBinding? = null
    private val binding get() = _binding!!
    private val viewModel: PaymentViewModel by viewModels()
    private var isFullyPaid: Boolean? = null
    private lateinit var adapter: PaymentAdapter
    
    companion object {
        private const val ARG_IS_FULLY_PAID = "is_fully_paid"
        
        fun newInstance(isFullyPaid: Boolean?): PaymentListFragment {
            return PaymentListFragment().apply {
                arguments = Bundle().apply {
                    isFullyPaid?.let { putBoolean(ARG_IS_FULLY_PAID, it) }
                }
            }
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            if (it.containsKey(ARG_IS_FULLY_PAID)) {
                isFullyPaid = it.getBoolean(ARG_IS_FULLY_PAID)
            }
        }
    }
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPaymentListBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        adapter = PaymentAdapter(
            onEditClick = { payment -> showEditPaymentDialog(payment) },
            onDeleteClick = { payment -> confirmDeletePayment(payment) }
        )
        
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter
        
        loadPayments()
    }
    
    private fun loadPayments() {
        viewLifecycleOwner.lifecycleScope.launch {
            when (isFullyPaid) {
                true -> viewModel.getFullyPaidPayments().collectLatest { payments ->
                    adapter.submitList(payments)
                    updateEmptyState(payments.isEmpty())
                }
                false -> viewModel.getOutstandingPayments().collectLatest { payments ->
                    adapter.submitList(payments)
                    updateEmptyState(payments.isEmpty())
                }
                null -> viewModel.getAllPayments().collectLatest { payments ->
                    adapter.submitList(payments)
                    updateEmptyState(payments.isEmpty())
                }
            }
        }
    }
    
    private fun showEditPaymentDialog(payment: Payment) {
        val dialog = EditPaymentDialog(requireContext(), payment) { updatedPayment ->
            viewLifecycleOwner.lifecycleScope.launch {
                viewModel.updatePayment(updatedPayment)
                // Reload payments to reflect changes and move to correct tab if needed
                loadPayments()
            }
        }
        dialog.show()
    }
    
    private fun confirmDeletePayment(payment: Payment) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete Payment")
            .setMessage("Are you sure you want to delete this payment?")
            .setPositiveButton("Delete") { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    viewModel.deletePayment(payment)
                    loadPayments()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun updateEmptyState(isEmpty: Boolean) {
        if (isEmpty) {
            binding.recyclerView.visibility = View.GONE
            binding.tvEmptyState.visibility = View.VISIBLE
            binding.tvEmptyState.text = when (isFullyPaid) {
                true -> "No completed payments"
                false -> "No outstanding payments"
                null -> "No payments found"
            }
        } else {
            binding.recyclerView.visibility = View.VISIBLE
            binding.tvEmptyState.visibility = View.GONE
        }
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}