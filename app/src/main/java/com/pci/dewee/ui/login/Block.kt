package com.pci.dewee.ui.login

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity
data class Block(
    val BlockId_pk: Int,
    val BlockName: String,
    val DistrictId_fk: Int
) : Serializable {
    @PrimaryKey(autoGenerate = true)
    var marterListId: Int = 0
    override fun toString(): String {
        return BlockName
    }
}