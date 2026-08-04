package com.pci.dewee.ui.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "solar_service_table")
data class SolarServiceEntity(

    @PrimaryKey
    val TypeofSolarSId: Int,

    val TypeofSolarServicesName: String
)