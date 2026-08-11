package com.pci.dewee_bihar.ui.beneficiaryMoreInfo.energyRequirenment

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(indices = [Index(value = ["beneficiaryID"], unique = true)])
data class EnergyRequirnmentRoom(
    @PrimaryKey var uuid: String,
    val technicalLoad: String,
    val assessmentBy: String, // Comma-separated
    val capacityProposed: String,
    val proposedBy: String,
    val capacityInstalled: String,
    val recordDate: String,
    val isExported: Int,
    val beneficiaryID:String,
    val TechnicalAssessment_Other:String,
)