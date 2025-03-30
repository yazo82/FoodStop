package com.example.pawpatrol.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.pawpatrol.databinding.ItemWalkBinding
import com.example.pawpatrol.models.Walk
import com.example.pawpatrol.models.WalkStatus
import java.time.format.DateTimeFormatter

class WalkAdapter(
    private val onWalkClick: (Walk) -> Unit,
    private val onCompleteClick: (Walk) -> Unit,
    private val onCancelClick: (Walk) -> Unit,
    private val onDeleteClick: (Walk) -> Unit,
    private val onEditClick: (Walk) -> Unit
) : ListAdapter<Walk, WalkAdapter.WalkViewHolder>(WalkDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WalkViewHolder {
        val binding = ItemWalkBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return WalkViewHolder(binding)
    }

    override fun onBindViewHolder(holder: WalkViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class WalkViewHolder(private val binding: ItemWalkBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(walk: Walk) {
            val dateFormatter = DateTimeFormatter.ofPattern("MMM dd, yyyy")
            val timeFormatter = DateTimeFormatter.ofPattern("h:mm a")
            
            // Fix: Use tvCustomerPhone instead of tvCustomerName
            binding.tvCustomerPhone.text = walk.customerPhone
            binding.tvWalkDate.text = walk.walkDate.format(dateFormatter)
            binding.tvWalkTime.text = walk.walkTime.format(timeFormatter)
            // Fix: Use duration property instead of durationMinutes

            binding.tvDuration.text = "${walk.walkDuration} minutes"
            
            // Set status-specific UI
            when (walk.status) {
                WalkStatus.SCHEDULED -> {
                    binding.tvStatus.text = "Scheduled"
                    binding.layoutScheduledButtons.visibility = View.VISIBLE
                    binding.layoutCompletedButtons.visibility = View.GONE
                }
                WalkStatus.COMPLETED -> {
                    binding.tvStatus.text = "Completed"
                    binding.layoutScheduledButtons.visibility = View.GONE
                    binding.layoutCompletedButtons.visibility = View.VISIBLE
                }
                WalkStatus.CANCELLED -> {
                    binding.tvStatus.text = "Cancelled"
                    binding.layoutScheduledButtons.visibility = View.GONE
                    binding.layoutCompletedButtons.visibility = View.VISIBLE
                }

                WalkStatus.IN_PROGRESS -> TODO()
            }
            
            // Set click listeners
            binding.root.setOnClickListener { onWalkClick(walk) }
            binding.btnComplete.setOnClickListener { onCompleteClick(walk) }
            binding.btnCancel.setOnClickListener { onCancelClick(walk) }
            binding.btnEdit.setOnClickListener { onEditClick(walk) }
            binding.btnDelete.setOnClickListener { onDeleteClick(walk) }
        }
    }

    class WalkDiffCallback : DiffUtil.ItemCallback<Walk>() {
        override fun areItemsTheSame(oldItem: Walk, newItem: Walk): Boolean {
            return oldItem.walkId == newItem.walkId
        }

        override fun areContentsTheSame(oldItem: Walk, newItem: Walk): Boolean {
            return oldItem == newItem
        }
    }
}