package com.example.pawpatrol.fragments

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.pawpatrol.R
import com.example.pawpatrol.databinding.FragmentDogDataEntryBinding
import com.example.pawpatrol.models.Dog
import com.example.pawpatrol.viewmodels.PawPatrolViewModel
import com.example.pawpatrol.viewmodels.SaveResult
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class DogDataEntryFragment : Fragment() {
    private var _binding: FragmentDogDataEntryBinding? = null
    private val binding get() = _binding!!
    private val viewModel: PawPatrolViewModel by viewModels()
    
    // Use direct variables instead of args
    private var ownerPhone: String? = null
    private var dogId: String? = null
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Get arguments from bundle
        ownerPhone = arguments?.getString("ownerPhone")
        dogId = arguments?.getString("dogId")
    }
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDogDataEntryBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        // Setup toolbar with title and back button
        binding.toolbar.setNavigationOnClickListener {
            findNavController().navigateUp()
        }
        
        // Add save button to toolbar
        binding.toolbar.inflateMenu(R.menu.menu_dog_entry)
        binding.toolbar.setOnMenuItemClickListener { menuItem ->
            when (menuItem.itemId) {
                R.id.action_save_dog -> {
                    saveDogData()
                    true
                }
                else -> false
            }
        }
        val dogSizes = resources.getStringArray(R.array.dog_sizes)
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, dogSizes)
        binding.spinnerDogSize.setAdapter(adapter)
        
        // Set initial visibility
        binding.tvLinkedCustomer.visibility = View.GONE
        
        // Set up flow collection for save results
        setupSaveResultObserver()
        
        // Get the owner phone from arguments
        ownerPhone?.let { phone ->
            // Launch a coroutine to fetch the customer
            viewLifecycleOwner.lifecycleScope.launch {
                val customer = viewModel.getCustomerByPhone(phone)
                if (customer != null) {
                    // Set the customer in the ViewModel
                    viewModel.setSelectedCustomer(customer)
                    binding.tvLinkedCustomer.visibility = View.VISIBLE
                    binding.tvLinkedCustomer.text = "Owner: ${customer.name} (${customer.phone})"
                    
                    // Check if we're editing an existing dog
                    if (dogId != null) {
                        // Set title to indicate editing
                        requireActivity().title = "Edit Dog"
                        // Load existing dog data
                        loadExistingDog(phone, dogId!!)
                    } else {
                        // For new dogs, just use timestamp ID
                        binding.etDogId.setText(System.currentTimeMillis().toString())
                    }
                } else {
                    showError("Customer not found")
                    findNavController().navigateUp()
                }
            }
        } ?: findNavController().navigateUp()
    }
    
    private fun setupSaveResultObserver() {
        // Observe save result
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.saveResult.collectLatest { result ->
                when (result) {
                    is SaveResult.Success -> {
                        showToast("Dog saved successfully")
                        kotlinx.coroutines.delay(100) // Small delay to ensure database operation completes
                        findNavController().navigateUp()
                    }
                    is SaveResult.Error -> {
                        if (result.message.contains("customer")) {
                            findNavController().navigateUp()
                        } else {
                            showToast(result.message)
                        }
                    }
                    else -> {} // Handle other cases if needed
                }
            }
        }
    }
    
    private fun showToast(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }
    
    private fun saveDogData() {
        val customer = viewModel.selectedCustomer.value ?: run {
            showError("Please select a customer first")
            findNavController().navigateUp()
            return
        }
        
        // Get values from UI
        val name = binding.etName.text.toString().trim()
        val breed = binding.etBreed.text.toString().trim()
        val size = getDogSize()
        val specialInstructions = binding.etInstructions.text.toString().trim()
        
        // Validate inputs
        if (name.isBlank()) {
            binding.etName.error = "Name is required"
            return
        }
        
        if (breed.isBlank()) {
            binding.etBreed.error = "Breed is required"
            return
        }
        
        // Generate or use existing dog ID
        val dogId = if (this.dogId != null) {
            // Try to parse the existing ID as Long
            try {
                this.dogId!!.toLong()
            } catch (e: NumberFormatException) {
                System.currentTimeMillis() // Fallback to timestamp
            }
        } else {
            System.currentTimeMillis() // Generate a unique ID based on timestamp
        }
        
        // Create dog object
        val dog = Dog(
            dogId = dogId,
            name = name,
            breed = breed,
            size = size,
            customerPhone = customer.phone,  // Use customer.phone instead of undefined 'phone'
            specialInstructions = specialInstructions
        )
        
        // Save dog
        viewLifecycleOwner.lifecycleScope.launch {
            Log.d("DogDataEntry", "Saving dog: ${dog.name} for customer: ${customer.phone}")
            viewModel.saveDog(dog)
            
            // Force refresh the dog list for this customer
            viewModel.getDogsByOwner(customer.phone)
            Log.d("DogDataEntry", "Refreshed dog list for customer: ${customer.phone}")
        }
    }

    // Remove the validateDog function as it's not being used

    private fun getDogSize(): String {
        val selectedSize = binding.spinnerDogSize.text.toString()
        return when (selectedSize) {
            getString(R.string.size_small) -> getString(R.string.size_small)
            getString(R.string.size_medium) -> getString(R.string.size_medium)
            getString(R.string.size_large) -> getString(R.string.size_large)
            else -> getString(R.string.size_small) // Default to "Small" if no valid size is selected
        }
    }
    
    private fun showError(message: String) {
        Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
    }
    
    private fun loadExistingDog(ownerPhone: String, dogId: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                // Convert dogId to Long
                val dogIdLong = dogId.toLongOrNull()
                if (dogIdLong == null) {
                    showError("Invalid dog ID format")
                    findNavController().navigateUp()
                    return@launch
                }
                
                // Get the dog by ID
                viewModel.getDogById(dogIdLong)?.let { dog ->
                    Log.d("DogDataEntry", "Loading dog: ${dog.name}, breed: ${dog.breed}, size: ${dog.size}")
                    binding.apply {
                        etDogId.setText(dog.dogId.toString())
                        etName.setText(dog.name)
                        etBreed.setText(dog.breed)
                        etInstructions.setText(dog.specialInstructions)
                        
                        // Set the text directly for AutoCompleteTextView
                        spinnerDogSize.setText(dog.size, false)
                    }
                } ?: run {
                    showError("Dog not found")
                    findNavController().navigateUp()
                }
            } catch (e: Exception) {
                showError("Error loading dog: ${e.message}")
                findNavController().navigateUp()
            }
        }
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}