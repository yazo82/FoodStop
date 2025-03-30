package com.example.pawpatrol.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.example.pawpatrol.R
import com.example.pawpatrol.databinding.DialogCompleteWalkBinding
import com.example.pawpatrol.models.WalkStatus
import com.example.pawpatrol.viewmodels.PawPatrolViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter

@AndroidEntryPoint
class CompleteWalkDialogFragment : DialogFragment() {
    private var _binding: DialogCompleteWalkBinding? = null
    private val binding get() = _binding!!
    private val viewModel: PawPatrolViewModel by viewModels()
    private var walkId: Long = 0
    
    companion object {
        private const val ARG_WALK_ID = "walk_id"
        
        fun newInstance(walkId: Long): CompleteWalkDialogFragment {
            return CompleteWalkDialogFragment().apply {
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
        _binding = DialogCompleteWalkBinding.inflate(inflater, container, false)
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
            setTitle("Complete Walk")
            inflateMenu(R.menu.menu_complete_walk)
            setOnMenuItemClickListener { menuItem ->
                when (menuItem.itemId) {
                    R.id.action_save -> {
                        completeWalk()
                        true
                    }
                    else -> false
                }
            }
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
                    tvDuration.text = "${walk.walkDuration} minutes"
                    
                    // Show customer info
                    val customer = viewModel.getCustomerByPhone(walk.customerPhone)
                    customer?.let {
                        tvCustomerName.text = it.name
                        tvCustomerPhone.text = it.phone
                    }
                    
                    // Show dogs
                    val dogNames = dogs.joinToString(", ") { it.name }
                    tvDogs.text = dogNames
                    
                    // Show original notes if any
                    if (walk.notes.isNotBlank()) {
                        tvOriginalNotes.text = walk.notes
                        layoutOriginalNotes.visibility = View.VISIBLE
                    } else {
                        layoutOriginalNotes.visibility = View.GONE
                    }
                }
            }
        }
    }
    
    private fun completeWalk() {
        viewLifecycleOwner.lifecycleScope.launch {
            val walkWithDogs = viewModel.getWalkWithDogs(walkId)
            walkWithDogs?.let { walkWithDogs ->
                val updatedWalk = walkWithDogs.walk.copy(
                    status = WalkStatus.COMPLETED,
                    completionNotes = binding.etCompletionNotes.text.toString()
                )
                viewModel.updateWalk(updatedWalk)
                dismiss()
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