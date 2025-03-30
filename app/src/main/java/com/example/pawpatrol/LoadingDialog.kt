package com.example.pawpatrol

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import com.bumptech.glide.Glide
import com.example.pawpatrol.databinding.DialogLoadingBinding

class LoadingDialog(context: Context) : Dialog(context) {
    private val binding: DialogLoadingBinding

    init {
        binding = DialogLoadingBinding.inflate(layoutInflater)
        setContentView(binding.root)
        window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        setCancelable(false)

        // Use Glide to load the GIF from drawable resources
        try {
            Glide.with(context)
                .asGif()
                .load(R.drawable.loading_animation) // Use a drawable resource instead of file path
                .into(binding.loadingGif)
        } catch (e: Exception) {
            // Fallback if loading fails
            binding.loadingGif.setImageResource(R.drawable.ic_launcher_foreground)
        }
    }
}