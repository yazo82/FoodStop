package com.example.pawpatrol.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.asFlow
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.pawpatrol.R
import com.example.pawpatrol.databinding.FragmentHomeBinding
import com.example.pawpatrol.models.Walk
import com.example.pawpatrol.models.WalkStatus
import com.example.pawpatrol.viewmodels.PawPatrolViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.first

@AndroidEntryPoint
class HomeFragment : Fragment() {
    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val viewModel: PawPatrolViewModel by viewModels()
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupClickListeners()
        loadDashboardData()
    }
    
    private fun setupClickListeners() {
        // Setup navigation to other screens
        binding.cardUpcomingWalks.setOnClickListener {
            // Navigate to view details fragment which can show walks
            findNavController().navigate(R.id.action_homeFragment_to_viewDetailsFragment)
        }
        
        binding.cardPaymentsDue.setOnClickListener {
            // Navigate to view details fragment which can show payments
            findNavController().navigate(R.id.action_homeFragment_to_viewDetailsFragment)
        }
        
        binding.cardCustomers.setOnClickListener {
            // Navigate to view details fragment which can show customers
            findNavController().navigate(R.id.action_homeFragment_to_viewDetailsFragment)
        }
        
        binding.cardDogs.setOnClickListener {
            // Navigate to data entry fragment
            findNavController().navigate(R.id.action_global_dataEntryFragment)
        }
    }
    
    private fun loadDashboardData() {
        viewLifecycleOwner.lifecycleScope.launch {
            // Load upcoming walks
            loadUpcomingWalks()
            
            // Load payments due
            loadPaymentsDue()
            
            // Load statistics
            loadStatistics()
        }
    }
    
    private fun loadUpcomingWalks() {
        viewLifecycleOwner.lifecycleScope.launch {
            // Use observe instead of Flow collection for LiveData
            viewModel.getWalksByStatus(WalkStatus.SCHEDULED).observe(viewLifecycleOwner) { walks ->
                // Filter for walks in the next 7 days
                val today = LocalDate.now()
                val upcomingWalks = walks.filter { 
                    it.walkDate >= today && it.walkDate <= today.plusDays(7)
                }.sortedBy { it.walkDate }
                
                if (upcomingWalks.isNotEmpty()) {
                    val nextWalk = upcomingWalks.first()
                    binding.tvUpcomingWalksCount.text = upcomingWalks.size.toString()
                    binding.tvNextWalkInfo.text = formatWalkInfo(nextWalk)
                    binding.tvNextWalkInfo.visibility = View.VISIBLE
                } else {
                    binding.tvUpcomingWalksCount.text = "0"
                    binding.tvNextWalkInfo.visibility = View.GONE
                }
            }
        }
    }
    
    private fun loadPaymentsDue() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val payments = viewModel.getPendingPayments().first()
                val totalDue = payments.sumOf { it.amountOutstanding }
                binding.tvPaymentsDueCount.text = payments.size.toString()
                binding.tvPaymentsDueAmount.text = String.format("$%.2f", totalDue)
                
                if (payments.isNotEmpty()) {
                    binding.tvPaymentsDueAmount.visibility = View.VISIBLE
                } else {
                    binding.tvPaymentsDueAmount.visibility = View.GONE
                }
            } catch (e: Exception) {
                binding.tvPaymentsDueCount.text = "0"
                binding.tvPaymentsDueAmount.visibility = View.GONE
            }
        }
    }
    
    private fun loadStatistics() {
        // Count customers
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val customers = viewModel.getCustomers().first()
                binding.tvCustomersCount.text = customers.size.toString()
            } catch (e: Exception) {
                binding.tvCustomersCount.text = "0"
            }
        }
        
        // Count dogs
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val dogs = viewModel.getDogs().first()
                binding.tvDogsCount.text = dogs.size.toString()
            } catch (e: Exception) {
                binding.tvDogsCount.text = "0"
            }
        }
        
        // Count completed walks
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.getWalksByStatus(WalkStatus.COMPLETED).observe(viewLifecycleOwner) { walks ->
                binding.tvCompletedWalksCount.text = walks.size.toString()
            }
        }
    }
    
    private fun formatWalkInfo(walk: Walk): String {
        val dateFormatter = DateTimeFormatter.ofPattern("MMM dd")
        val formattedDate = walk.walkDate.format(dateFormatter)
        return "$formattedDate at ${walk.walkTime} (${walk.walkDuration} min)"
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}