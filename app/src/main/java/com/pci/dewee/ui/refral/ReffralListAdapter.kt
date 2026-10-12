package com.pci.dewee.ui.refral

import android.app.AlertDialog
import android.app.ProgressDialog
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.RecyclerView
import com.google.gson.Gson
import com.pci.dewee.R
import com.pci.dewee.databinding.ItemReffralBinding
import com.pci.dewee.ui.data.network.RetrofitClient
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.ui.login.FormActitvity

import com.pci.dewee.utill.Coroutines
import com.pci.dewee.utill.NetworkUtils
import id.zelory.compressor.Compressor
import id.zelory.compressor.constraint.quality
import id.zelory.compressor.constraint.size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File


class ReffralListAdapter(
    private val repository: Repository,
    private val beneficiaryList1: ReffralListActivity,
    private var beneficiaryList: List<AddRefferalSaveModel>,
    private val onItemClick: (AddRefferalSaveModel) -> Unit
) : RecyclerView.Adapter<ReffralListAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemReffralBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(beneficiary: AddRefferalSaveModel) {
            binding.tvOwnerName.text = "Owner: ${beneficiary.NameofOwner}"
            binding.tvMobile.text =
                "Mobile: ${maskMobileNumber(beneficiary.PrimaryMobileNo)}"
            binding.tventrydate.text = "Entry Date: ${beneficiary.SynDate}"
            binding.root.setOnClickListener { onItemClick(beneficiary) }
            binding.tvDataExported.text =
                if (beneficiary.isExported == 1) "Data Exported: Yes" else "Data Exported: No"

            beneficiaryList1.lifecycleScope.launch {
                val referralId = beneficiary.ReferralId
                val exists = repository.isReferralUsed(referralId)

                if (exists) {
                    binding.btnUploadImage.visibility = View.GONE
                } else {
                    binding.btnUploadImage.visibility = View.VISIBLE
                }
            }
            binding.btnUploadData.setOnClickListener {
                if (beneficiary.isExported == 1) {
                    Toast.makeText(beneficiaryList1, "Data already uploaded!", Toast.LENGTH_SHORT)
                        .show()
                    return@setOnClickListener
                }
                val confirmationDialog = AlertDialog.Builder(beneficiaryList1)
                    .setTitle("Confirm Upload")
                    .setMessage("Once uploaded, you won't be able to change this record. Do you want to continue?")
                    .setPositiveButton("Yes") { dialog, _ ->
                        dialog.dismiss()
                        if (NetworkUtils.isNetworkAvailable(beneficiaryList1)) {
                            Coroutines.main {
                                val progressDialog = ProgressDialog(beneficiaryList1)
                                progressDialog.setMessage("Uploading data, please wait...")
                                progressDialog.setCancelable(false)
                                progressDialog.show()

                                try {
                                    val beneficiaryUploadList = arrayListOf(beneficiary)

                                    if (beneficiaryUploadList.isEmpty()) {
                                        Toast.makeText(
                                            beneficiaryList1,
                                            "No data to upload!",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        progressDialog.dismiss()
                                        return@main
                                    }
                                    val datas = Gson().toJson(beneficiary)
                                    print("dfdsf" + datas)
                                    saveTextLocally(
                                        datas,
                                        "beneficiary_data_reffral_${beneficiary.NameofOwner}_${beneficiary.PrimaryMobileNo}.json"
                                    )

                                    val dataResponse = withContext(Dispatchers.IO) {
                                        RetrofitClient.instance.uploadReffralData(
                                            "Bearer ALaPRfBMWBRDgurutJcdc4rRDsXmfK6EsI+hWtYTAUYQ/XPWUVbntbRKF8oJbTnpMg==",beneficiary).execute()
                                    }

                                    if (dataResponse.isSuccessful) {
                                        val responseBody = dataResponse.body()
                                        responseBody?.let {

                                            if (responseBody.success) {
                                                beneficiary.ReferralId = responseBody.ReferralId_pk
                                                withContext(Dispatchers.IO) {
                                                    repository.saveReffralLocalData(
                                                        beneficiary
                                                    )
                                                }
                                                Toast.makeText(
                                                    beneficiaryList1,
                                                    responseBody.message,
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                                withContext(Dispatchers.IO) {
                                                    repository.updateIsExportedReffralData(
                                                        beneficiary.uuid!!,
                                                        1
                                                    )
                                                }
                                                // ✅ Mark data as exported
                                                beneficiary.isExported = 1
                                                binding.tvDataExported.text = "Data Exported: Yes"
                                                binding.tvDataExported.setTextColor(
                                                    ContextCompat.getColor(
                                                        beneficiaryList1,
                                                        R.color.green
                                                    )
                                                )

                                                beneficiaryList1.finish()
                                                beneficiaryList1.startActivity(
                                                    Intent(
                                                        beneficiaryList1,
                                                        ReffralListActivity::class.java
                                                    )
                                                )

                                            } else {
                                                Toast.makeText(
                                                    beneficiaryList1,
                                                    responseBody.message,
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                                progressDialog.dismiss()
                                            }
                                        }
                                    } else {
                                        Toast.makeText(
                                            beneficiaryList1,
                                            "Failed to upload data",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        progressDialog.dismiss()
                                    }
                                } catch (e: Exception) {
                                    Toast.makeText(
                                        beneficiaryList1,
                                        "Error: ${e.message}",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    progressDialog.dismiss()
                                }
                            }
                        }
                        else {
                            Toast.makeText(
                                beneficiaryList1,
                                "You don't have internet connection",
                                Toast.LENGTH_SHORT
                            ).show()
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
            binding.btnUploadImage.setOnClickListener {
                if (beneficiary.isExported == 0) {
                    Toast.makeText(beneficiaryList1, "Please upload data first", Toast.LENGTH_SHORT)
                        .show()
                } else {
                    val intent = Intent(beneficiaryList1, FormActitvity::class.java)
                    intent.putExtra("referralData", beneficiary)
                    beneficiaryList1.startActivity(intent)
                }
            }

            if (beneficiary.isExported == 0) {
                binding.btnUploadData.visibility = View.VISIBLE
                binding.deleteRecord.visibility = View.VISIBLE  // Show delete button
                binding.btnEditData.visibility = View.VISIBLE  // Show delete button
            } else {
                binding.btnUploadData.visibility = View.GONE
                binding.deleteRecord.visibility = View.GONE  // Hide delete button
                binding.btnEditData.visibility = View.GONE  // Hide delete button
            }

            binding.deleteRecord.setOnClickListener {
                beneficiaryList1.lifecycleScope.launch(Dispatchers.IO) {
                    if (beneficiary.isExported == 0) {
                        repository.deleteReffralByUUID(beneficiary.uuid)
                        beneficiaryList1.runOnUiThread {
                            Toast.makeText(
                                beneficiaryList1,
                                "Record deleted successfully!",
                                Toast.LENGTH_SHORT
                            ).show()
                            beneficiaryList1.finish()
                            beneficiaryList1.startActivity(
                                Intent(
                                    beneficiaryList1,
                                    ReffralListActivity::class.java
                                )
                            )
                        }
                    } else {
                        beneficiaryList1.runOnUiThread {
                            Toast.makeText(
                                beneficiaryList1,
                                "Cannot delete exported data!",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            }
            binding.btnEditData.setOnClickListener {
//                val intent = Intent(beneficiaryList1, AddReffralForm::class.java)
//                intent.putExtra("referralData", beneficiary)
//                beneficiaryList1.startActivity(intent)
                val intent = Intent(beneficiaryList1, AddReffralFormCompose::class.java)
                intent.putExtra("referralData", beneficiary)
                beneficiaryList1.startActivity(intent)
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
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding =
            ItemReffralBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(beneficiaryList[position])
    }

    override fun getItemCount(): Int = beneficiaryList.size
    private suspend fun fetchImageFromSDCard(imageName: String): String {
        var WorkPhotoBase64 = ""
//        GlobalScope.launch {
        var imgFile: File? = null
        val imagesDir: File? = beneficiaryList1.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        imgFile = File("$imagesDir/$imageName")

        val compressedImageFile = Compressor.compress(beneficiaryList1, imgFile) {
            quality(50)
            size(524_288) // Max 512 KB
        }
        if (compressedImageFile.exists()) {
            val bitmapm: Bitmap = BitmapFactory.decodeFile(compressedImageFile.absolutePath)
            val outputStream = ByteArrayOutputStream()
            bitmapm.compress(Bitmap.CompressFormat.JPEG, 50, outputStream)
            WorkPhotoBase64 = Base64.encodeToString(outputStream.toByteArray(), Base64.DEFAULT)

        }
//        }
        return WorkPhotoBase64
    }

    private fun getVersionReturn(): String {
        return try {
            val pInfo =
                beneficiaryList1.packageManager.getPackageInfo(beneficiaryList1.packageName, 0)
            pInfo.versionName
        } catch (e: PackageManager.NameNotFoundException) {
            e.printStackTrace()
            "Unknown Version"
        }.toString()
    }

    fun filterList(filterlist: ArrayList<AddRefferalSaveModel>) {
        beneficiaryList = filterlist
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
                    beneficiaryList1.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)

                uri?.let {
                    beneficiaryList1.contentResolver.openOutputStream(it)?.use { outputStream ->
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
