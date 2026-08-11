package com.pci.dewee_bihar.ui.gp

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.pci.dewee_bihar.R
import com.pci.dewee_bihar.ui.login.GP

class PanchayatAdapter(
    private val list: List<GP>
) : RecyclerView.Adapter<PanchayatAdapter.PanchayatViewHolder>() {

    inner class PanchayatViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvGpName = itemView.findViewById<TextView>(R.id.tvGpName)
        val tvGpId = itemView.findViewById<TextView>(R.id.tvGpId)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PanchayatViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_panchayat, parent, false)
        return PanchayatViewHolder(view)
    }

    override fun onBindViewHolder(holder: PanchayatViewHolder, position: Int) {
        val item = list[position]
        holder.tvGpName.text = "GP Name: ${item.GPName}"
        holder.tvGpId.text = "GP ID: ${item.GPId_pk}"
    }

    override fun getItemCount(): Int = list.size
}
