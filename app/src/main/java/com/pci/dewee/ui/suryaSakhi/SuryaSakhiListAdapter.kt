package com.pci.dewee.ui.suryaSakhi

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
import com.pci.dewee.databinding.ItemSuryaSakhiBinding
import com.pci.dewee.ui.clf.CLFInfo
import com.pci.dewee.ui.clf.CLFWithLocation
import com.pci.dewee.ui.clf.ClfListActivity
import com.pci.dewee.ui.data.repositry.Repository

import com.pci.dewee.utill.ApiException
import com.pci.dewee.utill.Coroutines
import com.pci.dewee.utill.DialogUtilNew
import com.pci.dewee.utill.NetworkUtils
import com.pci.dewee.utill.NoInternetException
import com.pci.dewee.utill.maskMobileNumber
import com.pci.dewee.utill.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import java.io.File
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class SuryaSakhiListAdapter(
    private val repository: Repository,
    private val activity: SuryaSakhiListActivity,
    private var items: List<SuryaSakhiWithLocation>,
    private val onUploadClick: (SuryaSakhiRoomEntity) -> Unit
) : RecyclerView.Adapter<SuryaSakhiListAdapter.CLFViewHolder>() {

    inner class CLFViewHolder(val binding: ItemSuryaSakhiBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CLFViewHolder {
        val binding =
            ItemSuryaSakhiBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CLFViewHolder(binding)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onBindViewHolder(holder: CLFViewHolder, position: Int) {
        val item = items[position]
        with(holder.binding) {
            tvDistrictName.text = "District: ${item.districtName}"
            tvBlockName.text = "Block: ${item.blockName}"
            tvCLFName.text = "GP Name: ${item.gpname}"
            tvNameofBMM.text = "Name: ${item.clfInfo.Name}"
            tvBMMContactNo.text = "Mobile No.: ${maskMobileNumber(item.clfInfo.PhoneNumber)}"
            tvNameofBookkeeper.text = "Date: ${item.clfInfo.SynDate}"
            tvDataExported.text =
                if (item.clfInfo.IsExported == 1) "Data Exported: Yes" else "Data Exported: No"

            btnUpload.visibility = if (item.clfInfo.IsExported == 0) View.VISIBLE else View.GONE
            if (item.clfInfo.ID == 0) {
                deleteRecord.visibility =
                    if (item.clfInfo.IsExported == 0) View.VISIBLE else View.GONE
            } else {
                deleteRecord.visibility = View.GONE
            }
            btnUpload.setOnClickListener {

                val confirmationDialog = AlertDialog.Builder(activity)
                    .setTitle("Confirm Upload")
                    .setMessage("Once uploaded, you won't be able to change this record. Do you want to continue?")
                    .setPositiveButton("Yes") { dialog, _ ->
                        dialog.dismiss()
                        activity.lifecycleScope.launch {

                            val updatedData = item.clfInfo.copy(IsExported = 1)
                            val datas = Gson().toJson(updatedData)
                            print("dfdsffg$datas")
                            saveTextLocally(datas, "beneficiary_data_surya_sakhi.json")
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
                                        "beneficiary_data_surya_sakhi_${item.clfInfo.Name}.json"
                                    )

                                    try {
                                        Coroutines.main {

                                            val response =
                                                repository.uploadSuryaSakhiData(
                                                    updatedData
                                                )
                                            if (response.data != null) {
                                                val value = response.data.success
                                                if (value) {
                                                    val valuUpdateId = response.data.SuryaSakhi
                                                    GlobalScope.launch(Dispatchers.IO) {
                                                        repository.updateIsExportedSuryaSakhi(
                                                            item.clfInfo.uuid,
                                                            1,
                                                            valuUpdateId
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
                                                            SuryaSakhiListActivity::class.java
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
                        }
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
                    if (item.clfInfo.IsExported == 0) {
                        repository.deleteSuryaSakhiByUUID(item.clfInfo.uuid)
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
                                    SuryaSakhiListActivity::class.java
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
            btnEdit.setOnClickListener {
                val intent = Intent(activity, AddSuryaSakhiActivity::class.java)
                intent.putExtra("suryaListDataItem", item)
                activity.startActivity(intent)
            }


        }
    }

    override fun getItemCount() = items.size

    fun filterList(filterlist: ArrayList<SuryaSakhiWithLocation>) {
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
