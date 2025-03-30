package com.example.pawpatrol.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.pawpatrol.databinding.DialogScheduleWalkBinding
import com.example.pawpatrol.databinding.ItemDogSelectionBinding
import com.example.pawpatrol.models.Dog
import com.example.pawpatrol.models.WalkDogCrossRef
import com.example.pawpatrol.models.WalkStatus
import com.example.pawpatrol.viewmodels.PawPatrolViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@AndroidEntryPoint
class ScheduleWalkDialogFragment : DialogFragment() {
    
    private var _binding: DialogScheduleWalkBinding? = null
    private val binding get() = _binding!!
    private val viewModel: PawPatrolViewModel by viewModels()
    
    private var customerPhone: String = ""
    private var walkId: String? = null
    private var isEditMode = false
    private var selectedDate: LocalDate = LocalDate.now()
    private var selectedTime: LocalTime = LocalTime.now().plusHours(1).withMinute(0)
    private lateinit var dogSelectionAdapter: DogSelectionAdapter
    
    companion object {
        fun newInstance(customerPhone: String, walkId: String? = null): ScheduleWalkDialogFragment {
            return ScheduleWalkDialogFragment().apply {
                arguments = Bundle().apply {
                    putString("customer_phone", customerPhone)
                    walkId?.let { putString("walk_id", it) }
                }
            }
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            customerPhone = it.getString("customer_phone", "")
            walkId = it.getString("walk_id")
            isEditMode = walkId != null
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
        
        // Set dialog title
        binding.toolbar.title = if (isEditMode) "Edit Walk" else "Schedule Walk"
        
        // Setup date picker
        setupDatePicker()
        
        // Setup time picker
        setupTimePicker()
        
        // Setup dog selection
        setupDogSelection()
        
        // Load customer details
        loadCustomerDetails()
        
        // If editing, load existing walk data
        if (isEditMode && walkId != null) {
            loadWalkData()
        }
        
        // Setup save button
        binding.btnSave.setOnClickListener {
            saveWalk()
        }
        
        // Setup cancel button
        binding.btnCancel.setOnClickListener {
            dismiss()
        }
    }
    
    private fun setupDogSelection() {
        dogSelectionAdapter = DogSelectionAdapter()
        binding.rvDogs.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = dogSelectionAdapter
        }
        
        // Load dogs for this customer
        loadDogsForCustomer()
    }
    
