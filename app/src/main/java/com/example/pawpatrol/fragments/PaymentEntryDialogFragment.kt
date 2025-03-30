package com.example.pawpatrol.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.example.pawpatrol.R
import com.example.pawpatrol.databinding.DialogPaymentEntryBinding
import com.example.pawpatrol.models.Customer
import com.example.pawpatrol.models.Payment
import com.example.pawpatrol.models.Walk
import com.example.pawpatrol.viewmodels.PaymentViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import com.google.android.material.datepicker.MaterialDatePicker
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.Instant
import java.time.ZoneId
import java.util.Date
import java.util.Locale
import java.time.format.DateTimeFormatter


@AndroidEntryPoint
class PaymentEntryDialogFragment : DialogFragment() {
    private var _binding: DialogPaymentEntryBinding? = null
    private val binding get() = _binding!!
    private val viewModel: PaymentViewModel by viewModels()
    
    private var selectedCustomer: Customer? = null
    private var selectedWalk: Walk? = null
    
    companion object {
        private const val ARG_CUSTOMER_PHONE = "customer_phone"
        
        fun newInstance(customerPhone: String): PaymentEntryDialogFragment {
            val fragment = PaymentEntryDialogFragment()
            val args = Bundle()
            args.putString(ARG_CUSTOMER_PHONE, customerPhone)
            fragment.arguments = args
            return fragment
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setStyle(STYLE_NORMAL, R.style.FullScreenDialogStyle)
    }
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DialogPaymentEntryBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        binding.toolbar.setNavigationOnClickListener {
            dismiss()
        }
        
        // Add save button to toolbar
        binding.toolbar.inflateMenu(R.menu.menu_payment_entry)
        binding.toolbar.setOnMenuItemClickListener { menuItem ->
            when (menuItem.itemId) {
                R.id.action_save_payment -> {
                    if (validateInputs()) {
                        savePayment()
                    }
                    true
                }
                else -> false
            }
        }
        
        // Get customer phone from arguments
        arguments?.getString(ARG_CUSTOMER_PHONE)?.let { phone ->
            loadCustomerData(phone)
        }
        
        setupPaymentMethodDropdown()
        setupDatePicker()
        setupCalculations()
        // We don't need this anymore since we're using the toolbar menu item
        // setupSaveButton()
    }
    
