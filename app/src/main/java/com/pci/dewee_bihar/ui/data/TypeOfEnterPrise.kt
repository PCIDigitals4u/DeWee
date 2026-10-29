package com.pci.dewee_bihar.ui.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity
data class TypeOfEnterPrise(
    val BusinessTypeInEng: String,
    val BusinessType_Id: Int,
    val OrderBy: Int,
    val EnterpriseCategoryId: Int
) : Serializable {
    override fun toString(): String {
        return BusinessTypeInEng
    }

    @PrimaryKey(autoGenerate = true)
    var marterListidPrim: Int = 0
}