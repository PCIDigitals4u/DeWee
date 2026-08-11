package com.pci.dewee_bihar.ui.reportBeniciaryChildNaviagtion.creditProfileReport

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.pci.dewee_bihar.R
import com.pci.dewee_bihar.ui.beneficiaryMoreInfo.creditProfile.CreditProfileEntity
import com.pci.dewee_bihar.ui.data.repositry.Repository
import com.pci.dewee_bihar.utill.Coroutines

class CrditProfileLoanAdapter(
    private var list: List<CreditProfileEntity>,private var repository: Repository
) : RecyclerView.Adapter<CrditProfileLoanAdapter.LoanVH>() {

    inner class LoanVH(view: View) : RecyclerView.ViewHolder(view) {
        val beneficiaryId: TextView = view.findViewById(R.id.tvBeneficiaryId)
        val loanAmount: TextView = view.findViewById(R.id.tvLoanAmount)
        val purchaseMode: TextView = view.findViewById(R.id.tvPurchaseMode)
        val loanSource: TextView = view.findViewById(R.id.tvLoanSource)
        val activeLoan: TextView = view.findViewById(R.id.tvActiveLoan)
        val emi: TextView = view.findViewById(R.id.tvEmi)
        val initiationDate: TextView = view.findViewById(R.id.tvInitiationDate)
        val loanOutcome: TextView = view.findViewById(R.id.tvLoanOutcome)
//        val shgMember: TextView = view.findViewById(R.id.tvShgMember)
        val supportNeeded: TextView = view.findViewById(R.id.tvSupportNeeded)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LoanVH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_credit_profile_report, parent, false)
        return LoanVH(v)
    }

    override fun onBindViewHolder(holder: LoanVH, position: Int) {
        val item = list[position]
        Coroutines.main {
            val name = repository.getBenefisheryNameById(item.beneficiaryId)
            holder.beneficiaryId.text = "Name Of Enterprise: $name"
        }
//        holder.beneficiaryId.text = "Beneficiary ID: ${item.beneficiaryId}"
        holder.loanAmount.text = "Loan Amount: ₹${item.loanAmount}"

        holder.purchaseMode.text = "Purchase Mode: ${item.purchaseMode}" +
                if (!item.purchaseModeOther.isNullOrBlank()) " (${item.purchaseModeOther})" else ""

        holder.loanSource.text = "Loan Source: ${item.loanSource ?: "N/A"}" +
                if (!item.loanSourceOther.isNullOrBlank()) " (${item.loanSourceOther})" else ""

        holder.activeLoan.text = "Active Loan: ${item.activeLoan}"
        holder.emi.text = "EMI: ${item.emiAmount ?: "--"} for ${item.emiDuration ?: "--"}"
        holder.initiationDate.text = "Initiation: ${item.initiationDate}"
        holder.loanOutcome.text = "Outcome: ${item.loanOutcome}"
//        holder.shgMember.text = "SHG Member: ${item.AreYouAMemberofSHG ?: "--"}"
        holder.supportNeeded.text = "Need Support: ${item.needSupport}"
    }

    override fun getItemCount() = list.size

    fun updateData(newList: List<CreditProfileEntity>) {
        list = newList
        notifyDataSetChanged()
    }
}
