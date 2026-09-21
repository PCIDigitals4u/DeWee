package com.pci.dewee_bihar.ui.login

import android.app.AlertDialog
import android.app.ProgressDialog
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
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
import com.pci.dewee_bihar.R
import com.pci.dewee_bihar.databinding.ItemBeneficiaryBinding
import com.pci.dewee_bihar.ui.beneficiaryMoreInfo.DashboardActivityBeneficiary
import com.pci.dewee_bihar.ui.data.network.RetrofitClient
import com.pci.dewee_bihar.ui.data.repositry.Repository
import com.pci.dewee_bihar.utill.Coroutines
import com.pci.dewee_bihar.utill.NetworkUtils
import com.pixplicity.easyprefs.library.Prefs
import id.zelory.compressor.Compressor
import id.zelory.compressor.constraint.quality
import id.zelory.compressor.constraint.size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File


class TblBeneficiaryAdapter(
    private val repository: Repository,
    private val beneficiaryList1: TblBeneficiaryActivity,
    private var beneficiaryList: List<TblBeneficiary>,
    private val onItemClick: (TblBeneficiary) -> Unit
) : RecyclerView.Adapter<TblBeneficiaryAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemBeneficiaryBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(beneficiary: TblBeneficiary) {
            println("yuguffhj" + Gson().toJson(beneficiary))
            binding.tvEnterpriseName.text = beneficiary.NameofEnterprise
            binding.tvOwnerName.text = "Owner: ${beneficiary.NameofEnterpriseOwner}"
            binding.tvMobile.text = "Mobile: ${maskMobileNumber(beneficiary.PrimaryMobileNo)}"
            binding.tvFullLocation.text = "Location: ${beneficiary.Location}"
            binding.tventrydate.text = "Entry Date: ${beneficiary.CreatedOn}"
            if (beneficiary.stateName != null && beneficiary.stateName.isNotEmpty()) {
                binding.tvStateName.text = beneficiary.stateName
            } else {
                Coroutines.main {
                    val state = repository.getAllStates()
                    if (state.isNotEmpty()) {
                        binding.tvStateName.text = state[0].StateName
                    }
                }

            }
            if (beneficiary.districtName != null && beneficiary.districtName.isNotEmpty()) {
                binding.tvDistrictName.text = beneficiary.districtName
            } else {
                Coroutines.main {
                    val state = repository.getDistrictsByState()
                    if (state.isNotEmpty()) {
                        binding.tvDistrictName.text = state[0].DistrictName
                    }
                }

            }
            if (beneficiary.blockName != null && beneficiary.blockName.isNotEmpty()) {
                binding.tvBlockName.text = beneficiary.blockName
            } else {
                Coroutines.main {
                    val state = repository.getBlocksById(beneficiary.BlockId!!)
                    if (state.isNotEmpty()) {
                        binding.tvBlockName.text = state[0].BlockName
                    }
                }

            }
            if (beneficiary.gpName != null && beneficiary.gpName.isNotEmpty()) {
                binding.tvGPName.text = beneficiary.gpName
            } else {
                Coroutines.main {
                    val state = repository.getGPsById(beneficiary.GPId!!)
                    if (state.isNotEmpty()) {
                        binding.tvGPName.text = state[0].GPName
                    }
                }

            }

            // Enterprise Category
            binding.tvEnterpriseCategory.text =
                if (!beneficiary.EnterpriseCategoryOtherData.isNullOrEmpty())
                    beneficiary.EnterpriseCategoryInEng + "(" + beneficiary.EnterpriseCategoryOtherData + ")"
                else beneficiary.EnterpriseCategoryInEng ?: "-"

// Approval Status
            binding.tvApprovalStatus.text =
                beneficiary.IsAppovedEnterpriseCategoryText ?: "-"

// Approved By
            binding.tvApprovedBy.text =
                beneficiary.ApprovedByName ?: "-"

            when (beneficiary.IsAppovedEnterpriseCategory) {
                1 -> binding.tvApprovalStatus.setTextColor(Color.parseColor("#16A34A")) // Approved
                2 -> binding.tvApprovalStatus.setTextColor(Color.parseColor("#DC2626")) // Rejected
                else -> binding.tvApprovalStatus.setTextColor(Color.parseColor("#F59E0B")) // Pending
            }
            if (beneficiary.ReferralId != null && beneficiary.ReferralId != 0) {
                binding.referredTagTextView.visibility = View.VISIBLE
                binding.referredTagTextView.text = "Beneficiary Added Through Referral"
            } else {
                binding.referredTagTextView.visibility = View.GONE
            }

            binding.root.setOnClickListener { onItemClick(beneficiary) }
            binding.tvDataExported.text =
                if (beneficiary.isExported == 1) "Data Exported: Yes" else "Data Exported: No"
            binding.tvImageExported.text =
                if (beneficiary.isExportedImage == 1) "Image Exported: Yes" else "Image Exported: No"

            binding.btnUploadData.setOnClickListener {
                if (beneficiary.isExported == 1) {
                    Toast.makeText(beneficiaryList1, "Data already uploaded!", Toast.LENGTH_SHORT)
                        .show()
                    return@setOnClickListener
                }

                val confirmationDialog =
                    AlertDialog.Builder(beneficiaryList1).setTitle("Confirm Upload")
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

                                        val jsonData =
                                            Gson().toJson(UploadResponse(tbl_Beneficiary = beneficiaryUploadList))
                                        saveTextLocally(
                                            jsonData,
                                            "beneficiary_data_${beneficiary.PrimaryMobileNo}.json"
                                        )
                                        val dataResponse = withContext(Dispatchers.IO) {
                                            RetrofitClient.instance.uploadBeneficiaryDataNew(
                                                Prefs.getString("username"),
                                                Prefs.getString("password"),
                                                getVersionReturn(),
                                                jsonData
                                            ).execute()
                                        }

                                        if (dataResponse.isSuccessful) {
                                            val responseBody = dataResponse.body()
                                            if (responseBody != null) {
                                                val tableResponse = Gson().fromJson(
                                                    responseBody.message, TableResponse::class.java
                                                )

                                                if (tableResponse.table.isNotEmpty() && tableResponse.table[0].retValue == "Success") {

                                                    progressDialog.dismiss()

                                                    Toast.makeText(
                                                        beneficiaryList1,
                                                        "Data uploaded successfully!",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                    binding.btnUploadImage.isEnabled = true
                                                    withContext(Dispatchers.IO) {
                                                        repository.updateIsExported(
                                                            beneficiary.uuid!!, 1
                                                        )
                                                    }
                                                    // ✅ Mark data as exported
                                                    beneficiary.isExported = 1
                                                    binding.tvDataExported.text = "Data Exported: Yes"
                                                    binding.tvDataExported.setTextColor(
                                                        ContextCompat.getColor(
                                                            beneficiaryList1, R.color.green
                                                        )
                                                    )

                                                    beneficiaryList1.finish()
                                                    beneficiaryList1.startActivity(
                                                        Intent(
                                                            beneficiaryList1,
                                                            TblBeneficiaryActivity::class.java
                                                        )
                                                    )

                                                } else {
                                                    // ✅ Show the actual error/reason from the server
                                                    val errorMsg = if (tableResponse.table.isNotEmpty()) {
                                                        tableResponse.table[0].retValue
                                                    } else {
                                                        "Data upload failed!"
                                                    }

                                                    progressDialog.dismiss()
                                                    Toast.makeText(
                                                        beneficiaryList1,
                                                        errorMsg,
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                }
                                            } else {
                                                progressDialog.dismiss()
                                                Toast.makeText(
                                                    beneficiaryList1,
                                                    "Empty response from server",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        } else {
                                            progressDialog.dismiss()
                                            Toast.makeText(
                                                beneficiaryList1,
                                                "Failed to upload data",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    } catch (e: Exception) {
                                        progressDialog.dismiss()
                                        Toast.makeText(
                                            beneficiaryList1,
                                            "Error: ${e.message}",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            } else {
                                Toast.makeText(
                                    beneficiaryList1,
                                    "You don't have internet connection",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }.setNegativeButton("Cancel") { dialog, _ ->
                            dialog.dismiss()
                        }.create()

                confirmationDialog.setCancelable(false)
                confirmationDialog.setCanceledOnTouchOutside(false)
                confirmationDialog.show()

            }
            binding.btnUploadImage.setOnClickListener {
                if (beneficiary.isExported == 0) {
                    Toast.makeText(beneficiaryList1, "Please upload data first", Toast.LENGTH_SHORT)
                        .show()
                } else {
                    // Upload image code
                    if (NetworkUtils.isNetworkAvailable(beneficiaryList1)) {

                        val progressDialog = ProgressDialog(beneficiaryList1)
                        progressDialog.setMessage("Uploading image, please wait...")
                        progressDialog.setCancelable(false)
                        progressDialog.show()
                        Coroutines.main {
                            try {
                                if (beneficiary.EnterprisePhotoPath!!.isEmpty()) {
                                    Toast.makeText(
                                        beneficiaryList1, "No image available!", Toast.LENGTH_SHORT
                                    ).show()
                                    progressDialog.dismiss()
                                    return@main
                                }

                                val imageBase64 =
                                    fetchImageFromSDCard(beneficiary.EnterprisePhotoPath!!)
                                if (imageBase64.isEmpty()) {
                                    Toast.makeText(
                                        beneficiaryList1,
                                        "Failed to encode image!",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    progressDialog.dismiss()
                                    return@main
                                }

                                val imageResponse = withContext(Dispatchers.IO) {
                                    RetrofitClient.instance.uploadEnterpriseImage(
                                        ImageUploadModel(
                                            getVersionReturn(),
                                            imageBase64,
                                            beneficiary.uuid!!,
                                            "png"
                                        )
                                    ).execute()
                                }
                                saveTextLocally(
                                    imageBase64,
                                    "beneficiary_data_image_${beneficiary.PrimaryMobileNo}_${beneficiary.uuid}.json"
                                )
                                if (imageResponse.isSuccessful) {
                                    val responseBody = imageResponse.body()
                                    if (responseBody != null && responseBody.Table.isNotEmpty() && responseBody.Table[0].statuscode == "200") {
                                        binding.tvImageExported.text = "Image Exported: Yes"
                                        binding.tvImageExported.setTextColor(
                                            ContextCompat.getColor(
                                                beneficiaryList1, R.color.green
                                            )
                                        )
                                        withContext(Dispatchers.IO) {
                                            repository.updateIsExportedImage(beneficiary.uuid!!, 1)
                                        }
                                        Toast.makeText(
                                            beneficiaryList1,
                                            "Image uploaded successfully!",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        beneficiaryList1.finish()
                                        beneficiaryList1.startActivity(
                                            Intent(
                                                beneficiaryList1, TblBeneficiaryActivity::class.java
                                            )
                                        )
                                    } else {
                                        Toast.makeText(
                                            beneficiaryList1,
                                            responseBody!!.Table[0].msg,
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                } else {
                                    Toast.makeText(
                                        beneficiaryList1, "Image upload failed!", Toast.LENGTH_SHORT
                                    ).show()
                                }
                            } catch (e: Exception) {
                                Toast.makeText(
                                    beneficiaryList1, "Error: ${e.message}", Toast.LENGTH_SHORT
                                ).show()
                            } finally {
                                progressDialog.dismiss()
                            }
                        }
                    } else {
                        Toast.makeText(
                            beneficiaryList1,
                            "You don't have internet connection",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

            }
            binding.btnMoreInfo.setOnClickListener {
                val intent = Intent(beneficiaryList1, DashboardActivityBeneficiary::class.java)
                intent.putExtra("beneficiaryId", beneficiary.uuid)
                beneficiaryList1.startActivity(intent)
            }
            binding.btnEditData.setOnClickListener {
               /* val intent = Intent(beneficiaryList1, FormActitvity::class.java)
                intent.putExtra("EditData", beneficiary)
                beneficiaryList1.startActivity(intent)*/
                val intent = Intent(beneficiaryList1, FormComposeActivity::class.java)
                intent.putExtra("EditData", beneficiary)
                beneficiaryList1.startActivity(intent)
            }
            if (beneficiary.isExported == 0) {
                binding.btnUploadData.visibility = View.VISIBLE
                binding.deleteRecord.visibility = View.VISIBLE  // Show delete button
                binding.btnEditData.visibility = View.VISIBLE
            } else {
                binding.btnUploadData.visibility = View.GONE
                binding.deleteRecord.visibility = View.GONE  // Hide delete button
                binding.btnEditData.visibility = View.GONE
            }
            if (beneficiary.isExportedImage == 0) {
                binding.btnUploadImage.visibility = View.VISIBLE
            } else {
                binding.btnUploadImage.visibility = View.GONE

            }
            if (beneficiary.isExported == 1 && beneficiary.isExportedImage == 1) {
                binding.btnMoreInfo.visibility = View.VISIBLE
            } else {
                binding.btnMoreInfo.visibility = View.GONE
            }
            binding.deleteRecord.setOnClickListener {
                beneficiaryList1.lifecycleScope.launch(Dispatchers.IO) {
                    if (beneficiary.isExported == 0) {
                        repository.deleteBeneficiaryByUUID(beneficiary.uuid!!)
                        beneficiaryList1.runOnUiThread {
                            Toast.makeText(
                                beneficiaryList1, "Record deleted successfully!", Toast.LENGTH_SHORT
                            ).show()
                            beneficiaryList1.finish()
                            beneficiaryList1.startActivity(
                                Intent(
                                    beneficiaryList1, TblBeneficiaryActivity::class.java
                                )
                            )
                        }
                    } else {
                        beneficiaryList1.runOnUiThread {
                            Toast.makeText(
                                beneficiaryList1, "Cannot delete exported data!", Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            }
            if (beneficiary.SHGMember == 1) binding.tvShgdata.text = "Yes"
            else binding.tvShgdata.text = "No"

            binding.tvShgdata.setTextColor(
                Color.parseColor(if (beneficiary.SHGMember == 1) "#4CAF50" else "#009688")
            )

            Coroutines.main {
                val counts = repository.getFinalStatus(beneficiary)

                // ── Credit Profile ────────────────────────────────────
                val creditUploaded = counts.creditCount > 0
                binding.tvCreditProfile.text = if (creditUploaded) "Yes" else "No"
                binding.tvCreditProfile.setTextColor(
                    Color.parseColor(if (creditUploaded) "#4CAF50" else "#FF9800")
                )

                // ── Energy Data ───────────────────────────────────────
                val energyUploaded = counts.energyCount > 0
                binding.tvEnergyData.text = if (energyUploaded) "Yes" else "No"
                binding.tvEnergyData.setTextColor(
                    Color.parseColor(if (energyUploaded) "#4CAF50" else "#3F51B5")
                )

                // ── Solar Data ────────────────────────────────────────
                val solarUploaded = counts.installCount > 0
                binding.tvSolarData.text = if (solarUploaded) "Yes" else "No"
                binding.tvSolarData.setTextColor(
                    Color.parseColor(if (solarUploaded) "#4CAF50" else "#009688")
                )

                // ── Solar Image ───────────────────────────────────────
                val solarImageUploaded = counts.installImageCount > 0
                binding.tvSolarDataImage.text = if (solarImageUploaded) "Yes" else "No"
                binding.tvSolarDataImage.setTextColor(
                    Color.parseColor(if (solarImageUploaded) "#4CAF50" else "#009688")
                )
            }

        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding =
            ItemBeneficiaryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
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
            quality(30)
            size(524_288) // Max 512 KB
        }
        if (compressedImageFile.exists()) {
            val bitmapm: Bitmap = BitmapFactory.decodeFile(compressedImageFile.absolutePath)
            val outputStream = ByteArrayOutputStream()
            bitmapm.compress(Bitmap.CompressFormat.JPEG, 30, outputStream)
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

    fun filterList(filterlist: ArrayList<TblBeneficiary>) {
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

                val uri = beneficiaryList1.contentResolver.insert(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues
                )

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
