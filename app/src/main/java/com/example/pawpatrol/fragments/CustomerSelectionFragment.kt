package com.example.pawpatrol.fragments

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.pawpatrol.adapters.CustomerAdapter
import com.example.pawpatrol.databinding.FragmentCustomerSelectionBinding
import com.example.pawpatrol.viewmodels.PawPatrolViewModel
import kotlinx.coroutines.launch

class CustomerSelectionFragment : Fragment() {
    private lateinit var binding: FragmentCustomerSelectionBinding
    private val viewModel: PawPatrolViewModel by activityViewModels()
    private lateinit var customerAdapter: CustomerAdapter  // Changed from adapter to customerAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupRecyclerView()
        
        // Load all customers initially
        viewModel.searchCustomers("")
        
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.customers.collect { customers ->
                customerAdapter.submitList(customers)  // Changed from adapter to customerAdapter
            }
        }
    }

    private fun setupRecyclerView() {
        customerAdapter = CustomerAdapter { customer ->
            // Handle customer click
            viewModel.setSelectedCustomer(customer)
            findNavController().navigateUp()
        }
        
        binding.rvCustomers.apply {  // Changed from recyclerView to rvCustomers
            layoutManager = LinearLayoutManager(requireContext())
            adapter = customerAdapter
        }
    }
    // Remove handleSelection() as we're now handling clicks in the adapter constructor
    private fun showEmptyState() {
        binding.apply {
            rvCustomers.visibility = View.GONE
            tvEmpty.visibility = View.VISIBLE
            tvEmpty.text = "No customers found. Please add customers first."
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        viewModel.clearSelectedCustomer()
    }
}