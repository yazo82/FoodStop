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
import com.example.pawpatrol.databinding.FragmentCustomerDataEntryBinding
import com.example.pawpatrol.models.Customer
import com.example.pawpatrol.viewmodel.CustomerVerificationResult
import com.example.pawpatrol.viewmodel.PawPatrolViewModel
import com.example.pawpatrol.viewmodel.SaveResult
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@AndroidEntryPoint
class CustomerDataEntryFragment : Fragment() {
    private var _binding: FragmentCustomerDataEntryBinding? = null
    private val binding get() = _binding!!
    private val viewModel: PawPatrolViewModel by viewModels()
    private var isVerificationInProgress = false
    private var verificationJob: kotlinx.coroutines.Job? = null
    private var customerSearchDialog: AlertDialog? = null
    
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
        setupViews()
        observeSaveResult()
    }
    
    private fun setupViews() {
        binding.btnSave.setOnClickListener {
            saveCustomer()
        }
    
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
                
                // Observe the verification result - explicitly specify the type parameter
                viewModel.customerVerificationResult.collect { result: CustomerVerificationResult? ->
                    // Check if we're still attached to the activity
                    if (!isAdded) {
                        searchDialog.dismiss()
                        customerSearchDialog = null
                        return@collect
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
   
    private fun saveCustomer() {
        val name = binding.etName.text.toString().trim()
        // Fix the String? to String conversion
        val phone = binding.etPhone.text.toString()
        val email = binding.etEmail.text.toString().trim()
        val address = binding.etAddress.text.toString().trim()
    
        if (validateInput(name, phone, address)) {
            val customer = Customer(
                name = name,
                phone = phone,
                email = email.ifBlank { null },
                address = address
            )
            viewModel.insertCustomer(customer)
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
    
    private fun observeSaveResult() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.saveResult.collect { result ->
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
    // Also add this to your onDestroyView method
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
