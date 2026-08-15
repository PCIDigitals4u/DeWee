package com.pci.dewee_bihar.ui.login

import com.google.gson.annotations.SerializedName

data class ApiResponse(
    @SerializedName("Message")
    val message: String
)

data class TableResponse(
    @SerializedName("Table")
    val table: List<RetValueResponse>
)

data class RetValueResponse(
    @SerializedName("RetValue")
    val retValue: String
)
