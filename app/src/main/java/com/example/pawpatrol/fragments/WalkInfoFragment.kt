package com.example.pawpatrol.fragments

import android.app.Dialog
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.example.pawpatrol.R
import com.example.pawpatrol.adapters.CustomerAdapter
import com.example.pawpatrol.databinding.FragmentWalkInfoBinding
import com.example.pawpatrol.models.Customer
import com.example.pawpatrol.models.WalkStatus
import com.example.pawpatrol.viewmodel.PawPatrolViewModel
import com.google.android.material.tabs.TabLayoutMediator
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class WalkInfoFragment : Fragment() {

    private var _binding: FragmentWalkInfoBinding? = null
    private val binding get() = _binding!!
    private val viewModel: PawPatrolViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentWalkInfoBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupViewPager()
        
        binding.fabAddWalk.setOnClickListener {
            showScheduleWalkDialog()
        }
        
        // Add this method to handle completing walks
        setupCompleteWalkButton()
    }
    
    private fun setupViewPager() {
        val pagerAdapter = WalkPagerAdapter(this)
        binding.viewPager.adapter = pagerAdapter
        
        TabLayoutMediator(binding.tabLayout, binding.viewPager) { tab, position ->
            tab.text = when (position) {
                0 -> "Upcoming"
                1 -> "Completed"
                else -> "All Walks"
            }
        }.attach()
    }
    
    private fun showScheduleWalkDialog() {
        // Show customer selection dialog
        showCustomerSelectionDialog { customer ->
            // Create a dialog to schedule a walk for this customer
            ScheduleWalkDialogFragment.newInstance(customer.phone)
                .show(childFragmentManager, "ScheduleWalkDialog")
        }
    }
    
    // Reuse the customer selection dialog from DataEntryFragment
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
            viewModel.customers.collect { customers ->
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
        
        // Load all customers initially
        viewModel.searchCustomers("")
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
    
    // ViewPager adapter for the different walk tabs
    private inner class WalkPagerAdapter(fragment: Fragment) : FragmentStateAdapter(fragment) {
        override fun getItemCount(): Int = 3
        
        override fun createFragment(position: Int): Fragment {
            return when (position) {
                0 -> WalkListFragment.newInstance(WalkStatus.SCHEDULED)
                1 -> WalkListFragment.newInstance(WalkStatus.COMPLETED)
                else -> WalkListFragment.newInstance(null) // All walks
            }
        }
    }

    // Add this new method to set up the complete walk button
    private fun setupCompleteWalkButton() {
        // This should be called from WalkListFragment when a walk is selected
        childFragmentManager.setFragmentResultListener("selected_walk", viewLifecycleOwner) { _, bundle ->
            val walkId = bundle.getString("walk_id")
            if (walkId != null) {
                binding.completeWalkButton.visibility = View.VISIBLE
                binding.completeWalkButton.setOnClickListener {
                    // Use the walkId from the fragment result
                    viewModel.updateWalk(walkId, WalkStatus.COMPLETED)
                    
                    // Add a log to verify the action
                    android.util.Log.d("WalkInfoFragment", "Marking walk $walkId as completed")
                    
                    // Show confirmation to the user
                    android.widget.Toast.makeText(context, "Walk marked as completed", android.widget.Toast.LENGTH_SHORT).show()
                    
                    // Refresh the UI by switching to the completed tab
                    binding.viewPager.currentItem = 1
                }
            } else {
                binding.completeWalkButton.visibility = View.GONE
            }
        }
    }
}