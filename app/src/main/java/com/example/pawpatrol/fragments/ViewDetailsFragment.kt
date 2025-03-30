package com.example.pawpatrol.fragments

import android.app.AlertDialog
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
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.pawpatrol.R
import com.example.pawpatrol.adapters.CustomerAdapter
import com.example.pawpatrol.adapters.DogAdapter
import com.example.pawpatrol.databinding.DialogCustomerDetailsBinding
import com.example.pawpatrol.databinding.FragmentViewDetailsBinding
import com.example.pawpatrol.models.Customer
import com.example.pawpatrol.models.Dog
import com.example.pawpatrol.viewmodels.PawPatrolViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class ViewDetailsFragment : Fragment() {

    private var _binding: FragmentViewDetailsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: PawPatrolViewModel by viewModels()
    private lateinit var customerAdapter: CustomerAdapter
    private lateinit var dogAdapter: DogAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentViewDetailsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerViews()
        searchCustomers("")  // Load all customers initially
        observeData()
    }

    // Add this method to display all dogs in the dogsContainer
    private fun displayAllDogs(dogs: List<Dog>) {
        // Clear previous dogs
        binding.dogsContainer.removeAllViews()
        
        if (dogs.isEmpty()) {
            binding.tvNoDogs.visibility = View.VISIBLE
            binding.dogsContainer.visibility = View.GONE
        } else {
            binding.tvNoDogs.visibility = View.GONE
            binding.dogsContainer.visibility = View.VISIBLE
            
            // Add each dog to the container
            for (dog in dogs) {
                val dogView = layoutInflater.inflate(R.layout.item_dog, binding.dogsContainer, false)
                
                // Find views in the inflated layout
                val tvDogName = dogView.findViewById<TextView>(R.id.tvDogName)
                val tvDogBreed = dogView.findViewById<TextView>(R.id.tvDogBreed)
                val tvDogSize = dogView.findViewById<TextView>(R.id.tvDogSize)
                val tvSpecialInstructions = dogView.findViewById<TextView>(R.id.tvSpecialInstructions)
                val btnEditDog = dogView.findViewById<Button>(R.id.btnEditDog)
                val btnDeleteDog = dogView.findViewById<Button>(R.id.btnDeleteDog)
                
                // Set dog data
                tvDogName.text = dog.name
                tvDogBreed.text = "Breed: ${dog.breed}"
                tvDogSize.text = "Size: ${dog.size}"
                
                // Show special instructions if available
                if (dog.specialInstructions.isNotBlank()) {
                    tvSpecialInstructions.text = "Instructions: ${dog.specialInstructions}"
                    tvSpecialInstructions.visibility = View.VISIBLE
                } else {
                    tvSpecialInstructions.visibility = View.GONE
                }
                
                // Set up edit button
                btnEditDog.setOnClickListener {
                    navigateToEditDog(dog)
                }
                
                // Set up delete button
                btnDeleteDog.setOnClickListener {
                    showDeleteDogConfirmationDialog(dog)
                }
                
                // Add the dog view to the container
                binding.dogsContainer.addView(dogView)
            }
        }
    }

    private fun searchCustomers(query: String) {
        viewModel.searchCustomers(query)
    }

    private fun navigateToEditDog(dog: Dog) {
        val action = ViewDetailsFragmentDirections.actionViewDetailsFragmentToDogDataEntryFragment(
            ownerPhone = dog.customerPhone,
            dogId = dog.dogId.toString()
        )
        findNavController().navigate(action)
    }

    private fun setupRecyclerViews() {
        customerAdapter = CustomerAdapter { customer ->
            Log.d("ViewDetails", "Customer selected: ${customer.name}")
            viewModel.setSelectedCustomer(customer)
            viewModel.getDogsByOwner(customer.phone)
            showCustomerDetailsDialog(customer)
        }
        
        dogAdapter = DogAdapter(
            onDogClick = { dog ->
                Log.d("ViewDetails", "Dog selected: ${dog.name}")
            },
            onEditClick = { dog ->
                navigateToEditDog(dog)
            },
            onDeleteClick = { dog ->
                showDeleteDogConfirmationDialog(dog)
            }
        )
        
        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = customerAdapter
        }
        
        // Initially hide the dogs RecyclerView and customer details
        binding.rvDogs.visibility = View.GONE
        binding.customerDetailsGroup.visibility = View.GONE
    }

    private fun showCustomerDetailsDialog(customer: Customer) {
        // Create dialog
        val dialog = Dialog(requireContext())
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        
        // Inflate the dialog layout
        val dialogBinding = DialogCustomerDetailsBinding.inflate(layoutInflater)
        dialog.setContentView(dialogBinding.root)
        
        // Set dialog width to match parent
        val layoutParams = WindowManager.LayoutParams()
        layoutParams.copyFrom(dialog.window?.attributes)
        layoutParams.width = WindowManager.LayoutParams.MATCH_PARENT
        dialog.window?.attributes = layoutParams
        
        // Set up customer details
        dialogBinding.apply {
            tvCustomerName.text = getString(R.string.customer_name_format, customer.name)
            tvCustomerPhone.text = getString(R.string.customer_phone_format, customer.phone)
            tvCustomerEmail.text = getString(
                R.string.customer_email_format,
                customer.email?.ifEmpty { getString(R.string.customer_email_not_provided) } ?: getString(R.string.customer_email_not_provided)
            )
            tvCustomerAddress.text = getString(R.string.customer_address_format, customer.address)
            
            // Set up edit and delete actions
            btnEditCustomer.setOnClickListener {
                navigateToEditCustomer(customer)
                dialog.dismiss()
            }
            
            btnDeleteCustomer.setOnClickListener {
                showDeleteConfirmationDialog(customer)
                dialog.dismiss()
            }
            
            // Set up close button
            btnCloseDialog.setOnClickListener {
                dialog.dismiss()
            }
            
            // Create a new adapter instance for this dialog
            val dialogDogAdapter = DogAdapter(
                onDogClick = { dog -> Log.d("ViewDetails", "Dog selected: ${dog.name}") },
                onEditClick = { dog ->
                    navigateToEditDog(dog)
                    dialog.dismiss()
                },
                onDeleteClick = { dog ->
                    showDeleteDogConfirmationDialog(dog)
                    dialog.dismiss()
                }
            )
            
            // Set up RecyclerView with LinearLayoutManager and adapter
            rvDogs.apply {
                layoutManager = LinearLayoutManager(requireContext())
                adapter = dialogDogAdapter
                setHasFixedSize(true)  // Add this for better performance
            }
            
            // Add a button to add a new dog for this customer
            btnAddDog.setOnClickListener {
                val action = ViewDetailsFragmentDirections.actionViewDetailsFragmentToDogDataEntryFragment(
                    ownerPhone = customer.phone,
                    dogId = null
                )
                findNavController().navigate(action)
                dialog.dismiss()
            }
        }
        
        // Force refresh the dog list for this customer
        viewLifecycleOwner.lifecycleScope.launch {
            Log.d("ViewDetails", "Forcing refresh of dogs for customer: ${customer.phone}")
            viewModel.getDogsByOwner(customer.phone)  // Changed from ownerPhone
            
            // Observe dogs and update the UI
            viewModel.customerDogs.collect { dogs ->
                Log.d("ViewDetails", "Received ${dogs.size} dogs for dialog")
                
                if (dogs.isEmpty()) {
                    dialogBinding.tvNoDogs.visibility = View.VISIBLE
                    dialogBinding.rvDogs.visibility = View.GONE
                } else {
                    dialogBinding.tvNoDogs.visibility = View.GONE
                    dialogBinding.rvDogs.visibility = View.VISIBLE
                    
                    // Get the adapter from the RecyclerView
                    val adapter = dialogBinding.rvDogs.adapter as DogAdapter
                    adapter.submitList(dogs)
                    
                    // Force a layout pass
                    dialogBinding.rvDogs.post {
                        dialogBinding.rvDogs.invalidate()
                    }
                }
            }
        }
        
        // Show the dialog
        dialog.show()
    }

    override fun onResume() {
        super.onResume()
    
        // Refresh the dog list when returning to this fragment
        viewModel.selectedCustomer.value?.let { customer ->
            Log.d("ViewDetailsFragment", "Refreshing dog list for customer: ${customer.phone}")
            // Change ownerPhone to customer.phone (line 115)
            viewModel.getDogsByOwner(customer.phone)
        }
    }

    private fun showDeleteDogConfirmationDialog(dog: Dog) {
        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.delete_dog_title))
            .setMessage(getString(R.string.delete_dog_message, dog.name))
            .setPositiveButton(getString(R.string.delete)) { _, _ ->
                viewModel.deleteDog(dog)
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun observeData() {
        viewLifecycleOwner.lifecycleScope.launch {
            // Observe customers
            launch {
                viewModel.customers.collect { customers ->
                    Log.d("ViewDetails", "Received ${customers.size} customers")
                    if (customers.isEmpty()) {
                        showEmptyState("No customers found")
                    } else {
                        hideEmptyState()
                        customerAdapter.submitList(customers)
                    }
                }
            }
    
            // Observe dogs for selected customer
            launch {
                viewModel.customerDogs.collect { dogs ->
                    Log.d("ViewDetails", "Received ${dogs.size} dogs for customer")
                    dogAdapter.submitList(dogs)
                }
            }
        }
    }

    // Update the navigateToEditCustomer method to pass more customer data
    private fun navigateToEditCustomer(customer: Customer) {
    // Create a bundle with all customer details
    val bundle = Bundle().apply {
    putString("customerPhone", customer.phone)
    putString("customerName", customer.name)
    putString("customerEmail", customer.email)
    putString("customerAddress", customer.address)
    putBoolean("isEditMode", true) // Flag to indicate edit mode
    }
    findNavController().navigate(R.id.customerDataEntryFragment, bundle)
    }

    private fun showDeleteConfirmationDialog(customer: Customer) {
        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.delete_customer_title))
            .setMessage(getString(R.string.delete_customer_message, customer.name))
            .setPositiveButton(getString(R.string.delete)) { _, _ ->
                viewModel.deleteCustomer(customer)
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun showEmptyState(message: String) {
        binding.apply {
            tvEmpty.text = message
            tvEmpty.visibility = View.VISIBLE
            recyclerView.visibility = View.GONE
            customerDetailsGroup.visibility = View.GONE
            rvDogs.visibility = View.GONE
        }
    }

    private fun hideEmptyState() {
        binding.apply {
            tvEmpty.visibility = View.GONE
            recyclerView.visibility = View.VISIBLE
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
        val dialogCustomerAdapter = CustomerAdapter { customer ->
            onCustomerSelected(customer)
            dialog.dismiss()
        }
        
        recyclerView.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = dialogCustomerAdapter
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
            findNavController().navigate(R.id.customerDataEntryFragment)
            dialog.dismiss()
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
                    dialogCustomerAdapter.submitList(customers)
                }
            }
        }
        
        // Show the dialog
        dialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}