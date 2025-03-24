package com.example.pawpatrol

import android.os.Bundle
import android.util.Log
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.example.pawpatrol.R
import com.example.pawpatrol.databinding.ActivityMainBinding
import com.example.pawpatrol.viewmodel.PawPatrolViewModel
import com.google.android.material.bottomnavigation.BottomNavigationView
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    val viewModel: PawPatrolViewModel by viewModels()
    private lateinit var binding: ActivityMainBinding
    private val TAG = "MainActivity"

    override fun onCreate(savedInstanceState: Bundle?) {
        try {
            Log.d(TAG, "Starting onCreate")
            
            // Install splash screen before super.onCreate
            installSplashScreen().setKeepOnScreenCondition { false }
            
            super.onCreate(savedInstanceState)
            
            // Initialize view binding
            binding = ActivityMainBinding.inflate(layoutInflater)
            setContentView(binding.root)
            Log.d(TAG, "View binding initialized")
            
            // Set up navigation
            try {
                val navHostFragment = supportFragmentManager
                    .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
                val navController = navHostFragment.navController
                Log.d(TAG, "Navigation controller initialized")
                
                // Set up bottom navigation
                findViewById<BottomNavigationView>(R.id.bottom_navigation)?.also { bottomNav ->
                    bottomNav.setupWithNavController(navController)
                    Log.d(TAG, "Bottom navigation setup complete")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error setting up navigation: ${e.message}", e)
                // Fall back to simple layout if navigation fails
                setContentView(R.layout.activity_main_simple)
            }
            
            Log.d(TAG, "onCreate completed")
        } catch (e: Exception) {
            Log.e(TAG, "Fatal error in onCreate: ${e.message}", e)
            // Fall back to simple layout if there's a fatal error
            setContentView(R.layout.activity_main_simple)
        }
    }
}