package com.pci.dewee.ui.solar

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "solar_data", indices = [Index(value = ["uuid"], unique = true)])
data class AddSolarDataSaveRoom(
    val StateId: Int? = null,
    val BlockId: Int?,
    val CreatedBy: String?,             // Nullable in case it's not provided
    val DistrictId: Int?,
    val Iflinked: String?,
    val IsMobile: Boolean?,            // Could be nullable
    val Latitude: Double?,
    val Location: String?,
    val Longitude: Double?,
    val NameofEnterprise: String?,
    val NameofOwner: String?,
    val Other_TypeofEnterprise: String?, // NULL in your sample
    val PrimaryMobileNo: String?,
    val SiteAddress: String?,
    val SolarShopEnterprisebase64: String?, // NULL in your sample; adjust if using base64 instead of path
    val SynDate: String?,              // Might be missing or null
    val TypeofEnterprise: Int?,
    val Version: String?,              // Might not be included
    var isExported: Int,           // Default to 0 if not in JSON
    @PrimaryKey
    val uuid: String
)