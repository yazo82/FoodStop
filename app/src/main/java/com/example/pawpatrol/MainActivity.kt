package com.example.pawpatrol

import android.os.Bundle
import android.util.Log
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.example.pawpatrol.databinding.ActivityMainBinding
import com.example.pawpatrol.viewmodels.PawPatrolViewModel
import com.google.android.material.bottomnavigation.BottomNavigationView
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    val viewModel: PawPatrolViewModel by viewModels()
    private lateinit var binding: ActivityMainBinding
    private val TAG = "MainActivity"
    private lateinit var loadingDialog: LoadingDialog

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
            
            // Initialize the loading dialog
            loadingDialog = LoadingDialog(this)
            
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
    
    // Example method to show loading during a long operation
    private fun performLongOperation() {
        // Show loading dialog
        loadingDialog.show()
        
        // Simulate a long operation
        lifecycleScope.launch {
            // Your long-running task here
            delay(2000) // Example delay
            
            // Hide loading dialog when done
            loadingDialog.dismiss()
        }
    }
}