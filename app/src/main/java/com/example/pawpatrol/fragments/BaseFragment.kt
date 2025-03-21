package com.example.pawpatrol.fragments

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.pawpatrol.R
import com.google.android.material.bottomnavigation.BottomNavigationView

open class BaseFragment : Fragment() {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupGlobalNavigation()
    }

    protected fun setupGlobalNavigation() {
        // Get reference to bottom navigation view from host activity
        requireActivity().findViewById<BottomNavigationView>(R.id.bottom_navigation)?.let { navView ->
            navView.setOnItemSelectedListener { item ->
                when (item.itemId) {
                    R.id.homeFragment -> navigateToHome()
                    R.id.dataEntryFragment -> navigateToDataEntry()
                    R.id.viewDetailsFragment -> navigateToViewDetails()
                }
                true
            }
        }
    }

    private fun navigateToHome() {
        findNavController().navigate(R.id.action_global_homeFragment)
    }

    private fun navigateToDataEntry() {
        findNavController().navigate(R.id.action_global_dataEntryFragment)
    }

    private fun navigateToViewDetails() {
        findNavController().navigate(R.id.action_global_viewDetailsFragment)
    }

    // Add other common fragment functionality here as needed
    // Example: progress dialogs, error handling, analytics, etc.
} 