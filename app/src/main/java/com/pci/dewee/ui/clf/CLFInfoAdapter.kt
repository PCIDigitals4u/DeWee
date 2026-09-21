package com.pci.dewee.ui.clf

import android.app.AlertDialog
import android.content.ContentValues
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.RecyclerView
import com.google.gson.Gson
import com.pci.dewee.R
import com.pci.dewee.databinding.ItemClfBinding
import com.pci.dewee.ui.data.repositry.Repository

import com.pci.dewee.utill.ApiException
import com.pci.dewee.utill.Coroutines
import com.pci.dewee.utill.DialogUtilNew
import com.pci.dewee.utill.NetworkUtils
import com.pci.dewee.utill.NoInternetException
import com.pci.dewee.utill.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import java.io.File
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class CLFInfoAdapter(
    private val repository: Repository,
    private val activity: ClfListActivity,
    private var items: List<CLFWithLocation>,
    private val onUploadClick: (CLFInfo) -> Unit
) : RecyclerView.Adapter<CLFInfoAdapter.CLFViewHolder>() {

    inner class CLFViewHolder(val binding: ItemClfBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CLFViewHolder {
        val binding = ItemClfBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CLFViewHolder(binding)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onBindViewHolder(holder: CLFViewHolder, position: Int) {
        val item = items[position]
        with(holder.binding) {
//            tvDistrictName.text = "District: ${item.districtName}"
//            tvBlockName.text = "Block: ${item.blockName}"
            tvCLFName.text = "CLF Name: ${item.clfInfo.NameofCLF}"
            tvCLFAddress.text = "Address: ${item.clfInfo.CLFAddress}"
            tvFirstMeetingDate.text = "First Meeting Date: ${item.clfInfo.FirstMeetingDate}"
            tvSecondMeetingDate.text = "Second Meeting Date: ${item.clfInfo.SecondMeetingDate}"
            tvNameofBMM.text = "BMM Name: ${item.clfInfo.NameofBMM}"
            tvBMMContactNo.text =
                "BMM Contact: ${maskMobileNumber(item.clfInfo.BMMContactNo)}"

            tvNameofBookkeeper.text =
                "Bookkeeper Name: ${item.clfInfo.NameofBookkeeper}"

            tvBookKeeperContactNo.text =
                "Bookkeeper Contact: ${maskMobileNumber(item.clfInfo.BookKeeperContactNo)}"
            tvLocation.text = "Location: ${item.clfInfo.Location}"
            tvDataExported.text =
                if (item.clfInfo.isExported == 1) "Data Exported: Yes" else "Data Exported: No"
            if (item.clfInfo.isExported == 1) btnself.visibility =
                View.VISIBLE else btnself.visibility = View.GONE

// Show or hide upload button
            btnUpload.visibility = if (item.clfInfo.isExported == 0) View.VISIBLE else View.GONE
            deleteRecord.visibility = if (item.clfInfo.isExported == 0) View.VISIBLE else View.GONE
            btnUpload.setOnClickListener {
                val confirmationDialog = AlertDialog.Builder(activity)
                    .setTitle("Confirm Upload")
                    .setMessage("Once uploaded, you won't be able to change this record. Do you want to continue?")
                    .setPositiveButton("Yes") { dialog, _ ->
                        dialog.dismiss()
                        activity.lifecycleScope.launch {

                            val updatedData = item.clfInfo.copy(isExported = 1)
                            val datas = Gson().toJson(updatedData)
                            print("dfdsffg$datas")
                            saveTextLocally(datas, "beneficiary_data_clf.json")
                            if (NetworkUtils.isNetworkAvailable(activity)) {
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
                                        "beneficiary_data_clf_${item.clfInfo.NameofCLF}.json"
                                    )

                                    try {
                                        Coroutines.main {

                                            val response =
                                                repository.uploadCLFData(
                                                    updatedData
                                                )
                                            if (response.data != null) {
                                                val value = response.data.success
                                                if (value) {
                                                    val updateDataClf = response.data.CLF_Id
                                                    GlobalScope.launch(Dispatchers.IO) {
                                                        repository.updateIsExportedCLF(
                                                            item.clfInfo.uuid,
                                                            1,
                                                            updateDataClf
                                                        )
                                                    }
                                                    DialogUtilNew.stopProgressDisplayNew(
                                                        activity,
                                                        ""
                                                    )
                                                    activity.toast(response.data.message.toString())
                                                    activity.finish()
                                                    activity.startActivity(
                                                        Intent(
                                                            activity,
                                                            ClfListActivity::class.java
                                                        )
                                                    )
                                                } else {
                                                    activity.toast(response.data.message)
                                                    DialogUtilNew.stopProgressDisplay()
                                                }
                                            } else {
                                                activity.toast(response.message!!)
                                                DialogUtilNew.stopProgressDisplay()
                                            }
                                        }


                                    } catch (e: ApiException) {
                                        activity.toast(
                                            e.message!!
                                        )
                                        DialogUtilNew.stopProgressDisplay()
                                    } catch (e: NoInternetException) {
                                        activity.toast(
                                            e.message!!
                                        )
                                        DialogUtilNew.stopProgressDisplay()
                                    } catch (e: Exception) {
                                        activity.toast(
                                            "error in  calling upload data"
                                        )
                                        DialogUtilNew.stopProgressDisplay()
                                    }

                                } catch (e: ApiException) {
                                    DialogUtilNew.stopProgressDisplay()
                                    activity.toast(e.message!!)
                                } catch (e: NoInternetException) {
                                    DialogUtilNew.stopProgressDisplay()
                                    activity.toast(e.message!!)
                                } catch (e: Exception) {
                                    DialogUtilNew.stopProgressDisplay()
                                    activity.toast("Server error try again. Once again")
                                }
                            } else {
                                activity.runOnUiThread {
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
            deleteRecord.setOnClickListener {
                activity.lifecycleScope.launch(Dispatchers.IO) {
                    if (item.clfInfo.isExported == 0) {
                        repository.deleteCLFByUUID(item.clfInfo.uuid)
                        activity.runOnUiThread {
                            Toast.makeText(
                                activity,
                                "Record deleted successfully!",
                                Toast.LENGTH_SHORT
                            ).show()
                            activity.finish()
                            activity.startActivity(
                                Intent(
                                    activity,
                                    ClfListActivity::class.java
                                )
                            )
                        }
                    } else {
                        activity.runOnUiThread {
                            Toast.makeText(
                                activity,
                                "Cannot delete exported data!",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            }

            val firstDate = extractDateOnly(item.clfInfo.FirstMeetingDate.toString())
            val secondDate = extractDateOnly(item.clfInfo.SecondMeetingDate.toString())
            val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
            val now = LocalDateTime.now()
            val today = now.toLocalDate()

            var warningMessage = ""

// FIRST MEETING CHECK
            try {
                val firstMeeting = LocalDate.parse(firstDate, formatter)
                val hoursToFirst = Duration.between(now, firstMeeting.atStartOfDay()).toHours()

                if (firstMeeting == today) {
                    warningMessage = "First Meeting is today"
                } else if (!firstMeeting.isBefore(today) && hoursToFirst <= 24) {
                    warningMessage = "First Meeting is in 24 hours"
                }
            } catch (_: Exception) {
            }

            // SECOND MEETING CHECK
            try {
                val secondMeeting = LocalDate.parse(secondDate, formatter)
                val hoursToSecond = Duration.between(now, secondMeeting.atStartOfDay()).toHours()

                if (secondMeeting == today) {
                    warningMessage = if (warningMessage.isEmpty()) {
                        "Second Meeting is today"
                    } else {
                        "$warningMessage\nSecond Meeting is today"
                    }
                } else if (!secondMeeting.isBefore(today) && hoursToSecond <= 24) {
                    warningMessage = if (warningMessage.isEmpty()) {
                        "Second Meeting is in 24 hours"
                    } else {
                        "$warningMessage\nSecond Meeting is in 24 hours"
                    }
                }
            } catch (_: Exception) {
            }

// Show the warning message and apply the blinking animation
            if (warningMessage.isNotEmpty()) {
                tvMeetingWarning.text = warningMessage
                val blinkAnim = AnimationUtils.loadAnimation(activity, R.anim.blink)
                tvMeetingWarning.visibility = View.VISIBLE
                tvMeetingWarning.startAnimation(blinkAnim)
            } else {
                tvMeetingWarning.clearAnimation()
                tvMeetingWarning.visibility = View.GONE
            }
            btnself.setOnClickListener {
                val sheet = ClfBottomSheet.newInstance(
                    clfid = item.clfInfo.uuid,
                    clfIdDb = item.clfInfo.CLF_Id!!
                )
                sheet.show(activity.supportFragmentManager, "ClfBottomSheet")
            }

        }
    }
    private fun maskMobileNumber(mobile: String?): String {
        if (mobile.isNullOrEmpty()) return ""

        return if (mobile.length > 4) {
            "*".repeat(mobile.length - 4) + mobile.takeLast(4)
        } else {
            mobile
        }
    }
    override fun getItemCount() = items.size

    fun filterList(filterlist: ArrayList<CLFWithLocation>) {
        items = filterlist
        notifyDataSetChanged()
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
                    activity.contentResolver.insert(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                        contentValues
                    )

                uri?.let {
                    activity.contentResolver.openOutputStream(it)?.use { outputStream ->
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

    private fun extractDateOnly(input: String): String {
        return input.split("T").firstOrNull() ?: input
    }

    override fun getItemId(position: Int): Long {
        return super.getItemId(position)
    }

    override fun getItemViewType(position: Int): Int {
        return super.getItemViewType(position)
    }
}
