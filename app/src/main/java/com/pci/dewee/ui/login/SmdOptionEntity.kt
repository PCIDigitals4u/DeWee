package com.pci.dewee.ui.login

import androidx.room.Entity

@Entity(tableName = "SmdOptionEntity", primaryKeys = ["masterKey", "optionId"])
data class SmdOptionEntity(
    val masterKey: String,      // "mstSMDGovtScheme" etc.
    val optionId: Int,
    val optionName: String,
    val sortOrder: Int = 0,     // server ka order bachane ke liye
)