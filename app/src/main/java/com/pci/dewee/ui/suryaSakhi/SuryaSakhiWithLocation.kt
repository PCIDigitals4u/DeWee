package com.pci.dewee.ui.suryaSakhi

import androidx.room.ColumnInfo
import androidx.room.Embedded
import com.pci.dewee.ui.clf.CLFInfo
import java.io.Serializable

data class SuryaSakhiWithLocation(
    @Embedded val clfInfo: SuryaSakhiRoomEntity,
    @ColumnInfo(name = "DistrictName") val districtName: String,
    @ColumnInfo(name = "BlockName") val blockName: String,
    @ColumnInfo(name = "GPName") val gpname: String
): Serializable