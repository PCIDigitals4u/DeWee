package com.pci.dewee.ui.refral

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(indices = [Index(value = ["uuid"], unique = true)])
data class AddRefferalSaveModel(
    val StateId: Int? = null,
    val Address: String,
    val BlockId: Int,
    val CreatedBy: String?,
    val DistrictId: Int,
    val IsBeneficiaryProcessed: Boolean,
    val IsMobile: Boolean,
    val NameofOwner: String,
    val PrimaryMobileNo: String,
    val SynDate: String?,
    val TypeofEnterprise: Int,
    val Version: String?,
    val uuid: String,
    var isExported: Int,
    var ReferralId: Int,
    val ReferralDate: String? = null     // <- naya, format "yyyy-MM-dd"
) : Serializable {


    @PrimaryKey(autoGenerate = true)
    var marterListidDisfrfesrgads: Int = 0
}