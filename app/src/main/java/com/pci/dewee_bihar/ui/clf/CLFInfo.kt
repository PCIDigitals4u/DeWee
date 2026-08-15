package com.pci.dewee_bihar.ui.clf

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "clf_info",indices = [Index(value = ["uuid"], unique = true)])
data class CLFInfo(
    val StateId: Int? = null,
    val CLF_Id: Int?,
    val DistrictId: Int,
    val BlockId: Int,
    val NameofCLF: String?,
    val CLFAddress: String?,
    val FirstMeetingDate: String?,
    val SecondMeetingDate: String?,
    val NameofBMM: String?,
    val BMMContactNo: String?,
    val Latitude: String?,
    val Longitude: String,
    val Location: String,
    val SynDate: String?,
    val Version: String?,
    val NameofBookkeeper: String?,
    val BookKeeperContactNo: String?,
    @PrimaryKey val uuid: String,
    val IsCLF: Int,
    val CreatedBy: String?,
    var isExported: Int

)
