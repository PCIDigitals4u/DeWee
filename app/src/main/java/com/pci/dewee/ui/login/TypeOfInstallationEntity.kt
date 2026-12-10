package com.pci.dewee.ui.login

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "mstTypeOfInstallation")
data class TypeOfInstallationEntity(

    @PrimaryKey
    val TypeOfInstallationId: Int,

    val TypeOfInstallationName: String
)