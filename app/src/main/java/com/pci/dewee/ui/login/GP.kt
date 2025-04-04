package com.pci.dewee.ui.login

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity
data class GP(
    val BlockId_fk: Int,
    val DistrictId_fk: Int,
    val GPId_pk: Int,
    val GPName: String
) : Serializable {
    @PrimaryKey(autoGenerate = true)
    var marterListidGP: Int = 0

    override fun toString(): String {
        return GPName
    }
}