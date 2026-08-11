package com.pci.dewee_bihar.ui.login

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "EducationalAttainment")
data class EducationalAttainmentEntity(

    @PrimaryKey
    val EducationalAttainmentId: Int,
    val EducationalAttainmentHindi: String?,
    val EducationalAttainmentEng: String?
) : Serializable {
    override fun toString(): String {
        // Hindi text actually coming in Eng field
        return EducationalAttainmentEng.toString()
    }
}
