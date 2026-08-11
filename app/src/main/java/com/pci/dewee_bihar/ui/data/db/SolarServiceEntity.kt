package com.pci.dewee_bihar.ui.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "solar_service_table")
data class SolarServiceEntity(

    @PrimaryKey
    val TypeofSolarSId: Int,

    val TypeofSolarServicesName: String
)