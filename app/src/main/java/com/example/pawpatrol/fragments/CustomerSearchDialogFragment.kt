package com.example.pawpatrol.fragments

import android.app.Dialog
import android.os.Bundle
import android.text.InputType
import android.widget.EditText
import androidx.fragment.app.DialogFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class CustomerSearchDialogFragment : DialogFragment() {
    private var onSearchListener: ((String) -> Unit)? = null

    fun setOnSearchListener(listener: (String) -> Unit) {
        onSearchListener = listener
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val input = EditText(requireContext()).apply {
            hint = "Enter customer phone number"
            inputType = InputType.TYPE_CLASS_PHONE
        }

        return MaterialAlertDialogBuilder(requireContext()).apply {
            setTitle("Find Customer")
            setView(input)
            setPositiveButton("Search") { _, _ ->
                val phone = input.text.toString().trim()
                onSearchListener?.invoke(phone)
                dismiss() // Explicitly dismiss the dialog
            }
            setNegativeButton("Cancel") { _, _ ->
                dismiss()
            }
        }.create()
    }

    override fun onDismiss(dialog: android.content.DialogInterface) {
        super.onDismiss(dialog)
        // Clean up the listener to avoid memory leaks
        onSearchListener = null
    }
}