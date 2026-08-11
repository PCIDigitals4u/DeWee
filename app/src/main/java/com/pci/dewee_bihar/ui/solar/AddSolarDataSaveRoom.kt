package com.pci.dewee_bihar.ui.solar

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "solar_data",
    indices = [Index(value = ["uuid"], unique = true)]
)
data class AddSolarDataSaveRoom(

    val StateId: Int? = null,
    val BlockId: Int?,
    val CreatedBy: String?,
    val DistrictId: Int?,
    val Iflinked: String?,
    val IsMobile: Boolean?,
    val Latitude: Double?,
    val Location: String?,
    val Longitude: Double?,
    val NameofEnterprise: String?,
    val NameofOwner: String?,

    // Existing Fields
    val TypeofEnterprise: Int?,
    val Other_TypeofEnterprise: String?,

    // New Fields
    val TypeOfSolarServices: Int?,
    val OtherTypeOfSolarServices: String?,

    val PrimaryMobileNo: String?,
    val SiteAddress: String?,
    val SolarShopEnterprisebase64: String?,
    val SynDate: String?,
    val Version: String?,
    var isExported: Int,

    @PrimaryKey
    val uuid: String,
)