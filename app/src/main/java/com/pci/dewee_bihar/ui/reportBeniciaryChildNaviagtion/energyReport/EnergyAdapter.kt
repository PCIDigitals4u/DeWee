package com.pci.dewee_bihar.ui.reportBeniciaryChildNaviagtion.energyReport

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.pci.dewee_bihar.R
import com.pci.dewee_bihar.ui.beneficiaryMoreInfo.energyRequirenment.EnergyRequirnmentRoom
import com.pci.dewee_bihar.ui.data.repositry.Repository
import com.pci.dewee_bihar.utill.Coroutines

class EnergyAdapter(private var items: List<EnergyRequirnmentRoom>,private var repository: Repository) :
    RecyclerView.Adapter<EnergyAdapter.EnergyViewHolder>() {

    inner class EnergyViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvTechnicalLoad: TextView = itemView.findViewById(R.id.tvTechnicalLoad)
        val tvTechnicalLoadowner: TextView = itemView.findViewById(R.id.tvTechnicalLoadowner)
        val tvAssessmentBy: TextView = itemView.findViewById(R.id.tvAssessmentBy)
        val tvCapacityProposed: TextView = itemView.findViewById(R.id.tvCapacityProposed)
        val tvCapacityInstalled: TextView = itemView.findViewById(R.id.tvCapacityInstalled)
        val tvRecordDate: TextView = itemView.findViewById(R.id.tvRecordDate)
        val tvOther: TextView = itemView.findViewById(R.id.tvOther)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EnergyViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_energy_report, parent, false)
        return EnergyViewHolder(view)
    }

    override fun onBindViewHolder(holder: EnergyViewHolder, position: Int) {
        val item = items[position]
        Coroutines.main {
            val name = repository.getBenefisheryNameById(item.beneficiaryID)
            holder.tvTechnicalLoadowner.text = "Name Of Enterprise: $name"
        }
        holder.tvTechnicalLoad.text = "Technical Load: ${item.technicalLoad}"
        holder.tvAssessmentBy.text = "Assessment By: ${item.assessmentBy}"
        holder.tvCapacityProposed.text = "Capacity Proposed: ${item.capacityProposed} (${item.proposedBy})"
        holder.tvCapacityInstalled.text = "Capacity Installed: ${item.capacityInstalled}"
        holder.tvRecordDate.text = "Record Date: ${item.recordDate}"
        holder.tvOther.text = if (item.TechnicalAssessment_Other.isNotEmpty())
            "Other: ${item.TechnicalAssessment_Other}" else ""
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newItems: List<EnergyRequirnmentRoom>) {
        items = newItems
        notifyDataSetChanged()
    }
}
