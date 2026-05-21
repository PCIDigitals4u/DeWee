package com.pci.dewee.ui.login

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity
data class UserMasterResponse(
    val Id: String,
    val Name: String,
    val UserName: String,
    val Language: String
): Serializable {
    @PrimaryKey(autoGenerate = true)
    var marterListidUser: Int = 0

}