package com.pci.dewee.ui.solar

import android.app.AlertDialog
import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.RecyclerView
import com.pci.dewee.R
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.ui.refral.ReffralListActivity
import com.pci.dewee.utill.Coroutines
import com.pci.dewee.utill.maskMobileNumber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SolarDataAdapter(
    private val activity: SolarListActivity,
    private val repository: Repository,
    private var solarDataList: List<AddSolarDataSaveRoom>,
    private val onUploadClick: (AddSolarDataSaveRoom) -> Unit
) : RecyclerView.Adapter<SolarDataAdapter.SolarDataViewHolder>() {

    private var originalList: List<AddSolarDataSaveRoom> = solarDataList

    inner class SolarDataViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvEnterpriseName: TextView = view.findViewById(R.id.tvEnterpriseName)
        val tvOwnerName: TextView = view.findViewById(R.id.tvOwnerName)
        val tvMobileNo: TextView = view.findViewById(R.id.tvMobileNo)
        val tvLocation: TextView = view.findViewById(R.id.tvLocation)
        val btnUpload: Button = view.findViewById(R.id.btnUpload)
        val deleteRecord: ImageButton = view.findViewById(R.id.deleteRecord)
        val tvSyncedStatus: TextView = view.findViewById(R.id.tvSyncedStatus)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SolarDataViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.solar_list_item, parent, false)
        return SolarDataViewHolder(view)
    }

    override fun onBindViewHolder(holder: SolarDataViewHolder, position: Int) {
        val item = solarDataList[position]
        holder.tvEnterpriseName.text = item.NameofEnterprise
        holder.tvOwnerName.text = item.NameofOwner
        holder.tvMobileNo.text = maskMobileNumber(item.PrimaryMobileNo)
        holder.tvLocation.text = item.Location

        if (item.isExported == 1) {
            holder.btnUpload.visibility = View.GONE
            holder.deleteRecord.visibility = View.GONE
            holder.tvSyncedStatus.text = "Data Synced: YES"
        } else {
            holder.btnUpload.visibility = View.VISIBLE
            holder.deleteRecord.visibility = View.VISIBLE
            holder.tvSyncedStatus.text = "Data Synced: No"
            holder.btnUpload.setOnClickListener {
                val confirmationDialog = AlertDialog.Builder(activity)
                    .setTitle("Confirm Upload")
                    .setMessage("Once uploaded, you won't be able to change this record. Do you want to continue?")
                    .setPositiveButton("Yes") { dialog, _ ->
                        dialog.dismiss()
                        onUploadClick(item) // Send data back to activity to upload
                    }
                    .setNegativeButton("Cancel") { dialog, _ ->
                        dialog.dismiss()
                    }
                    .create()

                confirmationDialog.setCancelable(false)
                confirmationDialog.setCanceledOnTouchOutside(false)
                confirmationDialog.show()

            }
        }

        holder.deleteRecord.setOnClickListener {
            Coroutines.main {
                if (item.isExported == 0) {
                    repository.deleteSolarByUUID(item.uuid)

                    Toast.makeText(
                        activity,
                        "Record deleted successfully!",
                        Toast.LENGTH_SHORT
                    ).show()
                    activity.finish()
                    activity.startActivity(
                        Intent(
                            activity,
                            SolarListActivity::class.java
                        )
                    )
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

    }

    override fun getItemCount(): Int {
        return solarDataList.size
    }

    fun filter(query: String) {
        solarDataList = if (query.isEmpty()) {
            originalList
        } else {
            originalList.filter {
                it.NameofOwner!!.contains(query, ignoreCase = true) ||
                        it.NameofEnterprise!!.contains(query, ignoreCase = true) ||
                        it.PrimaryMobileNo!!.contains(query)
            }
        }
        notifyDataSetChanged()
    }

    fun updateList(newList: List<AddSolarDataSaveRoom>) {
        originalList = newList
        solarDataList = newList
        notifyDataSetChanged()
    }
}
