package com.pci.dewee_bihar.ui.login

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "installation_details_bihar",
    indices = [Index(value = ["profileUuid"], unique = true)]
)
data class InstallationEntityBihar(
    @PrimaryKey val uuid: String,                 // payload ka "uuid"
    val profileUuid: String,                      // local link
    val applicantId: String,                      // server CustomerId
    val pmSuryaGharApprovedId: String,            // server approval id
    val installationDate: String,                 // yyyy-MM-dd
    val brandName: String,
    val actualInstalledCapacity: Double,
    val totalInstalledCapacity: Double,
    val advancePayment: Double,
    val duesAmount: Double,
    val repaymentDuration: String,
    val emiAmount: Double,
    val installationImagePath: String,            // phone me image ka full path (upload ke time base64 banega)
    val createdBy: String,
    val isVersion: String,
    val sysDate: String,                          // yyyy-MM-dd'T'HH:mm:ss
    val isExported: Int  ,
    val installationId: String? = null// 0 = pending, 1 = uploaded
)