package com.example.pawpatrol.fragments

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.example.pawpatrol.R
import com.example.pawpatrol.adapters.CustomerAdapter
import com.example.pawpatrol.databinding.FragmentPaymentInfoBinding
import com.example.pawpatrol.models.Customer
import com.example.pawpatrol.viewmodels.PaymentViewModel
import com.google.android.material.tabs.TabLayoutMediator
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class PaymentInfoFragment : Fragment() {

    private var _binding: FragmentPaymentInfoBinding? = null
    private val binding get() = _binding!!
    private val viewModel: PaymentViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPaymentInfoBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupViewPager()
        
        binding.fabAddPayment.setOnClickListener {
            showAddPaymentDialog()
        }
    }
    
    private fun setupViewPager() {
        val pagerAdapter = PaymentPagerAdapter(this)
        binding.viewPager.adapter = pagerAdapter
        
        TabLayoutMediator(binding.tabLayout, binding.viewPager) { tab, position ->
            tab.text = when (position) {
                0 -> "Upcoming"
                1 -> "Completed"
                else -> "All Payments"
            }
        }.attach()
    }
    
    private fun showAddPaymentDialog() {
        // Show customer selection dialog
        showCustomerSelectionDialog { customer ->
            // Navigate to payment entry fragment for this customer
            findNavController().navigate(
                R.id.action_paymentInfoFragment_to_paymentInfoEntryFragment,
                Bundle().apply {
                    putString("customerPhone", customer.phone)
                }
            )
        }
    }
    
    private fun showCustomerSelectionDialog(onCustomerSelected: (Customer) -> Unit) {
        // Create dialog
        val dialog = Dialog(requireContext())
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        
        // Inflate a custom layout for the dialog
        val dialogView = layoutInflater.inflate(R.layout.dialog_customer_selection, null)
        dialog.setContentView(dialogView)
        
        // Set dialog width to match parent
        val layoutParams = WindowManager.LayoutParams()
        layoutParams.copyFrom(dialog.window?.attributes)
        layoutParams.width = WindowManager.LayoutParams.MATCH_PARENT
        dialog.window?.attributes = layoutParams
        
        // Find views in the dialog
        val searchView = dialogView.findViewById<androidx.appcompat.widget.SearchView>(R.id.searchView)
        val recyclerView = dialogView.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.recyclerView)
        val btnAddNewCustomer = dialogView.findViewById<Button>(R.id.btnAddNewCustomer)
        val tvNoCustomers = dialogView.findViewById<TextView>(R.id.tvNoCustomers)
        
        // Set up RecyclerView
        val customerAdapter = CustomerAdapter { customer ->
            onCustomerSelected(customer)
            dialog.dismiss()
        }
        
        recyclerView.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = customerAdapter
        }
        
        // Set up search functionality
        searchView.setOnQueryTextListener(object : androidx.appcompat.widget.SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                return false
            }
            
            override fun onQueryTextChange(newText: String?): Boolean {
                newText?.let { query ->
                    viewLifecycleOwner.lifecycleScope.launch {
                        viewModel.searchCustomers(query)
                    }
                }
                return true
            }
        })
        
        // Set up add new customer button
        btnAddNewCustomer.setOnClickListener {
            dialog.dismiss()
            findNavController().navigate(
                R.id.customerDataEntryFragment
            )
        }
        
        // Observe customers
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.getAllCustomers().collect { customers ->
                if (customers.isEmpty()) {
                    tvNoCustomers.visibility = View.VISIBLE
                    recyclerView.visibility = View.GONE
                } else {
                    tvNoCustomers.visibility = View.GONE
                    recyclerView.visibility = View.VISIBLE
                    customerAdapter.submitList(customers)
                }
            }
        }
        
        dialog.show()
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
    
    // ViewPager adapter for the different payment tabs
    private inner class PaymentPagerAdapter(fragment: Fragment) : FragmentStateAdapter(fragment) {
        override fun getItemCount(): Int = 3
        
        override fun createFragment(position: Int): Fragment {
            return when (position) {
                0 -> PaymentListFragment.newInstance(false) // Upcoming payments (with outstanding balance)
                1 -> PaymentListFragment.newInstance(true)  // Completed payments (fully paid)
                else -> PaymentListFragment.newInstance(null) // All payments
            }
        }
    }
}