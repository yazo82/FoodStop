package com.example.pawpatrol.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.example.pawpatrol.R
import com.example.pawpatrol.databinding.DialogWalkDetailsBinding
import com.example.pawpatrol.models.WalkStatus
import com.example.pawpatrol.viewmodels.PawPatrolViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter

@AndroidEntryPoint
class WalkDetailsDialogFragment : DialogFragment() {
    private var _binding: DialogWalkDetailsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: PawPatrolViewModel by viewModels()
    private var walkId: Long = 0
    
    companion object {
        private const val ARG_WALK_ID = "walk_id"
        
        fun newInstance(walkId: Long): WalkDetailsDialogFragment {
            return WalkDetailsDialogFragment().apply {
                arguments = Bundle().apply {
                    putLong(ARG_WALK_ID, walkId)
                }
            }
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setStyle(STYLE_NORMAL, R.style.FullScreenDialogStyle)
        arguments?.getLong(ARG_WALK_ID)?.let {
            walkId = it
        }
    }
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DialogWalkDetailsBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupToolbar()
        loadWalkDetails()
    }
    
    private fun setupToolbar() {
        binding.toolbar.apply {
            setNavigationOnClickListener { dismiss() }
            setTitle("Walk Details")
        }
    }
    
    private fun loadWalkDetails() {
        viewLifecycleOwner.lifecycleScope.launch {
            val walkWithDogs = viewModel.getWalkWithDogs(walkId)
            walkWithDogs?.let { walkWithDogs ->
                val walk = walkWithDogs.walk
                val dogs = walkWithDogs.dogs
                
                // Format date and time
                val dateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy")
                val timeFormatter = DateTimeFormatter.ofPattern("h:mm a")
                
                binding.apply {
                    tvWalkDate.text = walk.walkDate.format(dateFormatter)
                    tvWalkTime.text = walk.walkTime.format(timeFormatter)
                    // Change duration to walkDuration (line 82)
                    binding.tvDuration.text = "${walk.walkDuration} minutes"
                    
                    // Add the missing IN_PROGRESS branch (line 86)
                    when (walk.status) {
                        WalkStatus.SCHEDULED -> {
                            binding.tvStatus.text = "Scheduled"
                        }
                        WalkStatus.COMPLETED -> {
                            binding.tvStatus.text = "Completed"
                        }
                        WalkStatus.CANCELLED -> {
                            binding.tvStatus.text = "Cancelled"
                        }
                        WalkStatus.IN_PROGRESS -> {
                            binding.tvStatus.text = "In Progress"
                        }
                    }
                    tvStatus.text = walk.status.name
                    
                    // Set status color
                    when (walk.status) {
                        WalkStatus.SCHEDULED -> tvStatus.setTextColor(requireContext().getColor(R.color.scheduled))
                        WalkStatus.COMPLETED -> tvStatus.setTextColor(requireContext().getColor(R.color.completed))
                        WalkStatus.CANCELLED -> tvStatus.setTextColor(requireContext().getColor(R.color.cancelled))
                        WalkStatus.IN_PROGRESS -> TODO()
                    }
                    
                    // Show customer info
                    val customer = viewModel.getCustomerByPhone(walk.customerPhone)
                    customer?.let {
                        tvCustomerName.text = it.name
                        tvCustomerPhone.text = it.phone
                        tvCustomerAddress.text = it.address
                    }
                    
                    // Show dogs
                    val dogsList = dogs.joinToString("\n") { 
                        "${it.name} (${it.breed}), Size: ${it.size}" +
                        if (it.specialInstructions.isNotBlank()) "\nInstructions: ${it.specialInstructions}" else ""
                    }
                    tvDogs.text = dogsList
                    
                    // Show notes if any
                    if (walk.notes.isNotBlank()) {
                        tvNotes.text = walk.notes
                        layoutNotes.visibility = View.VISIBLE
                    } else {
                        layoutNotes.visibility = View.GONE
                    }
                    
                    // Show completion notes if completed
                    if (walk.status == WalkStatus.COMPLETED && walk.completionNotes.isNotBlank()) {
                        tvCompletionNotes.text = walk.completionNotes
                        layoutCompletionNotes.visibility = View.VISIBLE
                    } else {
                        layoutCompletionNotes.visibility = View.GONE
                    }
                }
            }
        }
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}