package com.example.pawpatrol.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.pawpatrol.R
import com.example.pawpatrol.databinding.ItemWalkBinding
import com.example.pawpatrol.models.Walk
import com.example.pawpatrol.models.WalkStatus
import java.time.format.DateTimeFormatter

class WalkAdapter(
    private val onWalkClick: (Walk) -> Unit,
    private val onCompleteClick: (Walk) -> Unit,
    private val onCancelClick: (Walk) -> Unit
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

    inner class WalkViewHolder(private val binding: ItemWalkBinding) : 
        RecyclerView.ViewHolder(binding.root) {
        
        private val dateFormatter = DateTimeFormatter.ofPattern("MMM dd, yyyy")
        private val timeFormatter = DateTimeFormatter.ofPattern("h:mm a")
        
        fun bind(walk: Walk) {
            binding.apply {
                tvCustomerPhone.text = walk.customerPhone
                tvWalkDate.text = walk.walkDate.format(dateFormatter)
                tvWalkTime.text = walk.walkTime.format(timeFormatter)
                tvDuration.text = "${walk.duration} minutes"
                tvStatus.text = walk.status.name
                
                // Set status color
                when (walk.status) {
                    WalkStatus.SCHEDULED -> tvStatus.setTextColor(root.context.getColor(R.color.scheduled))
                    WalkStatus.COMPLETED -> tvStatus.setTextColor(root.context.getColor(R.color.completed))
                    WalkStatus.CANCELLED -> tvStatus.setTextColor(root.context.getColor(R.color.cancelled))
                }
                
                // Show/hide action buttons based on status
                if (walk.status == WalkStatus.SCHEDULED) {
                    btnComplete.visibility = View.VISIBLE
                    btnCancel.visibility = View.VISIBLE
                } else {
                    btnComplete.visibility = View.GONE
                    btnCancel.visibility = View.GONE
                }
                
                // Set click listeners
                root.setOnClickListener { onWalkClick(walk) }
                btnComplete.setOnClickListener { onCompleteClick(walk) }
                btnCancel.setOnClickListener { onCancelClick(walk) }
            }
        }
    }

    private class WalkDiffCallback : DiffUtil.ItemCallback<Walk>() {
        override fun areItemsTheSame(oldItem: Walk, newItem: Walk): Boolean {
            return oldItem.walkId == newItem.walkId
        }

        override fun areContentsTheSame(oldItem: Walk, newItem: Walk): Boolean {
            return oldItem == newItem
        }
    }
}