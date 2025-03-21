package com.example.pawpatrol.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.pawpatrol.databinding.ItemDogBinding
import com.example.pawpatrol.models.Dog

class DogAdapter(
    private val onDogClick: (Dog) -> Unit = {},
    private val onEditClick: (Dog) -> Unit = {},
    private val onDeleteClick: (Dog) -> Unit = {}
) : ListAdapter<Dog, DogAdapter.DogViewHolder>(DogDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DogViewHolder {
        val binding = ItemDogBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return DogViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DogViewHolder, position: Int) {
        val dog = getItem(position)
        holder.binding.apply {
            tvDogName.text = dog.name
            tvDogBreed.text = dog.breed
            tvDogSize.text = "Size: ${dog.size}"
            
            // If there are special instructions, show them
            if (dog.specialInstructions.isNotBlank()) {
                tvSpecialInstructions.text = dog.specialInstructions
                tvSpecialInstructions.visibility = View.VISIBLE
            } else {
                tvSpecialInstructions.visibility = View.GONE
            }
            
            // Set click listeners
            root.setOnClickListener { onDogClick(dog) }
            btnEditDog.setOnClickListener { onEditClick(dog) }
            btnDeleteDog.setOnClickListener { onDeleteClick(dog) }
        }
    }

    // Simplified ViewHolder that just holds the binding
    inner class DogViewHolder(val binding: ItemDogBinding) : RecyclerView.ViewHolder(binding.root)

    private class DogDiffCallback : DiffUtil.ItemCallback<Dog>() {
        override fun areItemsTheSame(oldItem: Dog, newItem: Dog): Boolean {
            return oldItem.dogId == newItem.dogId
        }

        override fun areContentsTheSame(oldItem: Dog, newItem: Dog): Boolean {
            return oldItem == newItem
        }
    }
}