    private fun loadCustomerData(phone: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.getCustomerByPhone(phone).collectLatest { customer ->
                if (customer != null) {
                    selectedCustomer = customer
                    binding.tvCustomerName.text = customer.name
                    binding.tvCustomerPhone.text = customer.phone
                    loadWalksForCustomer(customer.phone)
                } else {
                    Toast.makeText(requireContext(), "Customer not found", Toast.LENGTH_SHORT).show()
                    dismiss()
                }
            }
        }
    }
    
    private fun loadWalksForCustomer(phone: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.getWalksForCustomer(phone).collectLatest { walks ->
                // Create a DateTimeFormatter for LocalDate objects
                val dateFormatter = DateTimeFormatter.ofPattern("MM/dd/yyyy")
                
                val walkAdapter = ArrayAdapter(
                    requireContext(),
                    android.R.layout.simple_dropdown_item_1line,
                    walks.map { walk -> 
                        // Format the LocalDate properly
                        val formattedDate = walk.walkDate.format(dateFormatter)
                        "Walk #${walk.walkId} - $formattedDate" 
                    }
                )
                binding.spinnerWalks.adapter = walkAdapter
                
                if (walks.isEmpty()) {
                    Toast.makeText(requireContext(), "No walks found for this customer", Toast.LENGTH_SHORT).show()
                    binding.btnSavePayment.isEnabled = false
                }
            }
        }
    }
    
    private fun setupPaymentMethodDropdown() {
        val paymentMethods = arrayOf("Cash", "Credit Card", "Debit Card", "Online Transfer", "Check")
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, paymentMethods)
        binding.spinnerPaymentMethod.adapter = adapter
    }
    
    private fun setupDatePicker() {
        // Set current date as default
        val currentDate = LocalDate.now().format(DateTimeFormatter.ofPattern("MM/dd/yyyy"))
        binding.etPaymentDate.setText(currentDate)
        
        // Setup date picker dialog
        binding.etPaymentDate.setOnClickListener {
            // Show date picker dialog
            val datePicker = MaterialDatePicker.Builder.datePicker()
                .setTitleText("Select payment date")
                .setSelection(MaterialDatePicker.todayInUtcMilliseconds())
                .build()
                
            datePicker.addOnPositiveButtonClickListener { selection ->
                val selectedDate = Instant.ofEpochMilli(selection).atZone(ZoneId.systemDefault()).toLocalDate()
                binding.etPaymentDate.setText(selectedDate.format(DateTimeFormatter.ofPattern("MM/dd/yyyy")))
            }
            
            datePicker.show(childFragmentManager, "DATE_PICKER")
        }
    }
    
    private fun setupCalculations() {
        // Calculate outstanding amount when rate or amount paid changes
        val textWatcher = object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            
            override fun afterTextChanged(s: android.text.Editable?) {
                calculateOutstanding()
            }
        }
        
        binding.etRateCharged.addTextChangedListener(textWatcher)
        binding.etAmountPaid.addTextChangedListener(textWatcher)
    }
    
    private fun calculateOutstanding() {
        try {
            val rate = binding.etRateCharged.text.toString().toDoubleOrNull() ?: 0.0
            val paid = binding.etAmountPaid.text.toString().toDoubleOrNull() ?: 0.0
            val outstanding = rate - paid
            binding.etAmountOutstanding.setText(String.format("%.2f", outstanding))
        } catch (e: Exception) {
            binding.etAmountOutstanding.setText("0.00")
        }
    }
    
    private fun setupSaveButton() {
        binding.btnSavePayment.setOnClickListener {
            if (validateInputs()) {
                savePayment()
            }
        }
    }
    
    private fun validateInputs(): Boolean {
        if (selectedCustomer == null) {
            Toast.makeText(requireContext(), "Customer information missing", Toast.LENGTH_SHORT).show()
            return false
        }
        
        if (binding.spinnerWalks.selectedItemPosition == -1) {
            Toast.makeText(requireContext(), "Please select a walk", Toast.LENGTH_SHORT).show()
            return false
        }
        
        if (binding.etRateCharged.text.toString().isEmpty()) {
            Toast.makeText(requireContext(), "Please enter the rate charged", Toast.LENGTH_SHORT).show()
            return false
        }
        
        if (binding.etAmountPaid.text.toString().isEmpty()) {
            Toast.makeText(requireContext(), "Please enter the amount paid", Toast.LENGTH_SHORT).show()
            return false
        }
        
        if (binding.etPaymentDate.text.toString().isEmpty()) {
            Toast.makeText(requireContext(), "Please enter the payment date", Toast.LENGTH_SHORT).show()
            return false
        }
        
        return true
    }
    
    private fun savePayment() {
        try {
            // Get walk ID from selected item
            val selectedItem = binding.spinnerWalks.selectedItem.toString()
            val walkIdStr = selectedItem.split("#")[1].split(" ")[0]
            val walkId = walkIdStr.toLong()
            
            val customerPhone = selectedCustomer?.phone ?: return
            val rateCharged = binding.etRateCharged.text.toString().toDouble()
            val amountPaid = binding.etAmountPaid.text.toString().toDouble()
            val amountOutstanding = binding.etAmountOutstanding.text.toString().toDouble()
            val paymentMethod = binding.spinnerPaymentMethod.selectedItem.toString()
            val notes = binding.etNotes.text.toString()
            
            // Parse date string directly to LocalDate
            val dateFormatter = DateTimeFormatter.ofPattern("MM/dd/yyyy")
            val paymentDate = LocalDate.parse(binding.etPaymentDate.text.toString(), dateFormatter)
            
            val payment = Payment(
                walkId = walkId,
                customerPhone = customerPhone,
                rateCharged = rateCharged,
                amountPaid = amountPaid,
                amountOutstanding = amountOutstanding,
                paymentDate = paymentDate,
                paymentMethod = paymentMethod,
                notes = notes
            )
            
            viewLifecycleOwner.lifecycleScope.launch {
                val paymentId = viewModel.insertPayment(payment)
                if (paymentId > 0) {
                    Toast.makeText(requireContext(), "Payment saved successfully", Toast.LENGTH_SHORT).show()
                    dismiss()
                } else {
                    Toast.makeText(requireContext(), "Failed to save payment", Toast.LENGTH_SHORT).show()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}