    private fun loadDogsForCustomer() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.getDogs().collect { allDogs ->
                // Filter dogs for this customer
                val customerDogs = allDogs.filter { it.customerPhone == customerPhone }
                
                if (customerDogs.isEmpty()) {
                    binding.tvNoDogs.visibility = View.VISIBLE
                    binding.rvDogs.visibility = View.GONE
                } else {
                    binding.tvNoDogs.visibility = View.GONE
                    binding.rvDogs.visibility = View.VISIBLE
                    dogSelectionAdapter.submitList(customerDogs)
                }
            }
        }
    }
    
    private fun getSelectedDogIds(): List<Long> {
        return dogSelectionAdapter.getSelectedDogs().map { dog ->
            dog.dogId  // This is already a Long, no conversion needed
        }
    }
    
    private fun loadWalkData() {
        walkId?.let { id ->
            viewLifecycleOwner.lifecycleScope.launch {
                viewModel.getWalks().collect { allWalks ->
                    // Find the walk with the matching ID
                    // No conversion needed if walkId in Walk is String
                    val walk = allWalks.find { it.walkId.toString() == id }
                    
                    if (walk != null) {
                        // Set date
                        selectedDate = walk.walkDate
                        binding.tvSelectedDate.text = selectedDate.format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy"))
                        
                        // Set time
                        binding.tvSelectedTime.text = walk.walkTime
                        
                        // Try to parse the time string
                        try {
                            val timeFormatter = DateTimeFormatter.ofPattern("h:mm a")
                            selectedTime = LocalTime.parse(walk.walkTime, timeFormatter)
                        } catch (e: Exception) {
                            selectedTime = LocalTime.now()
                        }
                        
                        // Set duration spinner
                        val durationIndex = when (walk.walkDuration) {
                            30 -> 0
                            45 -> 1
                            60 -> 2
                            90 -> 3
                            120 -> 4
                            else -> 2 // Default to 60 minutes
                        }
                        binding.spinnerDuration.setSelection(durationIndex)
                        
                        // Set notes
                        binding.etNotes.setText(walk.notes)
                        
                        // Load selected dogs
                        loadSelectedDogsForWalk(id)
                    }
                }
            }
        }
    }
    
    // Fix the walkId conversion in loadSelectedDogsForWalk (line 200)
    private fun loadSelectedDogsForWalk(walkId: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            // Get all dogs for this customer
            viewModel.getDogs().collect { allDogs ->
                val customerDogs = allDogs.filter { it.customerPhone == customerPhone }
                
                // Get all walk-dog relationships
                viewModel.getWalkDogs().collect { walkDogs: List<WalkDogCrossRef> ->
                    // Convert String walkId to Long for comparison with WalkDogCrossRef
                    val walkIdLong = walkId.toLongOrNull() ?: return@collect
                    val walkDogRelations = walkDogs.filter { it.walkId == walkIdLong }
                    
                    // Find dogs that are part of this walk
                    val selectedDogs = customerDogs.filter { dog ->
                        // No need to convert dog.dogId as it's already a Long
                        walkDogRelations.any { it.dogId == dog.dogId }
                    }
                    
                    // Set selected dogs in adapter
                    dogSelectionAdapter.setSelectedDogs(selectedDogs)
                }
            }
        }
    }
    
    private fun setupDatePicker() {
        binding.btnSelectDate.setOnClickListener {
            val datePickerDialog = android.app.DatePickerDialog(
                requireContext(),
                { _, year, month, dayOfMonth ->
                    selectedDate = LocalDate.of(year, month + 1, dayOfMonth)
                    val formatter = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy")
                    binding.tvSelectedDate.text = selectedDate.format(formatter)
                },
                selectedDate.year,
                selectedDate.monthValue - 1,
                selectedDate.dayOfMonth
            )
            datePickerDialog.show()
        }
    }
    
    private fun setupTimePicker() {
        binding.btnSelectTime.setOnClickListener {
            val timePickerDialog = android.app.TimePickerDialog(
                requireContext(),
                { _, hourOfDay, minute ->
                    selectedTime = LocalTime.of(hourOfDay, minute)
                    val formatter = DateTimeFormatter.ofPattern("h:mm a")
                    binding.tvSelectedTime.text = selectedTime.format(formatter)
                },
                selectedTime.hour,
                selectedTime.minute,
                false
            )
            timePickerDialog.show()
        }
    }
    
    private fun loadCustomerDetails() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.getCustomers().collect { customers ->
                val customer = customers.find { it.phone == customerPhone }
                if (customer != null) {
                    // Fix: Use the name field instead of firstName and lastName
                    binding.tvCustomerName.text = customer.name
                    binding.tvCustomerPhone.text = customer.phone
                }
            }
        }
    }
    
    // Add the missing saveWalk method
    private fun saveWalk() {
        // Validate inputs
        val walkDate = selectedDate
        val walkTime = selectedTime.format(DateTimeFormatter.ofPattern("h:mm a"))
        val walkDuration = getDurationMinutes()
        val notes = binding.etNotes.text.toString()
        
        // Get selected dogs
        val selectedDogIds = getSelectedDogIds()
        
        if (selectedDogIds.isEmpty()) {
            Toast.makeText(context, "Please select at least one dog", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Save walk
        viewLifecycleOwner.lifecycleScope.launch {
            if (isEditMode && walkId != null) {
                // Convert walkId from String to Long
                val walkIdLong = walkId!!.toLongOrNull()
                if (walkIdLong == null) {
                    Toast.makeText(context, "Invalid walk ID", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                
                // Update existing walk
                viewModel.updateWalk(
                    walkId = walkId!!,
                    customerPhone = customerPhone,
                    walkDate = walkDate,
                    walkTime = walkTime,
                    walkDuration = walkDuration,
                    status = WalkStatus.SCHEDULED,
                    notes = notes,
                    dogIds = selectedDogIds.map { it.toString() }
                )
                Toast.makeText(context, "Walk updated successfully", Toast.LENGTH_SHORT).show()
            } else {
                // Create new walk
                viewModel.createWalk(
                    customerPhone = customerPhone,
                    walkDate = walkDate,
                    walkTime = walkTime,
                    walkDuration = walkDuration,
                    status = WalkStatus.SCHEDULED,
                    notes = notes,
                    dogIds = selectedDogIds.map { it.toString() }
                )
                Toast.makeText(context, "Walk scheduled successfully", Toast.LENGTH_SHORT).show()
            }
            dismiss()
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
    
    // Add the missing DogSelectionAdapter inner class
    inner class DogSelectionAdapter : ListAdapter<Dog, DogSelectionAdapter.DogViewHolder>(
        object : DiffUtil.ItemCallback<Dog>() {
            override fun areItemsTheSame(oldItem: Dog, newItem: Dog): Boolean {
                return oldItem.dogId == newItem.dogId
            }
            
            override fun areContentsTheSame(oldItem: Dog, newItem: Dog): Boolean {
                return oldItem == newItem
            }
        }
    ) {
        
        private val selectedDogs = mutableSetOf<Dog>()
        
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DogViewHolder {
            val binding = ItemDogSelectionBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            return DogViewHolder(binding)
        }
        
        override fun onBindViewHolder(holder: DogViewHolder, position: Int) {
            val dog = getItem(position)
            holder.bind(dog)
        }
        
        fun getSelectedDogs(): List<Dog> {
            return selectedDogs.toList()
        }
        
        fun setSelectedDogs(dogs: List<Dog>) {
            selectedDogs.clear()
            selectedDogs.addAll(dogs)
            notifyDataSetChanged()
        }
        
        inner class DogViewHolder(private val binding: ItemDogSelectionBinding) :
            RecyclerView.ViewHolder(binding.root) {
            
            fun bind(dog: Dog) {
                binding.tvDogName.text = dog.name
                binding.tvDogBreed.text = dog.breed
                binding.checkBox.isChecked = selectedDogs.contains(dog)
                
                binding.root.setOnClickListener {
                    binding.checkBox.isChecked = !binding.checkBox.isChecked
                }
                
                binding.checkBox.setOnCheckedChangeListener { _, isChecked ->
                    if (isChecked) {
                        selectedDogs.add(dog)
                    } else {
                        selectedDogs.remove(dog)
                    }
                }
            }
        }
    }
}