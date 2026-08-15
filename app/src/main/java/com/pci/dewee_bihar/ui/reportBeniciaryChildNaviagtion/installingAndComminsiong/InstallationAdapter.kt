package com.pci.dewee_bihar.ui.reportBeniciaryChildNaviagtion.installingAndComminsiong

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.pci.dewee_bihar.R
import com.pci.dewee_bihar.ui.beneficiaryMoreInfo.installingAndCommisiong.InstalltionEntity
import com.pci.dewee_bihar.ui.data.repositry.Repository
import com.pci.dewee_bihar.utill.Coroutines

class InstallationAdapter(
    private var list: List<InstalltionEntity>,private var repository: Repository
) : RecyclerView.Adapter<InstallationAdapter.InstallationVH>() {

    inner class InstallationVH(view: View) : RecyclerView.ViewHolder(view) {
        val vendorName: TextView = view.findViewById(R.id.tvVendorName)
        val beneficiaryID: TextView = view.findViewById(R.id.tvBeneficiaryID)
        val installationDate: TextView = view.findViewById(R.id.tvInstallationDate)
        val commissioningDate: TextView = view.findViewById(R.id.tvCommissioningDate)
        val trainingDate: TextView = view.findViewById(R.id.tvTrainingDate)

        val womenCount: TextView = view.findViewById(R.id.tvWomenCount)
        val nameWomen: TextView = view.findViewById(R.id.tvNameWomen)
        val ghgEmission: TextView = view.findViewById(R.id.tvGhgEmission)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): InstallationVH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_installation_report, parent, false)
        return InstallationVH(v)
    }

    override fun onBindViewHolder(holder: InstallationVH, position: Int) {
        val item = list[position]

        holder.vendorName.text = item.vendorName ?: "N/A"
//        holder.beneficiaryID.text = "Beneficiary ID: ${item.beneficiaryID}"
        holder.installationDate.text = "Installation Date: ${item.installationDate}"

        holder.commissioningDate.text = "Commissioning: ${item.commissioningDate ?: "--"}"
        holder.trainingDate.text = "Training: ${item.trainingDate ?: "--"}"
        holder.womenCount.text = "Women Entrepreneurs: ${item.womenCount ?: "0"}"
        holder.nameWomen.text = "Names: ${item.NameofWomenEntrepreneurs ?: "--"}"
        holder.ghgEmission.text = "GHG Emission: ${item.ghgEmission ?: "--"}"
        Coroutines.main {
            val name = repository.getBenefisheryNameById(item.beneficiaryID)
            holder.beneficiaryID.text = "Name Of Enterprise: $name"
        }
    }

    override fun getItemCount() = list.size

    fun updateData(newList: List<InstalltionEntity>) {
        list = newList
        notifyDataSetChanged()
    }
}
