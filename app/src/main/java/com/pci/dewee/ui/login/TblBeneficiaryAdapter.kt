package com.pci.dewee.ui.login

import android.app.AlertDialog
import android.app.ProgressDialog
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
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
import com.google.android.material.chip.Chip
import com.google.gson.Gson
import com.pci.dewee.R
import com.pci.dewee.databinding.ItemBeneficiaryBinding
import com.pci.dewee.ui.beneficiaryMoreInfo.DashboardActivityBeneficiary
import com.pci.dewee.ui.data.network.RetrofitClient
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.utill.Coroutines
import com.pci.dewee.utill.NetworkUtils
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

    companion object {
        // ── Chip color tokens — shared across all status pills ──────────
        private const val GREEN_BG = "#F0FDF4"
        private const val GREEN_TEXT = "#15803D"
        private const val RED_BG = "#FEF2F2"
        private const val RED_TEXT = "#DC2626"

        /**
         * Styles a status Chip consistently: text, pill background, text
         * color and leading icon all flip together based on [isYes].
         */
        fun styleStatusChip(context: Context, chip: Chip, label: String, isYes: Boolean) {
            chip.text = "$label: ${if (isYes) "Yes" else "No"}"

            val bgColor = Color.parseColor(if (isYes) GREEN_BG else RED_BG)
            val textColor = Color.parseColor(if (isYes) GREEN_TEXT else RED_TEXT)

            chip.chipBackgroundColor = ColorStateList.valueOf(bgColor)
            chip.setTextColor(textColor)

            chip.chipIcon = ContextCompat.getDrawable(
                context,
                if (isYes) android.R.drawable.checkbox_on_background
                else android.R.drawable.ic_delete
            )
            chip.chipIconTint = ColorStateList.valueOf(textColor)
        }
    }

    inner class ViewHolder(val binding: ItemBeneficiaryBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(beneficiary: TblBeneficiary) {
            println("yuguffhj" + Gson().toJson(beneficiary))
            binding.tvEnterpriseName.text = beneficiary.NameofEnterprise
            binding.tvOwnerName.text = "Owner: ${beneficiary.NameofEnterpriseOwner}"
//            binding.tvMobile.text = "Mobile: ${beneficiary.PrimaryMobileNo}"
            val mobile = beneficiary.PrimaryMobileNo ?: ""
            binding.tvMobile.text = "Mobile: ${mobile.takeLast(4).padStart(mobile.length, '*')}"
            binding.tvFullLocation.text = " ${beneficiary.Location}"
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

            // ── Data / Image exported chips — styled on initial bind ────
            styleStatusChip(
                beneficiaryList1, binding.tvDataExported, "Data",
                beneficiary.isExported == 1
            )
            styleStatusChip(
                beneficiaryList1, binding.tvImageExported, "Image",
                beneficiary.isExportedImage == 1
            )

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
                                                "Bearer ALaPRfBMWBRDgurutJcdc4rRDsXmfK6EsI+hWtYTAUYQ/XPWUVbntbRKF8oJbTnpMg==",
                                                Prefs.getString("username"),
                                                Prefs.getString("password"),
                                                getVersionReturn(),
                                                jsonData
                                            ).execute()
                                        }

                                        if (dataResponse.isSuccessful) {
                                            val responseBody = dataResponse.body()
                                            responseBody?.let {
                                                val tableResponse = Gson().fromJson(
                                                    it.message, TableResponse::class.java
                                                )
                                                if (tableResponse.table.isNotEmpty() && tableResponse.table[0].retValue == "Success") {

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
                                                    beneficiary.isExported = 1
                                                    styleStatusChip(
                                                        beneficiaryList1, binding.tvDataExported,
                                                        "Data", true
                                                    )

                                                    beneficiaryList1.finish()
                                                    beneficiaryList1.startActivity(
                                                        Intent(beneficiaryList1, TblBeneficiaryActivity::class.java)
                                                    )

                                                } else {
                                                    // 👇 Ab yaha actual server ka retValue message dikhega
                                                    val errorMsg = if (tableResponse.table.isNotEmpty()) {
                                                        tableResponse.table[0].retValue
                                                    } else {
                                                        "Data upload failed!"
                                                    }

                                                    Toast.makeText(
                                                        beneficiaryList1,
                                                        errorMsg,
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                    progressDialog.dismiss()
                                                }
                                            }
                                        }
                                        else {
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
                                        "Bearer ALaPRfBMWBRDgurutJcdc4rRDsXmfK6EsI+hWtYTAUYQ/XPWUVbntbRKF8oJbTnpMg==",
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
                                        styleStatusChip(
                                            beneficiaryList1, binding.tvImageExported,
                                            "Image", true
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
//                val intent = Intent(beneficiaryList1, FormActitvity::class.java)
//                intent.putExtra("EditData", beneficiary)
//                beneficiaryList1.startActivity(intent)
                val intent = Intent(beneficiaryList1, FormComposeActivity::class.java)
                intent.putExtra("EditData", beneficiary)
                beneficiaryList1.startActivity(intent)
            }
            if (beneficiary.isExported == 0) {
                binding.btnUploadData.visibility = View.VISIBLE
                binding.deleteRecord.visibility = View.VISIBLE  // Show delete button
                binding.btnEditData.visibility = View.VISIBLE
            }
            else {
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

            // ── SHG Member chip ──────────────────────────────────────
            styleStatusChip(
                beneficiaryList1, binding.tvShgdata, "SHG",
                beneficiary.SHGMember == 1
            )

            Coroutines.main {
                val counts = repository.getFinalStatus(beneficiary)

                // ── Credit Profile ────────────────────────────────────
                styleStatusChip(
                    beneficiaryList1, binding.tvCreditProfile, "Credit",
                    counts.creditCount > 0
                )

                // ── Energy Data ───────────────────────────────────────
                styleStatusChip(
                    beneficiaryList1, binding.tvEnergyData, "Energy",
                    counts.energyCount > 0
                )

                // ── Solar Data ────────────────────────────────────────
                styleStatusChip(
                    beneficiaryList1, binding.tvSolarData, "Install data",
                    counts.installCount > 0
                )

                // ── Solar Image ───────────────────────────────────────
                styleStatusChip(
                    beneficiaryList1, binding.tvSolarDataImage, "Install image",
                    counts.installImageCount > 0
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