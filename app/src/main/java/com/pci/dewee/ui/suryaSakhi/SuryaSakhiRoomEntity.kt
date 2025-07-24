package com.pci.dewee.ui.suryaSakhi

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Index
import java.util.UUID

@Entity(
    tableName = "SuryaSakhiRoomEntity",
    indices = [
        Index(
            value = ["DistrictId", "BlockId", "GPId", "PhoneNumber"],
            unique = true
        )
    ]
)
data class SuryaSakhiRoomEntity(
    val DistrictId: String,
    val BlockId: String,
    val GPId: String,
    val Name: String,
    val PhoneNumber: String,
    val IsMobile: String?,
    val Version: String,
    val SynDate: String,
    val IsActive: String,
    @PrimaryKey
    val uuid: String = UUID.randomUUID().toString(),
    val CreatedBy: String,
    val IsExported: Int,
)
