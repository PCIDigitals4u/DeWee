package com.pci.dewee.ui.clf

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.text.InputFilter
import android.text.Spanned
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.Toast
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.textfield.TextInputEditText
import com.google.gson.Gson
import com.pci.dewee.R
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.db.AppDatabase.Companion.invoke
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.MyApi.Companion.invoke
import com.pci.dewee.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.utill.ApiException
import com.pci.dewee.utill.Coroutines
import com.pci.dewee.utill.DialogUtilNew
import com.pci.dewee.utill.NetworkUtils
import com.pci.dewee.utill.NoInternetException
import com.pci.dewee.utill.toast
import com.pixplicity.easyprefs.library.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import kotlin.toString

class ClfBottomSheet : BottomSheetDialogFragment() {

    private lateinit var etDate: TextInputEditText
    private lateinit var etParticipants: TextInputEditText
    private lateinit var btnSave: Button
    private lateinit var btnUploadData: Button
    private lateinit var btnCancel: Button
    private lateinit var repository: Repository
    private lateinit var appDatabase: AppDatabase
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    var clfIdDb: Int? = 0
    var contextt: Context? = null
    override fun onAttach(context: Context) {
        super.onAttach(context)
        // optional: auto-set listener if parent implements
        contextt = context

    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val v = inflater.inflate(R.layout.bottom_sheet_meeting_clf, container, false)
        val networkConnectionInterceptor = NetworkConnectionInterceptor(requireContext())
        val api = MyApi(networkConnectionInterceptor)
        appDatabase = AppDatabase(requireContext())
        repository = Repository(api, appDatabase)
        etDate = v.findViewById(R.id.etDate)
        etParticipants = v.findViewById(R.id.etParticipants)
        btnSave = v.findViewById(R.id.btnSave)
        btnUploadData = v.findViewById(R.id.btnUploadData)
        btnCancel = v.findViewById(R.id.btnCancel)
        arguments?.let {
            val dateArg = it.getString("clfid")
            clfIdDb = it.getInt("clfIdDb", 0)

            if (!dateArg.isNullOrEmpty()) {
//                 etDate.setText(dateArg)
            }
            clfIdDb?.let { it1 ->
                if (it1 >= 0) {
                    //                 etParticipants.setText(partArg.toString())
                }
            }
        }
        Coroutines.main {
            val dataFetch = repository.getSessionHeldData(clfIdDb.toString())
            if (dataFetch != null) {
                etDate.setText(dataFetch.DateofMeeting)
                etParticipants.setText(dataFetch.NoOfParticipant.toString())
                btnSave.visibility = View.GONE
                etParticipants.isEnabled = false
                etDate.isEnabled = false
                etParticipants.isClickable = false
                etDate.isClickable = false

                if (dataFetch.isExported == 1) {
                    btnSave.visibility = View.GONE
                    btnUploadData.visibility = View.GONE
                } else {
                    btnSave.visibility = View.VISIBLE
                    btnUploadData.visibility = View.VISIBLE
                }
            } else {
                btnSave.visibility = View.VISIBLE
                etParticipants.isEnabled = true
                etDate.isEnabled = true
                etParticipants.isClickable = true
                etDate.isClickable = true
            }
        }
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
            val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())
            val currentDateTime = dateFormat.format(Date())
            // send back
            val meeting = MeetingSessionHeldEntity(
                uuid = UUID.randomUUID().toString(),
                CLFId_fk = clfIdDb,
                Version = getVersionReturn(),
                DateofMeeting = dateStr,
                NoOfParticipant = participants!!,
                IsActive = "1",
                CreatedBy = Prefs.getString("userId"),
                SynDate = currentDateTime,
                isExported = 0
            )
            lifecycleScope.launch {
                repository.insertMeeting(meeting)
            }
            dismiss()
        }
        btnUploadData.setOnClickListener {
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
            val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())
            val currentDateTime = dateFormat.format(Date())
            // send back
            val meeting = MeetingSessionHeldEntity(
                uuid = UUID.randomUUID().toString(),
                CLFId_fk = clfIdDb,
                Version = getVersionReturn(),
                DateofMeeting = dateStr,
                NoOfParticipant = participants!!,
                IsActive = "1",
                CreatedBy = Prefs.getString("userId"),
                SynDate = currentDateTime,
                isExported = 0
            )
            lifecycleScope.launch {
                repository.insertMeeting(meeting)
            }
            val confirmationDialog = AlertDialog.Builder(contextt)
                .setTitle("Confirm Upload")
                .setMessage("Once uploaded, you won't be able to change this record. Do you want to continue?")
                .setPositiveButton("Yes") { dialog, _ ->
                    dialog.dismiss()
                    lifecycleScope.launch {

                        val updatedData = meeting.copy(isExported = 1)
                        val datas = Gson().toJson(updatedData)
                        print("dfdsffg$datas")
                        saveTextLocally(datas, "beneficiary_session_held.json")
                        if (NetworkUtils.isNetworkAvailable(contextt!!)) {
                            try {
                                println(
                                    "UPLOAD getUploadData====${Gson().toJson(updatedData)}"
                                )
                                DialogUtilNew.displayProgress(
                                    activity,
                                    "Please wait, Data is uploading..."
                                )
                                val datas = Gson().toJson(updatedData)
                                print("dfdsf" + datas)
                                saveTextLocally(
                                    datas,
                                    "beneficiary_data_clf_${meeting.CLFId_fk}.json"
                                )

                                try {
                                    Coroutines.main {

                                        val response =
                                            repository.uploadCLFSessionHeldData(
                                                updatedData
                                            )
                                        if (response.data != null) {
                                            val value = response.data.success
                                            if (value) {
                                                val updateDataClf = response.data.CLF_Id
                                                GlobalScope.launch(Dispatchers.IO) {
                                                    repository.updateIsExportedCLFSessionHeld(
                                                        clfIdDb.toString(),
                                                        1
                                                    )
                                                }
                                                DialogUtilNew.stopProgressDisplayNew(
                                                    activity,
                                                    ""
                                                )
                                                contextt!!.toast(response.data.message.toString())
                                                dismiss()

                                            } else {
                                                contextt!!.toast(response.data.message)
                                                DialogUtilNew.stopProgressDisplay()

                                            }
                                        } else {
                                            contextt!!.toast(response.message!!)
                                            DialogUtilNew.stopProgressDisplay()

                                        }
                                    }


                                } catch (e: ApiException) {
                                    contextt!!.toast(
                                        e.message!!
                                    )
                                    DialogUtilNew.stopProgressDisplay()

                                } catch (e: NoInternetException) {
                                    contextt!!.toast(
                                        e.message!!
                                    )
                                    DialogUtilNew.stopProgressDisplay()
                                } catch (e: Exception) {
                                    contextt!!.toast(
                                        "error in  calling upload data"
                                    )
                                    DialogUtilNew.stopProgressDisplay()

                                }

                            } catch (e: ApiException) {
                                DialogUtilNew.stopProgressDisplay()
                                contextt!!.toast(e.message!!)
                            } catch (e: NoInternetException) {
                                DialogUtilNew.stopProgressDisplay()
                                contextt!!.toast(e.message!!)
                            } catch (e: Exception) {
                                DialogUtilNew.stopProgressDisplay()
                                contextt!!.toast("Server error try again. Once again")
                            }
                        } else {
                            activity?.runOnUiThread {
                                Toast.makeText(
                                    activity,
                                    "You don't have internet connection,data saved locally.Please upload later from list.",
                                    Toast.LENGTH_SHORT
                                ).show()

                            }
                        }
                    } // Send data back to activity to upload
                }
                .setNegativeButton("Cancel") { dialog, _ ->
                    dialog.dismiss()
                }
                .create()

            confirmationDialog.setCancelable(false)
            confirmationDialog.setCanceledOnTouchOutside(false)
            confirmationDialog.show()

        }

        return v
    }

    private fun getVersionReturn(): String {
        return try {
            val pInfo =
                requireContext().packageManager.getPackageInfo(requireContext().packageName, 0)
            pInfo.versionName
        } catch (e: PackageManager.NameNotFoundException) {
            e.printStackTrace()
            "Unknown Version"
        }.toString()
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
            val num = try {
                newStr.toInt()
            } catch (e: NumberFormatException) {
                return ""
            }

            return if (num <= maxValue) null else ""
        }
    }

    companion object {
        fun newInstance(clfid: String, clfIdDb: Int): ClfBottomSheet {
            val args = Bundle().apply {
                putString("clfid", clfid)
                putInt("clfIdDb", clfIdDb)
            }
            return ClfBottomSheet().apply {
                arguments = args
            }
        }
    }

    private fun saveTextLocally(textData: String, fileName: String) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                // ✅ Scoped Storage - Save in Downloads Folder (Android 10+)
                val contentValues = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }

                val uri =
                    requireContext().contentResolver.insert(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                        contentValues
                    )

                uri?.let {
                    requireContext().contentResolver.openOutputStream(it)?.use { outputStream ->
                        outputStream.write(textData.toByteArray())
                        outputStream.flush()
                    }
                    Log.d("TXT_SAVE", "TXT saved at: $it")
                } ?: Log.e("TXT_SAVE_ERROR", "Failed to create file")
            } else {
                // ✅ Older Android Versions (Below 10)
                val file = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    fileName
                )
                file.writeText(textData, Charsets.UTF_8)
                Log.d("TXT_SAVE", "TXT saved at: ${file.absolutePath}")
            }
        } catch (e: Exception) {
            Log.e("TXT_SAVE_ERROR", "Error saving TXT: ${e.message}")
        }
    }
}
