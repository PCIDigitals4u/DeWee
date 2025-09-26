package com.pci.dewee.ui.clf

import android.app.DatePickerDialog
import android.content.Context
import android.os.Bundle
import android.text.InputFilter
import android.text.Spanned
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.textfield.TextInputEditText
import com.pci.dewee.R
import java.text.SimpleDateFormat
import java.util.*

class ClfBottomSheet : BottomSheetDialogFragment() {

    interface Listener {
        fun onMeetingSaved(dateOfMeeting: String, participants: Int)
    }

    private var listener: Listener? = null

    fun setListener(l: Listener) { listener = l }

    private lateinit var etDate: TextInputEditText
    private lateinit var etParticipants: TextInputEditText
    private lateinit var btnSave: Button
    private lateinit var btnCancel: Button

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    override fun onAttach(context: Context) {
        super.onAttach(context)
        // optional: auto-set listener if parent implements
        if (context is Listener) listener = context
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val v = inflater.inflate(R.layout.bottom_sheet_meeting_clf, container, false)
        etDate = v.findViewById(R.id.etDate)
        etParticipants = v.findViewById(R.id.etParticipants)
        btnSave = v.findViewById(R.id.btnSave)
        btnCancel = v.findViewById(R.id.btnCancel)

        // Set input filter: max 3 digits and max value 999
        etParticipants.filters = arrayOf(NumberInputFilter(999), InputFilter.LengthFilter(3))

        // Date picker on click
        etDate.setOnClickListener { showDatePicker() }

        // Optional: clear error on typing
        etParticipants.doAfterTextChanged { etParticipants.error = null }
        etDate.doAfterTextChanged { etDate.error = null }

        btnCancel.setOnClickListener { dismiss() }

        btnSave.setOnClickListener {
            val dateStr = etDate.text?.toString().orEmpty().trim()
            val participantsStr = etParticipants.text?.toString().orEmpty().trim()

            var valid = true
            if (dateStr.isEmpty()) {
                etDate.error = "Select date"
                valid = false
            }

            val participants = participantsStr.toIntOrNull()
            if (participantsStr.isEmpty()) {
                etParticipants.error = "Enter participants"
                valid = false
            } else if (participants == null) {
                etParticipants.error = "Invalid number"
                valid = false
            } else if (participants < 0) {
                etParticipants.error = "Cannot be negative"
                valid = false
            } else if (participants > 999) {
                etParticipants.error = "Max 999"
                valid = false
            }

            if (!valid) return@setOnClickListener

            // send back
            listener?.onMeetingSaved(dateStr, participants!!)
            dismiss()
        }

        return v
    }

    private fun showDatePicker() {
        val cal = Calendar.getInstance()
        val datePicker = DatePickerDialog(
            requireContext(),
            { _, year, month, day ->
                val selected = Calendar.getInstance().apply {
                    set(year, month, day)
                }
                etDate.setText(dateFormat.format(selected.time))
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        )
        datePicker.show()
    }

    // InputFilter to restrict numeric value to maxValue
    class NumberInputFilter(private val maxValue: Int) : InputFilter {
        override fun filter(
            source: CharSequence,
            start: Int,
            end: Int,
            dest: Spanned,
            dstart: Int,
            dend: Int
        ): CharSequence? {
            // Build the resulting string
            val newStr = StringBuilder(dest).apply {
                replace(dstart, dend, source.subSequence(start, end).toString())
            }.toString()

            if (newStr.isEmpty()) return null // allow deletion

            // if not numeric, block
            val num = try { newStr.toInt() } catch (e: NumberFormatException) { return "" }

            return if (num <= maxValue) null else ""
        }
    }
    companion object {
        fun newInstance(clfid: String): ClfBottomSheet {
            val args = Bundle().apply {
                putString("clfid", clfid)
            }
            return ClfBottomSheet().apply {
                arguments = args
            }
        }
    }
}
