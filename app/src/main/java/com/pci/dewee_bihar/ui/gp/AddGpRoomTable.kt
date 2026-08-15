package com.pci.dewee_bihar.ui.gp

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
@Entity(tableName = "AddGpTable",indices = [Index(value = ["uuid"], unique = true)])
data class AddGpRoomTable(
    val StateId: Int?,
    val BlockId_fk: Int,
    val CreatedBy: String,
    val DistrictId_fk: Int,
    val GPName: String,
    val Version: String,
    val isExported:Int,
    @PrimaryKey val uuid: String,
)