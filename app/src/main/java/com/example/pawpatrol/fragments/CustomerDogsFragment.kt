package com.example.pawpatrol.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.pawpatrol.adapters.DogAdapter
import com.example.pawpatrol.databinding.FragmentCustomerDogsBinding
import com.example.pawpatrol.models.Dog
import com.example.pawpatrol.viewmodels.PawPatrolViewModel
import kotlinx.coroutines.launch

class CustomerDogsFragment : Fragment() {
    private var _binding: FragmentCustomerDogsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: PawPatrolViewModel by activityViewModels()
    private lateinit var adapter: DogAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCustomerDogsBinding.inflate(inflater, container, false)
        return binding.root
    }

    private fun setupRecyclerView() {
        adapter = DogAdapter()
        binding.rvDogs.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@CustomerDogsFragment.adapter
        }
    }

    private fun observeDogs() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.dogs.collect { dogs ->
                updateDogList(dogs)
            }
        }
    }

    private fun updateDogList(dogs: List<Dog>) {
        adapter.submitList(dogs)
        binding.tvEmpty.visibility = if (dogs.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        val phone = arguments?.getString("phone") ?: return
        setupRecyclerView()
        observeDogs()
        
        // Use the phone parameter to load dogs immediately
        viewModel.getDogsByOwner(phone)
        
        // Observe selected customer for name display
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.selectedCustomer.collect { customer ->
                customer?.let {
                    binding.tvCustomerName.text = it.name
                    binding.tvCustomerName.visibility = View.VISIBLE
                }
            }
        }
    }

    // Remove duplicate dogs loading from observeSelectedCustomer
    private fun observeSelectedCustomer() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.selectedCustomer.collect { customer ->
                customer?.let {
                    binding.tvCustomerName.text = it.name
                    binding.tvCustomerName.visibility = View.VISIBLE
                }
            }
        }
    }
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
        viewModel.clearSelectedCustomer()
    }
}

