package com.example.pawpatrol.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.pawpatrol.databinding.ItemDogSelectionBinding
import com.example.pawpatrol.models.Dog

class DogSelectionAdapter(
    private val onDogSelectionChanged: (Dog, Boolean) -> Unit
) : ListAdapter<Dog, DogSelectionAdapter.DogSelectionViewHolder>(DogDiffCallback()) {

    // Use Long instead of String to match Dog.dogId type
    private val selectedDogs = mutableSetOf<Long>()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DogSelectionViewHolder {
        val binding = ItemDogSelectionBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return DogSelectionViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DogSelectionViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class DogSelectionViewHolder(private val binding: ItemDogSelectionBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(dog: Dog) {
            binding.apply {
                checkboxDog.text = "${dog.name} (${dog.breed})"
                // Fix type mismatch - both are now Long
                checkboxDog.isChecked = selectedDogs.contains(dog.dogId)
                
                // Set additional info
                tvDogSize.text = "Size: ${dog.size}"
                if (dog.specialInstructions.isNotBlank()) {
                    tvSpecialInstructions.text = "Instructions: ${dog.specialInstructions}"
                } else {
                    tvSpecialInstructions.text = "No special instructions"
                }
                
                // Handle checkbox changes
                checkboxDog.setOnCheckedChangeListener { _, isChecked ->
                    if (isChecked) {
                        selectedDogs.add(dog.dogId)
                    } else {
                        selectedDogs.remove(dog.dogId)
                    }
                    onDogSelectionChanged(dog, isChecked)
                }
                
                // Make the whole item clickable
                root.setOnClickListener {
                    checkboxDog.isChecked = !checkboxDog.isChecked
                }
            }
        }
    }

    private class DogDiffCallback : DiffUtil.ItemCallback<Dog>() {
        override fun areItemsTheSame(oldItem: Dog, newItem: Dog): Boolean {
            return oldItem.dogId == newItem.dogId
        }

        override fun areContentsTheSame(oldItem: Dog, newItem: Dog): Boolean {
            return oldItem == newItem
        }
    }
}