package com.pci.dewee_bihar.ui.login

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "EnterpriseCategoryEntity")
data class EnterpriseCategoryEntity(

    @PrimaryKey
    val EnterpriseCategoryId: Int,
    val EnterpriseCategoryHindi: String?,
    val EnterpriseCategoryEng: String?
) : Serializable {
    override fun toString(): String {
        // Hindi text actually coming in Eng field
        return EnterpriseCategoryEng.toString()
    }
}
