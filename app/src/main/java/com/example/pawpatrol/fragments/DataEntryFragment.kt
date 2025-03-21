package com.example.pawpatrol.fragments

import android.app.Dialog
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.pawpatrol.R
import com.example.pawpatrol.databinding.FragmentDataEntryBinding
import com.example.pawpatrol.viewmodel.CustomerVerificationResult
import com.example.pawpatrol.viewmodel.PawPatrolViewModel
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.cancellation.CancellationException
import android.view.Window
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.pawpatrol.adapters.CustomerAdapter
import com.example.pawpatrol.models.Customer

private class VerificationCompleteException(val result: CustomerVerificationResult) : Exception()
@AndroidEntryPoint
class DataEntryFragment : Fragment() {

    private var _binding: FragmentDataEntryBinding? = null
    private val binding get() = _binding!!
    private val viewModel: PawPatrolViewModel by viewModels()
    private var verificationJob: Job? = null
    private var customerSearchDialog: Dialog? = null
    private var customerNotFoundDialog: Dialog? = null
    private var isVerificationInProgress = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDataEntryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnCustomerEntry.setOnClickListener {
            findNavController().navigate(
                DataEntryFragmentDirections.actionDataEntryFragmentToCustomerDataEntryFragment()
            )
        }

        binding.btnDogEntry.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext()).apply {
                setTitle("Select Customer Type")
                setItems(arrayOf("Existing Customer", "New Customer")) { _, which ->
                    when (which) {
                        0 -> promptForPhoneNumber()
                        1 -> createNewCustomerFlow()
                    }
                }
            }.show()
        }
        // Around line 72, there's a navigation action that's trying to navigate to WalkInfoFragment
        // Update the navigation action
        binding.btnWalkInfo.setOnClickListener {
            findNavController().navigate(R.id.walkInfoFragment) 
        }
        
        binding.btnPaymentInfo.setOnClickListener {
            findNavController().navigate(R.id.paymentInfoFragment) // Use the ID directly instead of the Directions
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        isVerificationInProgress = false
        verificationJob?.cancel()
        verificationJob = null

        // Dismiss the dialogs
        customerSearchDialog?.dismiss()
        customerNotFoundDialog?.dismiss()

        // Clean up references
        customerSearchDialog = null
        customerNotFoundDialog = null
        _binding = null
    }
    private fun verifyCustomer(phone: String) {
        if (isVerificationInProgress) return
        isVerificationInProgress = true
        
        val searchDialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle("Searching")
            .setMessage("Looking for customer...")
            .setCancelable(false)
            .create()
        
        customerSearchDialog = searchDialog
        searchDialog.show()
    
        // Cancel any existing job
        verificationJob?.cancel()
        
        // Create a new job with proper error handling
        verificationJob = viewLifecycleOwner.lifecycleScope.launch {
            try {
                Log.d("CustomerVerification", "Starting verification for phone: $phone")
                
                // Use a direct call to the repository instead of the flow-based approach
                val result = try {
                    withContext(Dispatchers.IO) {
                        viewModel.getCustomerByPhone(phone)
                    }
                } catch (e: Exception) {
                    Log.e("CustomerVerification", "Error fetching customer", e)
                    if (isAdded && !isRemoving) {
                        withContext(Dispatchers.Main) {
                            searchDialog.dismiss()
                            customerSearchDialog = null
                            showError("Error fetching customer: ${e.message}")
                        }
                    }
                    isVerificationInProgress = false
                    return@launch
                }
    
                // Only proceed if we're still attached to the activity
                if (!isAdded || isRemoving) {
                    searchDialog.dismiss()
                    customerSearchDialog = null
                    isVerificationInProgress = false
                    return@launch
                }
    
                withContext(Dispatchers.Main) {
                    if (result != null) {
                        // Customer found
                        Log.d("Navigation", "Customer verified: ${result.phone}")
                        searchDialog.dismiss()
                        customerSearchDialog = null
                        
                        // Use a separate job for navigation to avoid cancellation issues
                        viewLifecycleOwner.lifecycleScope.launch {
                            try {
                                delay(100)
                                if (isAdded && !isRemoving) {
                                    findNavController().navigate(
                                        DataEntryFragmentDirections
                                            .actionDataEntryFragmentToDogDataEntryFragment(
                                                ownerPhone = result.phone,
                                                dogId = null
                                            )
                                    )
                                }
                            } catch (e: Exception) {
                                Log.e("Navigation", "Failed to navigate: ${e.message}")
                            }
                        }
                    } else {
                        // Customer not found
                        searchDialog.dismiss()
                        customerSearchDialog = null
                        showCustomerNotFoundDialog(phone)
                    }
                }
            } catch (e: CancellationException) {
                // Handle cancellation gracefully
                Log.d("CustomerVerification", "Verification was cancelled")
                withContext(Dispatchers.Main) {
                    if (isAdded && !isRemoving) {
                        searchDialog.dismiss()
                        customerSearchDialog = null
                    }
                }
            } catch (e: Exception) {
                Log.e("CustomerVerification", "Verification failed", e)
                withContext(Dispatchers.Main) {
                    if (isAdded && !isRemoving) {
                        searchDialog.dismiss()
                        customerSearchDialog = null
                        showError("Verification failed: ${e.message}")
                    }
                }
            } finally {
                isVerificationInProgress = false
            }
        }
    }
    private fun showCustomerNotFoundDialog(phone: String) {
        if (isAdded && !isRemoving) {
            customerNotFoundDialog?.dismiss()

            customerNotFoundDialog = MaterialAlertDialogBuilder(requireContext()).apply {
                setTitle("Customer Not Found")
                setMessage("No customer found with phone: $phone")
                setPositiveButton("Try Again") { dialog, _ ->
                    dialog.dismiss()
                    promptForPhoneNumber()
                }
                setNegativeButton("Create New") { dialog, _ ->
                    dialog.dismiss()
                    createNewCustomerFlow()
                }
                setOnDismissListener {
                    customerNotFoundDialog = null
                }
            }.show()
        }
    }

    private fun createNewCustomerFlow() {
        findNavController().navigate(
            DataEntryFragmentDirections.actionDataEntryFragmentToCustomerDataEntryFragment()
        )
    }

    private fun showError(message: String) {
        if (isAdded && !isRemoving && _binding != null) {
            Snackbar.make(requireView(), message, Snackbar.LENGTH_LONG)
                .setDuration(5000) // Set a longer duration (5 seconds)
                .show()
        }
    }

    private fun dismissAllDialogs() {
        customerSearchDialog?.dismiss()
        customerNotFoundDialog?.dismiss()
        customerSearchDialog = null
        customerNotFoundDialog = null
    }

    // Replace the promptForPhoneNumber method with this new method
    private fun promptForPhoneNumber() {
        // Use the customer selection dialog instead of phone input
        showCustomerSelectionDialog { customer ->
            // Customer selected, navigate to dog entry
            findNavController().navigate(
                DataEntryFragmentDirections
                    .actionDataEntryFragmentToDogDataEntryFragment(
                        ownerPhone = customer.phone,
                        dogId = null
                    )
            )
        }
    }
    
    // Add the customer selection dialog method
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
            createNewCustomerFlow()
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
        
        // Store reference to dialog and show it
        customerSearchDialog = dialog
        dialog.setOnDismissListener {
            customerSearchDialog = null
        }
        dialog.show()
        
        // Load all customers initially
        viewModel.searchCustomers("")
    }
}