package com.pci.dewee.ui.suryaSakhi

import androidx.room.ColumnInfo
import androidx.room.Embedded
import com.pci.dewee.ui.clf.CLFInfo

data class SuryaSakhiWithLocation(
    @Embedded val clfInfo: SuryaSakhiRoomEntity,
    @ColumnInfo(name = "DistrictName") val districtName: String,
    @ColumnInfo(name = "BlockName") val blockName: String,
    @ColumnInfo(name = "GPName") val gpname: String
)