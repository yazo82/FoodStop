package com.example.pawpatrol.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.pawpatrol.adapters.DogSelectionAdapter
import com.example.pawpatrol.databinding.FragmentWalkInfoEntryBinding
import com.example.pawpatrol.models.WalkStatus
import com.example.pawpatrol.viewmodels.PawPatrolViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import android.util.Log

@AndroidEntryPoint
class WalkInfoEntryFragment : Fragment() {

    private var _binding: FragmentWalkInfoEntryBinding? = null
    private val binding get() = _binding!!
    private val viewModel: PawPatrolViewModel by viewModels()
    
    private var walkId: String? = null
    private var customerPhone: String? = null
    private var isEditMode = false
    private lateinit var dogSelectionAdapter: DogSelectionAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            walkId = it.getString("walkId")
            customerPhone = it.getString("customerPhone")
            isEditMode = walkId != null
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentWalkInfoEntryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        // Set up the title based on mode
        binding.tvTitle.text = if (isEditMode) "Edit Walk" else "Schedule Walk"
        
        // Set up date picker
        setupDatePicker()
        
        // Set up time picker
        setupTimePicker()
        
        // Set up duration spinner
        setupDurationSpinner()
        
        // Set up status spinner
        setupStatusSpinner()
        
        // Set up dog selection
        setupDogSelection()
        
        // Load customer details
        customerPhone?.let { phone ->
            loadCustomerDetails(phone)
            loadDogsForCustomer(phone)
        }
        
        // If editing, load existing walk data
        if (isEditMode && walkId != null) {
            loadWalkData(walkId!!)
        }
        
        // Set up save button
        binding.btnSave.setOnClickListener {
            saveWalk()
        }
        
