package com.example.pawpatrol.fragments

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.AdapterView
import android.widget.ArrayAdapter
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
import com.example.pawpatrol.databinding.FragmentPaymentInfoEntryBinding
import com.example.pawpatrol.models.Customer
import com.example.pawpatrol.models.Payment
import com.example.pawpatrol.models.Walk
import com.example.pawpatrol.models.WalkWithDogs
import com.example.pawpatrol.viewmodels.PaymentViewModel
import com.google.android.material.tabs.TabLayoutMediator
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import java.util.Locale
import android.text.TextWatcher

@AndroidEntryPoint
class PaymentInfoEntryFragment : Fragment() {
    private var _binding: FragmentPaymentInfoEntryBinding? = null
    private val binding get() = _binding!!
    private val viewModel: PaymentViewModel by viewModels()
    private var customerPhone: String? = null
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Get customer phone from arguments if available
        customerPhone = arguments?.getString("customerPhone")
    }
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPaymentInfoEntryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        // Setup toolbar with navigation and menu
        binding.toolbar.setNavigationOnClickListener {
            findNavController().navigateUp()
        }
        
        binding.toolbar.setOnMenuItemClickListener { menuItem ->
            when (menuItem.itemId) {
                R.id.action_save_payment -> {
                    savePayment()
                    true
                }
                else -> false
            }
        }
        
        // Initialize UI components
        setupCustomerSearch()
        setupDatePicker()
        setupPaymentMethodSpinner()
        setupAmountCalculation()
        
        // If customer phone was passed, pre-fill and search
        customerPhone?.let { phone ->
            binding.etCustomerPhone.setText(phone)
            searchCustomer(phone)
        }
    }
    
    // In setupCustomerSearch() method
    private fun setupCustomerSearch() {
        // Setup customer search functionality
        binding.btnSearchCustomer.setOnClickListener {
            val phone = binding.etCustomerPhone.text.toString().trim()
            if (phone.isNotEmpty()) {
                searchCustomer(phone)
            } else {
                Toast.makeText(requireContext(), "Please enter a phone number", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun searchCustomer(phone: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            // Collect the Flow to get the actual Customer object
            viewModel.getCustomerByPhone(phone).collect { customer ->
                if (customer != null) {
                    binding.tvCustomerName.text = customer.name
                    binding.tvCustomerName.visibility = View.VISIBLE
                    binding.walkSelectionLayout.visibility = View.VISIBLE
                    loadWalksForCustomer(phone)
                } else {
                    Toast.makeText(requireContext(), "Customer not found", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun setupDatePicker() {
        // Setup date picker for payment date
        binding.etPaymentDate.setOnClickListener {
            val calendar = java.util.Calendar.getInstance()
            val datePickerDialog = android.app.DatePickerDialog(
                requireContext(),
                { _, year, month, dayOfMonth ->
                    val selectedDate = LocalDate.of(year, month + 1, dayOfMonth)
                    val date = Date.from(selectedDate.atStartOfDay(ZoneId.systemDefault()).toInstant())
                    val dateFormat = SimpleDateFormat("MM/dd/yyyy", Locale.getDefault())
                    binding.etPaymentDate.setText(dateFormat.format(date))
                },
                calendar.get(java.util.Calendar.YEAR),
                calendar.get(java.util.Calendar.MONTH),
                calendar.get(java.util.Calendar.DAY_OF_MONTH)
            )
            datePickerDialog.show()
        }
    }

    private fun setupPaymentMethodSpinner() {
        // Setup payment method spinner
        val paymentMethods = arrayOf("Cash", "Credit Card", "Check", "Other")
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, paymentMethods)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerPaymentMethod.adapter = adapter
    }

    private fun setupAmountCalculation() {
        // Replace focus listeners with text change listeners for real-time updates
        binding.etRateCharged.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                calculateOutstanding()
            }
        })
        
        binding.etAmountPaid.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                calculateOutstanding()
            }
        })
    }

    private fun calculateOutstanding() {
        try {
            val rateCharged = binding.etRateCharged.text.toString().toDoubleOrNull() ?: 0.0
            val amountPaid = binding.etAmountPaid.text.toString().toDoubleOrNull() ?: 0.0
            val outstanding = rateCharged - amountPaid
            
            // Format to 2 decimal places and update the field
            binding.etAmountOutstanding.setText(String.format("%.2f", outstanding))
            
            // Optionally change text color based on value
            val textColor = if (outstanding > 0) 
                android.graphics.Color.RED 
            else 
                android.graphics.Color.GREEN
            binding.etAmountOutstanding.setTextColor(textColor)
        } catch (e: Exception) {
            binding.etAmountOutstanding.setText("0.00")
        }
    }

    // In loadWalksForCustomer() method
    private fun loadWalksForCustomer(phone: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            // Fix: Collect the Flow and convert to List
            viewModel.getWalksForCustomer(phone).collect { walksList ->
                if (walksList.isNotEmpty()) {
                    // Convert Walk list to WalkWithDogs list
                    val walksWithDogs = walksList.map { walk ->
                        WalkWithDogs(walk, emptyList()) // Assuming you have a constructor that takes a Walk and a list of dogs
                    }
                    setupWalkSpinner(walksWithDogs)
                } else {
                    binding.walkSelectionLayout.visibility = View.GONE
                    Toast.makeText(requireContext(), "No walks found for this customer", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // In setupWalkSpinner() method
    private fun setupWalkSpinner(walks: List<WalkWithDogs>) {
        val walkItems = walks.map { walkWithDogs ->
            val walk = walkWithDogs.walk
            val dateFormat = SimpleDateFormat("MM/dd/yyyy", Locale.getDefault())
            // Now using the correct property name from Walk model
            val walkDate = dateFormat.format(java.util.Date.from(walk.walkDate.atStartOfDay(ZoneId.systemDefault()).toInstant()))
            val dogNames = walkWithDogs.dogs.joinToString(", ") { it.name }
            "Walk on $walkDate with $dogNames"
        }.toTypedArray()
        
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, walkItems)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerWalks.adapter = adapter
        
        binding.spinnerWalks.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val selectedWalk = walks[position]
                binding.tvWalkDetails.text = walkItems[position]
                binding.tvWalkDetails.visibility = View.VISIBLE
                binding.paymentDetailsLayout.visibility = View.VISIBLE
                // Now using the correct property name from Walk model
                binding.etWalkIdHidden.setText(selectedWalk.walk.walkId.toString())
                binding.etCustomerPhoneHidden.setText(selectedWalk.walk.customerPhone)
            }
            
            override fun onNothingSelected(parent: AdapterView<*>?) {
                binding.tvWalkDetails.visibility = View.GONE
                binding.paymentDetailsLayout.visibility = View.GONE
            }
        }
    }

    // Add the savePayment method that was referenced earlier
    private fun savePayment() {
        try {
            // Validate inputs
            val customerPhone = binding.etCustomerPhoneHidden.text.toString()
            val walkId = binding.etWalkIdHidden.text.toString().toLongOrNull()
            val rateCharged = binding.etRateCharged.text.toString().toDoubleOrNull()
            val amountPaid = binding.etAmountPaid.text.toString().toDoubleOrNull()
            val amountOutstanding = binding.etAmountOutstanding.text.toString().toDoubleOrNull() ?: 0.0
            val paymentDate = binding.etPaymentDate.text.toString()
            val paymentMethod = binding.spinnerPaymentMethod.selectedItem.toString()
            
            if (customerPhone.isEmpty() || walkId == null || rateCharged == null || 
                amountPaid == null || paymentDate.isEmpty()) {
                Toast.makeText(requireContext(), "Please fill all required fields", Toast.LENGTH_SHORT).show()
                return
            }
            
            // Create payment object
            val payment = Payment(
                // Fix: Use paymentId instead of id
                paymentId = 0,
                customerPhone = customerPhone,
                walkId = walkId,
                rateCharged = rateCharged,
                amountPaid = amountPaid,
                amountOutstanding = amountOutstanding, // Add missing parameter
                // Fix: Convert String to LocalDate
                paymentDate = LocalDate.parse(paymentDate, java.time.format.DateTimeFormatter.ofPattern("MM/dd/yyyy")),
                paymentMethod = paymentMethod,
                notes = binding.etNotes?.text?.toString() ?: ""
            )
            
            // Save payment
            viewLifecycleOwner.lifecycleScope.launch {
                viewModel.insertPayment(payment)
                Toast.makeText(requireContext(), "Payment saved successfully", Toast.LENGTH_SHORT).show()
                findNavController().navigateUp()
            }
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "Error saving payment: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun showAddPaymentDialog() {
        // Show customer selection dialog
        showCustomerSelectionDialog { customer ->
            // Navigate to payment entry fragment for this customer
            PaymentEntryDialogFragment.newInstance(customer.phone)
                .show(childFragmentManager, "PaymentEntryDialog")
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
    
    // ViewPager adapter for the different payment tabs
    private inner class PaymentPagerAdapter(fragment: Fragment) : FragmentStateAdapter(fragment) {
        override fun getItemCount(): Int = 3
        
        override fun createFragment(position: Int): Fragment {
            return when (position) {
                0 -> PaymentListFragment.newInstance(false) // Pending payments
                1 -> PaymentListFragment.newInstance(true)  // Completed payments
                else -> PaymentListFragment.newInstance(null) // All payments
            }
        }
    }
}