package com.example.pawpatrol.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.pawpatrol.databinding.ItemDogSelectionBinding
import com.example.pawpatrol.models.Dog

class DogSelectionAdapter : ListAdapter<Dog, DogSelectionAdapter.DogSelectionViewHolder>(DogDiffCallback()) {
    
    private val selectedDogs = mutableSetOf<Dog>()
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DogSelectionViewHolder {
        val binding = ItemDogSelectionBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return DogSelectionViewHolder(binding)
    }
    
    override fun onBindViewHolder(holder: DogSelectionViewHolder, position: Int) {
        val dog = getItem(position)
        holder.bind(dog, selectedDogs.contains(dog))
    }
    
    fun getSelectedDogs(): List<Dog> {
        return selectedDogs.toList()
    }
    
    fun setSelectedDogs(dogs: List<Dog>) {
        selectedDogs.clear()
        selectedDogs.addAll(dogs)
        notifyDataSetChanged()
    }
    
    inner class DogSelectionViewHolder(private val binding: ItemDogSelectionBinding) : 
        RecyclerView.ViewHolder(binding.root) {
        
        fun bind(dog: Dog, isSelected: Boolean) {
            binding.tvDogName.text = dog.name
            binding.tvDogBreed.text = dog.breed
            binding.checkBox.isChecked = isSelected
            
            binding.root.setOnClickListener {
                binding.checkBox.isChecked = !binding.checkBox.isChecked
                if (binding.checkBox.isChecked) {
                    selectedDogs.add(dog)
                } else {
                    selectedDogs.remove(dog)
                }
            }
            
            binding.checkBox.setOnCheckedChangeListener { _, isChecked ->
                if (isChecked) {
                    selectedDogs.add(dog)
                } else {
                    selectedDogs.remove(dog)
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