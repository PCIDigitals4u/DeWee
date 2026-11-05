package com.pci.dewee.ui.login

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room Entity for storing beneficiary field information
 * This stores the API response data locally for offline access
 */
@Entity(tableName = "beneficiary_fields")
data class BeneficiaryFieldEntity(
    @PrimaryKey
    val fieldName: String, // e.g., "StateId", "DistrictId"

    val englishLabel: String = "",
    val hindiLabel: String = "",
    val odishaLabel: String = "",
    val karnatakLabel: String = "",
    val marathiLabel : String = "",


)