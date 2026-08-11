package com.pci.dewee_bihar.ui.login

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(indices = [Index(value = ["GPId_pk"], unique = true)])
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