package com.example.pawpatrol.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.pawpatrol.R
import com.example.pawpatrol.adapters.DogSelectionAdapter
import com.example.pawpatrol.databinding.DialogScheduleWalkBinding
import com.example.pawpatrol.models.Dog
import com.example.pawpatrol.models.Walk
import com.example.pawpatrol.models.WalkDogCrossRef
import com.example.pawpatrol.models.WalkStatus
import com.example.pawpatrol.viewmodel.PawPatrolViewModel
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@AndroidEntryPoint
class ScheduleWalkDialogFragment : DialogFragment() {
    private var _binding: DialogScheduleWalkBinding? = null
    private val binding get() = _binding!!
    private val viewModel: PawPatrolViewModel by viewModels()
    private lateinit var dogSelectionAdapter: DogSelectionAdapter
    private var selectedDate: LocalDate? = null
    private var selectedTime: LocalTime? = null
    private var customerPhone: String = ""
    private val selectedDogs = mutableListOf<Dog>()
    
    companion object {
        private const val ARG_CUSTOMER_PHONE = "customer_phone"
        
        fun newInstance(customerPhone: String): ScheduleWalkDialogFragment {
            return ScheduleWalkDialogFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_CUSTOMER_PHONE, customerPhone)
                }
            }
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setStyle(STYLE_NORMAL, R.style.FullScreenDialogStyle)
        arguments?.getString(ARG_CUSTOMER_PHONE)?.let {
            customerPhone = it
        }
    }
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DialogScheduleWalkBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupToolbar()
        setupDogSelection()
        setupDateTimePickers()
        setupDurationSpinner()
        loadCustomerDetails()
    }
    
    private fun setupToolbar() {
        binding.toolbar.apply {
            setNavigationOnClickListener { dismiss() }
            setTitle("Schedule Walk")
            inflateMenu(R.menu.menu_schedule_walk)
            setOnMenuItemClickListener { menuItem ->
                when (menuItem.itemId) {
                    R.id.action_save -> {
                        saveWalk()
                        true
                    }
                    else -> false
                }
            }
        }
    }
    
    private fun setupDogSelection() {
        dogSelectionAdapter = DogSelectionAdapter { dog, isSelected ->
            if (isSelected) {
                selectedDogs.add(dog)
            } else {
                selectedDogs.remove(dog)
            }
        }
        
        binding.rvDogs.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = dogSelectionAdapter
        }
    }
    
    private fun setupDateTimePickers() {
        // Set default values
        selectedDate = LocalDate.now()
        selectedTime = LocalTime.now().plusHours(1).withMinute(0)
        
        updateDateTimeDisplay()
        
        binding.btnSelectDate.setOnClickListener {
            showDatePicker()
        }
        
        binding.btnSelectTime.setOnClickListener {
            showTimePicker()
        }
    }
    
    private fun setupDurationSpinner() {
        val durations = arrayOf("30 minutes", "45 minutes", "60 minutes", "90 minutes", "120 minutes")
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, durations)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerDuration.adapter = adapter
        binding.spinnerDuration.setSelection(2) // Default to 60 minutes
    }
    
    private fun loadCustomerDetails() {
        viewLifecycleOwner.lifecycleScope.launch {
            // Load customer info
            val customer = viewModel.getCustomerByPhone(customerPhone)
            customer?.let {
                binding.tvCustomerName.text = it.name
                binding.tvCustomerPhone.text = it.phone
            }
            
            // Load dogs for this customer
            val dogs = viewModel.getDogsByOwnerSync(customerPhone)
            if (dogs.isEmpty()) {
                binding.tvNoDogs.visibility = View.VISIBLE
                binding.rvDogs.visibility = View.GONE
            } else {
                binding.tvNoDogs.visibility = View.GONE
                binding.rvDogs.visibility = View.VISIBLE
                dogSelectionAdapter.submitList(dogs)
            }
        }
    }
    
    private fun showDatePicker() {
        val datePicker = MaterialDatePicker.Builder.datePicker()
            .setTitleText("Select date")
            .setSelection(MaterialDatePicker.todayInUtcMilliseconds())
            .build()
            
        datePicker.addOnPositiveButtonClickListener { selection ->
            selectedDate = Instant.ofEpochMilli(selection)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
            updateDateTimeDisplay()
        }
        
        datePicker.show(childFragmentManager, "DATE_PICKER")
    }
    
    private fun showTimePicker() {
        val currentTime = selectedTime ?: LocalTime.now()
        val timePicker = MaterialTimePicker.Builder()
            .setTimeFormat(TimeFormat.CLOCK_12H)
            .setHour(currentTime.hour)
            .setMinute(currentTime.minute)
            .setTitleText("Select time")
            .build()
            
        timePicker.addOnPositiveButtonClickListener {
            selectedTime = LocalTime.of(timePicker.hour, timePicker.minute)
            updateDateTimeDisplay()
        }
        
        timePicker.show(childFragmentManager, "TIME_PICKER")
    }
    
    private fun updateDateTimeDisplay() {
        val dateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy")
        val timeFormatter = DateTimeFormatter.ofPattern("h:mm a")
        
        selectedDate?.let {
            binding.tvSelectedDate.text = it.format(dateFormatter)
        }
        
        selectedTime?.let {
            binding.tvSelectedTime.text = it.format(timeFormatter)
        }
    }
    
    private fun getDurationMinutes(): Int {
        return when (binding.spinnerDuration.selectedItemPosition) {
            0 -> 30
            1 -> 45
            2 -> 60
            3 -> 90
            4 -> 120
            else -> 60
        }
    }
    
    private fun saveWalk() {
        // Validate inputs
        if (selectedDate == null || selectedTime == null) {
            showError("Please select date and time")
            return
        }
        
        if (selectedDogs.isEmpty()) {
            showError("Please select at least one dog")
            return
        }
        
        // Check if the selected date/time is in the past
        val now = java.time.LocalDateTime.now()
        val walkDateTime = java.time.LocalDateTime.of(selectedDate, selectedTime)
        val isPastWalk = walkDateTime.isBefore(now)
        
        // Set the appropriate status based on whether it's in the past
        val walkStatus = if (isPastWalk) WalkStatus.COMPLETED else WalkStatus.SCHEDULED
        
        // Create the walk object
        val walk = Walk(
            walkId = 0L, // Will be auto-generated
            customerPhone = customerPhone,
            walkDate = selectedDate!!,
            walkTime = selectedTime!!,
            duration = getDurationMinutes(),
            notes = binding.etNotes.text.toString(),
            status = walkStatus // Use the determined status
        )
        
        // Save the walk
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                // Insert the walk and get the ID
                val walkId = viewModel.insertWalk(walk)
                
                // Create dog-walk relationships
                val walkDogRefs = selectedDogs.map { dog ->
                    WalkDogCrossRef(
                        walkId = walkId,
                        dogId = dog.dogId
                    )
                }
                
                // Insert the relationships
                viewModel.insertWalkDogCrossRefs(walkDogRefs)
                
                // If it was automatically marked as completed, show a message
                if (isPastWalk) {
                    android.widget.Toast.makeText(context, 
                        "Walk was in the past and automatically marked as completed", 
                        android.widget.Toast.LENGTH_LONG).show()
                }
                
                // Close the dialog
                dismiss()
            } catch (e: Exception) {
                showError("Failed to save walk: ${e.message}")
            }
        }
    }
    
    private fun showError(message: String) {
        binding.tvError.text = message
        binding.tvError.visibility = View.VISIBLE
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}