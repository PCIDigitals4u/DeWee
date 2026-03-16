package com.pci.dewee.ui.clf

import androidx.room.ColumnInfo
import androidx.room.Embedded

data class CLFWithLocation(
    @Embedded val clfInfo: CLFInfo,
//    @ColumnInfo(name = "DistrictName") val districtName: String,
//    @ColumnInfo(name = "BlockName") val blockName: String
)