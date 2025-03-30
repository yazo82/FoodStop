package com.example.pawpatrol.fragments

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.setFragmentResult
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.pawpatrol.adapters.WalkAdapter
import com.example.pawpatrol.databinding.FragmentWalkListBinding
import com.example.pawpatrol.models.Walk
import com.example.pawpatrol.models.WalkStatus
import com.example.pawpatrol.viewmodels.PawPatrolViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.time.LocalDate

@AndroidEntryPoint
class WalkListFragment : Fragment() {
    private var _binding: FragmentWalkListBinding? = null
    private val binding get() = _binding!!
    private val viewModel: PawPatrolViewModel by viewModels()
    private lateinit var walkAdapter: WalkAdapter
    private var walkStatus: WalkStatus? = null

    companion object {
        private const val ARG_WALK_STATUS = "walk_status"

        fun newInstance(status: WalkStatus?): WalkListFragment {
            return WalkListFragment().apply {
                arguments = Bundle().apply {
                    status?.let { putString(ARG_WALK_STATUS, it.name) }
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.getString(ARG_WALK_STATUS)?.let {
            walkStatus = WalkStatus.valueOf(it)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentWalkListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        // Initialize walkAdapter first
        setupRecyclerView()
        
        // Then call loadWalks to load the data
        loadWalks()
        
        // The existing code with viewModel.getWalksByStatus can stay as an alternative way to load walks
        viewModel.getWalksByStatus(walkStatus).observe(viewLifecycleOwner) { walks ->
            if (walks.isEmpty()) {
                binding.tvEmpty.visibility = View.VISIBLE
                binding.recyclerView.visibility = View.GONE
            } else {
                binding.tvEmpty.visibility = View.GONE
                binding.recyclerView.visibility = View.VISIBLE
                walkAdapter.submitList(walks)  // Now using walkAdapter instead of adapter
            }
            
            // Log the number of walks for debugging
            android.util.Log.d("WalkListFragment", "Loaded ${walks.size} walks with status $walkStatus")
        }
    }

    private fun setupRecyclerView() {
        walkAdapter = WalkAdapter(
            onWalkClick = { walk ->
                // When a walk is clicked, send the ID to the parent fragment
                // Convert the walkId to a String before passing it to bundleOf
                setFragmentResult("selected_walk", bundleOf("walk_id" to walk.walkId.toString()))
            },
            onCompleteClick = { walk ->
                // Handle complete click
                viewModel.updateWalk(walk.copy(status = WalkStatus.COMPLETED))
                // Refresh the list
                loadWalks()
            },
            onCancelClick = { walk ->
                showCancelWalkDialog(walk)
            },
            onDeleteClick = { walk ->
                showDeleteWalkDialog(walk)
            },
            onEditClick = { walk ->
                // Navigate to edit walk screen or show edit dialog
                showEditWalkDialog(walk)
            }
        )
    
        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = walkAdapter
        }
    }

    // Add these new methods to handle delete and edit actions
    private fun showDeleteWalkDialog(walk: Walk) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete Walk")
            .setMessage("Are you sure you want to delete this walk? This action cannot be undone.")
            .setPositiveButton("Delete") { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    viewModel.deleteWalk(walk)
                    // Show confirmation
                    android.widget.Toast.makeText(
                        requireContext(),
                        "Walk deleted",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showEditWalkDialog(walk: Walk) {
        // Use the ScheduleWalkDialogFragment for editing
        ScheduleWalkDialogFragment.newInstance(
            customerPhone = walk.customerPhone,
            walkId = walk.walkId.toString()
        ).show(parentFragmentManager, "EditWalkDialog")
    }

    private fun loadWalks() {
        viewLifecycleOwner.lifecycleScope.launch {
            when (walkStatus) {
                WalkStatus.SCHEDULED -> {
                    // Get upcoming walks (scheduled walks with future dates)
                    viewModel.getWalks().collectLatest { allWalks: List<Walk> ->
                        val scheduledWalks = allWalks.filter { it.status == WalkStatus.SCHEDULED }
                        val upcomingWalks = scheduledWalks.filter { walk ->
                            walk.walkDate.isAfter(LocalDate.now()) || 
                            (walk.walkDate.isEqual(LocalDate.now()))
                        }
                        updateUI(upcomingWalks)
                    }
                }
                WalkStatus.COMPLETED -> {
                    // Get completed walks
                    viewModel.getWalks().collectLatest { allWalks: List<Walk> ->
                        val completedWalks = allWalks.filter { it.status == WalkStatus.COMPLETED }
                        updateUI(completedWalks)
                    }
                }
                WalkStatus.CANCELLED -> {
                    // Get cancelled walks
                    viewModel.getWalks().collectLatest { allWalks: List<Walk> ->
                        val cancelledWalks = allWalks.filter { it.status == WalkStatus.CANCELLED }
                        updateUI(cancelledWalks)
                    }
                }
                else -> {
                    // Get all walks
                    viewModel.getWalks().collectLatest { walks: List<Walk> ->
                        updateUI(walks)
                    }
                }
            }
        }
    }

    private fun updateUI(walks: List<Walk>) {
        if (walks.isEmpty()) {
            binding.tvEmpty.visibility = View.VISIBLE
            binding.recyclerView.visibility = View.GONE
        } else {
            binding.tvEmpty.visibility = View.GONE
            binding.recyclerView.visibility = View.VISIBLE
            walkAdapter.submitList(walks)
        }
    }

    private fun showCancelWalkDialog(walk: Walk) {
        AlertDialog.Builder(requireContext())
            .setTitle("Cancel Walk")
            .setMessage("Are you sure you want to cancel this walk?")
            .setPositiveButton("Yes") { _, _ ->
                // Update the walk status to CANCELLED
                val cancelledWalk = walk.copy(status = WalkStatus.CANCELLED)
                // Fix the updateWalk call - use viewLifecycleOwner.lifecycleScope.launch
                viewLifecycleOwner.lifecycleScope.launch {
                    viewModel.updateWalk(cancelledWalk)
                }
            }
            .setNegativeButton("No", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    // Inside your WalkListFragment, add this method to handle edit button clicks
    
    // Remove this incomplete method that's causing errors
    // private function setupWalkItemClickListeners should be removed or properly implemented
    // If you need this functionality, it should be part of the WalkAdapter instead
}