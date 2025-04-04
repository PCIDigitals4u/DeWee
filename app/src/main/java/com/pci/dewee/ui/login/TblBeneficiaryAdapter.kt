package com.pci.dewee.ui.login

import android.app.ProgressDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Environment
import android.util.Base64
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.RecyclerView
import com.google.gson.Gson
import com.pci.dewee.R
import com.pci.dewee.databinding.ItemBeneficiaryBinding
import com.pci.dewee.ui.data.network.RetrofitClient
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.utill.Coroutines
import com.pci.dewee.utill.NetworkUtils
import com.pixplicity.easyprefs.library.Prefs
import id.zelory.compressor.Compressor
import id.zelory.compressor.constraint.quality
import id.zelory.compressor.constraint.size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TblBeneficiaryAdapter(
    private val repository: Repository,
    private val beneficiaryList1: TblBeneficiaryActivity,
    private val beneficiaryList: List<TblBeneficiary>,
    private val onItemClick: (TblBeneficiary) -> Unit
) : RecyclerView.Adapter<TblBeneficiaryAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemBeneficiaryBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(beneficiary: TblBeneficiary) {
            binding.tvEnterpriseName.text = beneficiary.NameofEnterprise
            binding.tvOwnerName.text = "Owner: ${beneficiary.NameofEnterpriseOwner}"
            binding.tvMobile.text = "Mobile: ${beneficiary.PrimaryMobileNo}"
            binding.tvLocation.text = "Location: ${beneficiary.Location}"
            binding.tventrydate.text = "Entry Date: ${beneficiary.CreatedOn}"
            binding.root.setOnClickListener { onItemClick(beneficiary) }
            binding.isExported.text =
                if (beneficiary.isExported == 1) "Exported: Yes" else "Exported: No"
            binding.uploadData.setOnClickListener {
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

                            val dataResponse = withContext(Dispatchers.IO) {
                                RetrofitClient.instance.uploadBeneficiaryData(
                                    Prefs.getString("username"),
                                    Prefs.getString("password"),
                                    getVersionReturn(),
                                    jsonData
                                ).execute()
                            }

                            if (dataResponse.isSuccessful) {
                                val responseBody = dataResponse.body()
                                responseBody?.let {
                                    val tableResponse =
                                        Gson().fromJson(it.message, TableResponse::class.java)
                                    if (tableResponse.table.isNotEmpty() && tableResponse.table[0].retValue == "Success") {

                                        Toast.makeText(
                                            beneficiaryList1,
                                            "Data uploaded successfully!",
                                            Toast.LENGTH_SHORT
                                        ).show()

                                        // Update progress message and upload image
                                        progressDialog.setMessage("Uploading image...")
                                        uploadImage(progressDialog, beneficiary)
                                    } else {
                                        Toast.makeText(
                                            beneficiaryList1,
                                            "Data upload failed!",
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
                            )
                                .show()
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
            if (beneficiary.isExported == 0) {
                binding.uploadData.visibility = View.VISIBLE
                binding.deleteRecord.visibility = View.VISIBLE  // Show delete button
            } else {
                binding.uploadData.visibility = View.GONE
                binding.deleteRecord.visibility = View.GONE  // Hide delete button
            }
            binding.deleteRecord.setOnClickListener {
                beneficiaryList1.lifecycleScope.launch(Dispatchers.IO) {
                    if (beneficiary.isExported == 0) {
                        repository.deleteBeneficiaryByUUID(beneficiary.uuid)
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
                                    TblBeneficiaryActivity::class.java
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

    private fun uploadImage(progressDialog: ProgressDialog, beneficiary: TblBeneficiary) {
        Coroutines.main {
            try {
                if (beneficiary.EnterprisePhotoPath.isEmpty()) {
                    Toast.makeText(beneficiaryList1, "No image available!", Toast.LENGTH_SHORT)
                        .show()
                    progressDialog.dismiss()
                    return@main
                }

                val imageBase64 = fetchImageFromSDCard(beneficiary.EnterprisePhotoPath)
                if (imageBase64.isEmpty()) {
                    Toast.makeText(beneficiaryList1, "Failed to encode image!", Toast.LENGTH_SHORT)
                        .show()
                    progressDialog.dismiss()
                    return@main
                }

                val imageResponse = withContext(Dispatchers.IO) {
                    RetrofitClient.instance.uploadEnterpriseImage(
                        ImageUploadModel(getVersionReturn(), imageBase64, beneficiary.uuid, "png")
                    ).execute()
                }

                if (imageResponse.isSuccessful) {
                    val responseBody = imageResponse.body()
                    if (responseBody != null && responseBody.Table.isNotEmpty() && responseBody.Table[0].statuscode == "200") {
                        withContext(Dispatchers.IO) {
                            repository.updateIsExported(beneficiary.uuid, 1)
                        }
                        Toast.makeText(
                            beneficiaryList1,
                            "Image uploaded successfully!",
                            Toast.LENGTH_SHORT
                        ).show()
                        beneficiaryList1.finish()
                        beneficiaryList1.startActivity(
                            Intent(
                                beneficiaryList1,
                                TblBeneficiaryActivity::class.java
                            )
                        )
                    } else {
                        Toast.makeText(beneficiaryList1, "Image upload failed!", Toast.LENGTH_SHORT)
                            .show()
                    }
                } else {
                    Toast.makeText(beneficiaryList1, "Image upload failed!", Toast.LENGTH_SHORT)
                        .show()
                }
            } catch (e: Exception) {
                Toast.makeText(beneficiaryList1, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                progressDialog.dismiss()
            }
        }
    }

    private fun getVersionReturn(): String {
        return try {
            val pInfo =
                beneficiaryList1.packageManager.getPackageInfo(beneficiaryList1.packageName, 0)
            pInfo.versionName
        } catch (e: PackageManager.NameNotFoundException) {
            e.printStackTrace()
            "Unknown Version"
        }
    }

}
