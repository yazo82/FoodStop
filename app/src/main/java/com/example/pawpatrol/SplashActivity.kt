package com.example.pawpatrol

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.res.ResourcesCompat
import com.bumptech.glide.Glide
import com.example.pawpatrol.databinding.ActivitySplashBinding

class SplashActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySplashBinding
    private val appName = "PawPatrol"
    private var charIndex = 0
    private val textDelay = 150L // milliseconds between each character
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Load GIF using Glide
        binding.gifImageView.visibility = View.VISIBLE
        try {
            Glide.with(this)
                .asGif()
                .load(R.drawable.loading_animation)
                .into(binding.gifImageView)
        } catch (e: Exception) {
            // Fallback if loading fails
            binding.gifImageView.setImageResource(R.drawable.ic_launcher_foreground)
        }
        
        // Set custom font
        val customFont = ResourcesCompat.getFont(this, R.font.chumbly)
        binding.appNameTextView.typeface = customFont
        
        // Start with empty text
        binding.appNameTextView.text = ""
        
        // Animate text one character at a time
        animateText()
        
        // Calculate total animation time (GIF + text animation)
        val totalAnimTime = textDelay * appName.length + 1000 // Extra 1 second after text completes
        
        // Navigate to main activity after animation completes
        Handler(Looper.getMainLooper()).postDelayed({
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }, totalAnimTime)
    }
    
    private fun animateText() {
        if (charIndex < appName.length) {
            // Append next character
            binding.appNameTextView.text = appName.substring(0, charIndex + 1)
            charIndex++
            
            // Schedule next character
            Handler(Looper.getMainLooper()).postDelayed({
                animateText()
            }, textDelay)
        }
    }
}