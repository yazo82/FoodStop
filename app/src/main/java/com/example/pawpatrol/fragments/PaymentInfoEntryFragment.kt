package com.example.pawpatrol.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.pawpatrol.databinding.FragmentPaymentInfoEntryBinding
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class PaymentInfoEntryFragment : Fragment() {
    private var _binding: FragmentPaymentInfoEntryBinding? = null
    private val binding get() = _binding!!
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPaymentInfoEntryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        binding.toolbar.setNavigationOnClickListener {
            findNavController().navigateUp()
        }
        
        // Display placeholder message
        binding.tvPlaceholder.text = "Payment Information Entry - Coming Soon"
        binding.tvPlaceholder.visibility = View.VISIBLE
        
        // Add a button to return to previous screen
        binding.btnBack.setOnClickListener {
            Toast.makeText(requireContext(), "Feature coming soon", Toast.LENGTH_SHORT).show()
            findNavController().navigateUp()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}