        // Set up cancel button
        binding.btnCancel.setOnClickListener {
            findNavController().navigateUp()
        }
    }
    
    private fun setupDatePicker() {
        binding.etWalkDate.setOnClickListener {
            val datePickerDialog = android.app.DatePickerDialog(
                requireContext(),
                { _, year, month, dayOfMonth ->
                    val selectedDate = LocalDate.of(year, month + 1, dayOfMonth)
                    val formatter = DateTimeFormatter.ofPattern("MM/dd/yyyy")
                    binding.etWalkDate.setText(selectedDate.format(formatter))
                },
                LocalDate.now().year,
                LocalDate.now().monthValue - 1,
                LocalDate.now().dayOfMonth
            )
            datePickerDialog.show()
        }
    }
    
    private fun setupTimePicker() {
        binding.etWalkTime.setOnClickListener {
            val timePickerDialog = android.app.TimePickerDialog(
                requireContext(),
                { _, hourOfDay, minute ->
                    val selectedTime = LocalTime.of(hourOfDay, minute)
                    val formatter = DateTimeFormatter.ofPattern("hh:mm a")
                    binding.etWalkTime.setText(selectedTime.format(formatter))
                },
                LocalTime.now().hour,
                LocalTime.now().minute,
                false
            )
            timePickerDialog.show()
        }
    }
    
    private fun setupDurationSpinner() {
        val durations = arrayOf("30 minutes", "45 minutes", "60 minutes", "90 minutes", "120 minutes")
        
        // Create a more visible adapter with a better layout
        val adapter = ArrayAdapter(
            requireContext(), 
            android.R.layout.simple_spinner_dropdown_item,  // Changed from simple_spinner_item for better visibility
            durations
        )
        
        binding.spinnerDuration.adapter = adapter
        
        // Set a default selection (e.g., 30 minutes)
        binding.spinnerDuration.setSelection(0)
        
        // Add a log to verify the spinner is being populated
        Log.d("PAWPATROL_DEBUG", "Duration spinner populated with ${durations.size} items")
    }
    
    private fun setupStatusSpinner() {
        val statuses = WalkStatus.entries.map { it.name }
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, statuses)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerStatus.adapter = adapter
    }
    
    private fun setupDogSelection() {
        dogSelectionAdapter = DogSelectionAdapter()
        binding.rvDogs.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = dogSelectionAdapter
        }
    }
    
    private fun loadCustomerDetails(phone: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            val customer = viewModel.getCustomerByPhone(phone)
            if (customer != null) {
                binding.tvCustomerName.text = customer.name
                binding.tvCustomerPhone.text = customer.phone
                binding.tvCustomerAddress.text = customer.address
            }
        }
    }
    
    private fun loadDogsForCustomer(phone: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            // Use the Flow collection method
            viewModel.getDogsByOwner(phone)
            // Observe the dogs state flow
            viewModel.customerDogs.collect { dogs ->
                dogSelectionAdapter.submitList(dogs)
            }
        }
    }
    
    private fun loadWalkData(walkId: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            val walkIdLong = walkId.toLongOrNull() ?: return@launch
            // Use Flow collection
            viewModel.getWalks().collect { walks ->
                val walk = walks.find { it.walkId == walkIdLong }
                
                if (walk != null) {
                    // Set walk date
                    val dateFormatter = DateTimeFormatter.ofPattern("MM/dd/yyyy")
                    binding.etWalkDate.setText(walk.walkDate.format(dateFormatter))
                    
                    // Set walk time
                    binding.etWalkTime.setText(walk.walkTime)
                    
                    // Set walk duration
                    val durationIndex = when (walk.walkDuration) {
                        30 -> 0
                        45 -> 1
                        60 -> 2
                        90 -> 3
                        120 -> 4
                        else -> 0
                    }
                    binding.spinnerDuration.setSelection(durationIndex)
                    
                    // Set walk status
                    val statusIndex = WalkStatus.entries.indexOf(walk.status)
                    binding.spinnerStatus.setSelection(statusIndex)
                    
                    // Set notes
                    binding.etNotes.setText(walk.notes)
                    
                    // Load selected dogs
                    loadSelectedDogsForWalk(walkId)
                }
            }
        }
    }
    
    private fun loadSelectedDogsForWalk(walkId: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            val walkIdLong = walkId.toLongOrNull() ?: return@launch
            
            // Use Flow collection for walkDogs
            viewModel.getWalkDogs().collect { walkDogs ->
                val dogsForWalk = walkDogs.filter { it.walkId == walkIdLong }
                
                // Use Flow collection for dogs
                viewModel.getDogs().collect { allDogs ->
                    val selectedDogs = allDogs.filter { dog ->
                        dogsForWalk.any { it.dogId == dog.dogId }
                    }
                    dogSelectionAdapter.setSelectedDogs(selectedDogs)
                }
            }
        }
    }
    
    private fun saveWalk() {
        // Validate inputs
        val walkDate = binding.etWalkDate.text.toString()
        val walkTime = binding.etWalkTime.text.toString()
        
        if (walkDate.isEmpty() || walkTime.isEmpty()) {
            Toast.makeText(context, "Please fill in all required fields", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Get duration from spinner
        val durationString = binding.spinnerDuration.selectedItem.toString()
        val duration = durationString.split(" ")[0].toInt()
        
        // Get status from spinner
        val statusString = binding.spinnerStatus.selectedItem.toString()
        val status = WalkStatus.valueOf(statusString)
        
        // Get notes
        val notes = binding.etNotes.text.toString()
        
        // Get selected dogs
        val selectedDogs = dogSelectionAdapter.getSelectedDogs()
        val selectedDogIds = selectedDogs.map { it.dogId }
        
        // Add this before the try block in saveWalk()
        Log.d("PAWPATROL_DEBUG", "Saving walk with customer phone: $customerPhone")
        Log.d("PAWPATROL_DEBUG", "Selected dog IDs: ${selectedDogIds.joinToString()}")
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val dateFormatter = DateTimeFormatter.ofPattern("MM/dd/yyyy")
                val parsedDate = LocalDate.parse(walkDate, dateFormatter)
                
                if (isEditMode && walkId != null) {
                    // Update existing walk - use only one update method
                    val walkIdLong = walkId!!.toLongOrNull() ?: return@launch
                    
                    // Convert dogIds to the format expected by the ViewModel
                    val dogIds = selectedDogIds.map { it.toString() }
                    
                    // Use only the second updateWalk method that handles both walk and dog relationships
                    viewModel.updateWalk(
                        walkId = walkId!!,
                        customerPhone = customerPhone ?: "",
                        walkDate = parsedDate,
                        walkTime = walkTime,
                        walkDuration = duration,
                        status = status,
                        notes = notes,
                        dogIds = dogIds
                    )
                    
                    Toast.makeText(context, "Walk updated successfully", Toast.LENGTH_SHORT).show()
                    // Navigate back
                    findNavController().navigateUp()
                } else if (customerPhone != null) {
                    // Create new walk
                    val dogIds = selectedDogIds.map { it.toString() }
                    
                    viewModel.createWalk(
                        customerPhone = customerPhone!!,
                        walkDate = parsedDate,
                        walkTime = walkTime,
                        walkDuration = duration,
                        status = status,
                        notes = notes,
                        dogIds = dogIds
                    )
                    
                    Toast.makeText(context, "Walk scheduled successfully", Toast.LENGTH_SHORT).show()
                    // Navigate back
                    findNavController().navigateUp()
                }
            } catch (e: Exception) {
                // Log the full error to Logcat with a distinctive tag
                Log.e("PAWPATROL_ERROR", "Error saving walk: ${e.message}", e)
                
                // Create a more detailed error message that won't be cut off
                val errorTitle = "Database Error"
                val errorMessage = e.message ?: "Unknown error"
                
                // Display the error in a dialog that won't disappear quickly
                android.app.AlertDialog.Builder(requireContext())
                    .setTitle(errorTitle)
                    .setMessage(errorMessage)
                    .setPositiveButton("OK", null)
                    .setCancelable(false) // Force user to dismiss with the button
                    .show()
            }
        }
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}