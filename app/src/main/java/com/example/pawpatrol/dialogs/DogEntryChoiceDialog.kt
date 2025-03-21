package com.example.pawpatrol.dialogs

import android.app.Dialog
import android.os.Bundle
import androidx.fragment.app.DialogFragment
import androidx.appcompat.app.AlertDialog

class DogEntryChoiceDialog : DialogFragment() {
    interface DogEntryChoiceListener {
        fun onNewCustomerSelected()
        fun onExistingCustomerSelected()
    }

    private var listener: DogEntryChoiceListener? = null

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        return AlertDialog.Builder(requireContext())
            .setTitle("Add Dog")
            .setMessage("Would you like to add a dog for a new or existing customer?")
            .setPositiveButton("New Customer") { _, _ ->
                listener?.onNewCustomerSelected()
            }
            .setNegativeButton("Existing Customer") { _, _ ->
                listener?.onExistingCustomerSelected()
            }
            .create()
    }

    fun setListener(listener: DogEntryChoiceListener) {
        this.listener = listener
    }
}

