package com.example.pawpatrol.dialogs

import android.app.Dialog
import android.os.Bundle
import androidx.fragment.app.DialogFragment
import androidx.appcompat.app.AlertDialog
import com.example.pawpatrol.R
import com.google.android.material.textfield.TextInputEditText

class CustomerPhoneVerificationDialog : DialogFragment() {
    interface PhoneVerificationListener {
        fun onVerified(phone: String)
        fun onCreateNewCustomer()
    }

    private var listener: PhoneVerificationListener? = null

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val view = requireActivity().layoutInflater.inflate(R.layout.dialog_phone_input, null)
        val etPhone = view.findViewById<TextInputEditText>(R.id.etPhone)

        return AlertDialog.Builder(requireContext())
            .setView(view)
            .setTitle("Verify Customer Phone")
            .setPositiveButton("Verify") { _, _ ->
                listener?.onVerified(etPhone.text.toString())
            }
            .setNegativeButton("Cancel", null)
            .setNeutralButton("Create New") { _, _ ->
                listener?.onCreateNewCustomer()
            }
            .create()
    }

    fun setListener(listener: PhoneVerificationListener) {
        this.listener = listener
    }
} 