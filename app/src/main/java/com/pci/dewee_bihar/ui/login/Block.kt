package com.pci.dewee_bihar.ui.login

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(indices = [Index(value = ["BlockId_pk"], unique = true)])data class Block(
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