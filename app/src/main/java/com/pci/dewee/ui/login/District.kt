package com.pci.dewee.ui.login

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity
data class District(
    val DistrictId_pk: Int,
    val DistrictName: String
) : Serializable {
    @PrimaryKey(autoGenerate = true)
    var marterListidDis: Int = 0

    override fun toString(): String {
        return DistrictName
    }
}