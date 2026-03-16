package com.pci.dewee.ui.suryaSakhi

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Index
import java.io.Serializable
import java.util.UUID

@Entity(
    tableName = "SuryaSakhiRoomEntity",
    indices = [
        Index(
            value = ["DistrictId", "BlockId", "GPId", "PhoneNumber","uuid"],
            unique = true)])
data class SuryaSakhiRoomEntity(
    val StateId: Int? = null,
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
    val uuid: String,
    val CreatedBy: String,
    val IsExported: Int,
    val ID: Int,
    val IsDeployed: Boolean,          // true/false
    val DeployedDate: String?,        // Date as String (nullable if not deployed)
    val UpdatedBy: String?
): Serializable
