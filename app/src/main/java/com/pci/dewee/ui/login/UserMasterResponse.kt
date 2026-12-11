package com.pci.dewee.ui.login

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

/*
@Entity
data class UserMasterResponse(
    val Id: String,
    val Name: String,
    val UserName: String,
    val Language: String
): Serializable {
    @PrimaryKey(autoGenerate = true)
    var marterListidUser: Int = 0

}*/

@Entity(tableName = "UserMasterResponse")
data class UserMasterResponse(

    val Id: String,
    val UserName: String,
    val Name: String,
    val Language: String,

    val StateId: Int?,
    val DistrictId: Int?,
    val UserRoleId: String?,
    val RoleName: String?,
    val Designation: String?,
    val TypeOfApplication: String?

) : Serializable {

    @PrimaryKey(autoGenerate = true)
    var marterListidUser: Int = 0
}