package com.example.pawpatrol.fragments

import android.app.AlertDialog
import android.app.Dialog
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.pawpatrol.R
import com.example.pawpatrol.databinding.FragmentCustomerDataEntryBinding
import com.example.pawpatrol.models.Customer
import com.example.pawpatrol.viewmodels.CustomerVerificationResult
import com.example.pawpatrol.viewmodels.PawPatrolViewModel
import com.example.pawpatrol.viewmodels.SaveResult
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class CustomerDataEntryFragment : Fragment() {
    private var _binding: FragmentCustomerDataEntryBinding? = null
    private val binding get() = _binding!!
    private val viewModel: PawPatrolViewModel by viewModels()
    private var isVerificationInProgress = false
    private var verificationJob: kotlinx.coroutines.Job? = null
    private var customerSearchDialog: AlertDialog? = null
    private var isEditMode = false
    private var originalPhone = ""
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCustomerDataEntryBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        // Set up toolbar
        setupToolbar()
        
        // Check if we're in edit mode and get customer data from arguments
        arguments?.let { args ->
            val customerPhone = args.getString("customerPhone")
            isEditMode = args.getBoolean("isEditMode", false)
            
            if (customerPhone != null) {
                originalPhone = customerPhone
                
                // If we have all customer data in arguments, use it directly
                if (isEditMode && args.containsKey("customerName")) {
                    // Pre-fill fields with data from arguments
                    binding.etPhone.setText(customerPhone)
                    binding.etName.setText(args.getString("customerName"))
                    binding.etEmail.setText(args.getString("customerEmail"))
                    binding.etAddress.setText(args.getString("customerAddress"))
                } else {
                    // Otherwise, load customer data from database
                    viewLifecycleOwner.lifecycleScope.launch {
                        try {
                            // Try a different approach - get the customer directly
                            val customer = viewModel.getCustomerByPhoneDirectly(customerPhone)
                            if (customer != null) {
                                binding.etPhone.setText(customer.phone)
                                binding.etName.setText(customer.name)
                                binding.etEmail.setText(customer.email)
                                binding.etAddress.setText(customer.address)
                            }
                        } catch (e: Exception) {
                            Log.e("CustomerDataEntry", "Error loading customer data: ${e.message}")
                        }
                    }
                }
            }
        }
        
        // Setup other views
        setupViews()
        
        // Remove this line - we're not using observeSaveResult anymore
        // observeSaveResult()
    }
    
    private fun setupToolbar() {
        binding.toolbar.apply {
            // Set navigation icon click listener (back button)
            setNavigationOnClickListener {
                findNavController().popBackStack()
            }
            
            // Inflate menu with save icon
            inflateMenu(R.menu.menu_save)
            
            // Set save icon click listener
            setOnMenuItemClickListener { menuItem ->
                when (menuItem.itemId) {
                    R.id.action_save -> {
                        saveCustomer()
                        true
                    }
                    else -> false
                }
            }
        }
    }
    
    private fun saveCustomer() {
        // Get values from form
        val phone = binding.etPhone.text.toString().trim()
        val name = binding.etName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val address = binding.etAddress.text.toString().trim()
        
        // Validate input
        if (phone.isEmpty() || name.isEmpty()) {
            Toast.makeText(requireContext(), "Phone and name are required", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Create customer object
        val customer = Customer(
            phone = phone,
            name = name,
            email = email,
            address = address
        )
        
        // Log the customer data being saved
        Log.d("CustomerDataEntry", "Saving customer: $customer")
        
        // Save customer using the approach from ViewDetailsFragment
        if (isEditMode && phone != originalPhone) {
            // If phone number changed, handle as special case
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    // First update all references to the old phone number
                    viewModel.updateCustomerReferences(originalPhone, phone)
                    // Then delete the old customer and insert the new one
                    viewModel.deleteCustomerByPhone(originalPhone)
                    val result = viewModel.insertCustomer(customer)
                    Log.d("CustomerDataEntry", "Insert result: $result")
                    
                    Toast.makeText(requireContext(), "Customer updated successfully", Toast.LENGTH_SHORT).show()
                    // Add a small delay to ensure database operation completes
                    delay(200)
                    // Navigate back
                    findNavController().popBackStack()
                } catch (e: Exception) {
                    Log.e("CustomerDataEntry", "Error updating customer: ${e.message}", e)
                    Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        } else if (isEditMode) {
            // Just update the existing customer
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    val result = viewModel.updateCustomer(customer)
                    Log.d("CustomerDataEntry", "Update result: $result")
                    
                    Toast.makeText(requireContext(), "Customer updated successfully", Toast.LENGTH_SHORT).show()
                    // Add a small delay to ensure database operation completes
                    delay(200)
                    // Navigate back
                    findNavController().popBackStack()
                } catch (e: Exception) {
                    Log.e("CustomerDataEntry", "Error updating customer: ${e.message}", e)
                    Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            // Insert new customer
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    val result = viewModel.insertCustomer(customer)
                    Log.d("CustomerDataEntry", "Insert result: $result")
                    
                    Toast.makeText(requireContext(), "Customer saved successfully", Toast.LENGTH_SHORT).show()
                    // Add a small delay to ensure database operation completes
                    delay(200)
                    // Navigate back to DataEntryFragment instead of just popping back
                    findNavController().navigate(
                        CustomerDataEntryFragmentDirections.actionCustomerDataEntryFragmentToDataEntryFragment()
                    )
                } catch (e: Exception) {
                    Log.e("CustomerDataEntry", "Error inserting customer: ${e.message}", e)
                    Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    
    private fun setupViews() {
        // Configure phone input
        binding.etPhone.inputType = android.text.InputType.TYPE_CLASS_NUMBER
        binding.etPhone.filters = arrayOf(android.text.InputFilter.LengthFilter(10))
    
        // Track which field is gaining focus
        var nextFocusView: View? = null
        
        // Set focus listeners on other fields to track where focus is going
        binding.etName.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) nextFocusView = binding.etName
        }
        
        binding.etEmail.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) nextFocusView = binding.etEmail
        }
        
        binding.etAddress.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) nextFocusView = binding.etAddress
        }
        
        // Modified phone focus listener
        binding.etPhone.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus && isAdded) {  // Check if fragment is attached
                val phone = binding.etPhone.text.toString().trim()
                // Only verify if:
                // 1. The phone number is complete (10 digits)
                // 2. We're not moving to another input field (likely moving to Save button)
                if (phone.length == 10 && nextFocusView == null) {
                    verifyCustomer(phone)
                }
                // Reset the tracking variable
                nextFocusView = null
            }
        }
    }
    
    private fun verifyCustomer(phone: String) {
        if (isVerificationInProgress) return
        isVerificationInProgress = true
        
        // Cancel any existing verification job
        verificationJob?.cancel()
        
        // Create and show the dialog
        val searchDialog = AlertDialog.Builder(requireContext())
            .setTitle("Searching")
            .setMessage("Looking for customer...")
            .setCancelable(false)
            .create()
        
        customerSearchDialog = searchDialog
        searchDialog.show()
        
        // Use a completely different approach
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                Log.d("CustomerVerification", "Starting verification for phone: $phone")
                
                // Use the viewModel to verify the phone number
                viewModel.startCustomerVerification(phone)
                
                // Observe the verification result
                viewLifecycleOwner.lifecycleScope.launch {
                    viewModel.customerVerificationResult.collectLatest { result ->
                        if (result != null) {
                            // Check if we're still attached to the activity
                            if (!isAdded) {
                                searchDialog.dismiss()
                                customerSearchDialog = null
                                return@collectLatest
                            }
                            
                            // Process the result
                            when (result) {
                                is CustomerVerificationResult.Found -> {
                                    Log.d("Navigation", "Customer verified: ${result.customer.phone}")
                                    searchDialog.dismiss()
                                    customerSearchDialog = null
                                    
                                    // Navigate to dog entry
                                    val action = CustomerDataEntryFragmentDirections.actionCustomerDataEntryFragmentToDogDataEntryFragment(
                                        ownerPhone = result.customer.phone,
                                        dogId = null
                                    )
                                    findNavController().navigate(action)
                                    
                                    // Reset the verification result
                                    viewModel.resetCustomerVerification()
                                }
                                is CustomerVerificationResult.NotFound -> {
                                    searchDialog.dismiss()
                                    customerSearchDialog = null
                                    showCustomerNotFoundDialog(phone)
                                    
                                    // Reset the verification result
                                    viewModel.resetCustomerVerification()
                                }
                                is CustomerVerificationResult.Error -> {
                                    searchDialog.dismiss()
                                    customerSearchDialog = null
                                    showError("Error: ${result.message}")
                                    
                                    // Reset the verification result
                                    viewModel.resetCustomerVerification()
                                }
                                null -> {
                                    // Initial state, do nothing
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("CustomerVerification", "Verification failed", e)
                
                // Only update UI if we're still attached
                if (isAdded) {
                    searchDialog.dismiss()
                    customerSearchDialog = null
                    
                    // Don't show error for cancellation
                    if (e !is kotlinx.coroutines.CancellationException) {
                        showError("Verification failed: ${e.message ?: "Unknown error"}")
                    }
                }
            } finally {
                isVerificationInProgress = false
            }
        }
    }
    
    private fun validateInput(name: String, phone: String, address: String): Boolean {
        if (name.isBlank()) {
            showToast("Please enter customer name")
            return false
        }
        if (phone.isBlank()) {
            showToast("Please enter phone number")
            return false
        }
        // Update phone validation to check for digits only and exact length
        if (!phone.matches("\\d+".toRegex()) || phone.length != 10) {
            showToast("Please enter a valid 10-digit phone number")
            return false
        }
        if (binding.etPhone.error != null) {
            showToast("Phone number already exists")
            return false
        }
        if (address.isBlank()) {
            showToast("Please enter address")
            return false
        }
        return true
    }
    
    // Remove this entire method
    private fun observeSaveResult() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                // Use collectLatest instead of collect
                viewModel.saveResult.collectLatest { result ->
                    if (result != null) {
                        when (result) {
                            is SaveResult.Success -> {
                                showToast("Customer saved successfully")
                                delay(100) // Small delay to ensure database operation completes
                                
                                // Navigate back to DataEntryFragment instead of to DogDataEntryFragment
                                findNavController().navigate(
                                    CustomerDataEntryFragmentDirections.actionCustomerDataEntryFragmentToDataEntryFragment()
                                )
                            }
                            is SaveResult.Error -> {
                                showToast(result.message)
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("SaveResult", "Error collecting save result", e)
            }
        }
    }
    
    private fun showToast(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }
    
    private fun showCustomerNotFoundDialog(phone: String) {
        if (!isAdded) return
        
        try {
            AlertDialog.Builder(requireContext())
                .setTitle("Customer Not Found")
                .setMessage("No customer found with phone number $phone. Would you like to create a new customer?")
                .setPositiveButton("Create New") { _, _ ->
                    // Clear the error on the phone field
                    binding.etPhone.error = null
                    // Keep the phone number in the field
                }
                .setNegativeButton("Cancel") { _, _ ->
                    // Clear the phone field
                    binding.etPhone.setText("")
                }
                .show()
        } catch (e: Exception) {
            Log.e("CustomerDataEntry", "Error showing dialog: ${e.message}")
        }
    }
    
    private fun showError(message: String) {
        if (!isAdded) return
        
        try {
            Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
            Log.e("CustomerDataEntry", "Error: $message")
        } catch (e: Exception) {
            Log.e("CustomerDataEntry", "Error showing error message: ${e.message}")
        }
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        isVerificationInProgress = false
        verificationJob?.cancel()
        verificationJob = null
    
        // Dismiss any dialogs
        customerSearchDialog?.dismiss()
        customerSearchDialog = null
        
        _binding = null
    }
}

// Progress Dialog Fragment
class ProgressDialogFragment : DialogFragment() {
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        return AlertDialog.Builder(requireContext())
            .setMessage(arguments?.getString("message"))
            .setCancelable(false)
            .create()
    }
    
    fun setMessage(message: String) {
        arguments = Bundle().apply { putString("message", message) }
    }
}
