package com.pci.dewee_bihar.ui.login

import com.google.gson.annotations.SerializedName

data class PMSuryaGharUploadResponse(
    @SerializedName("Success")
    val success: Boolean,

    @SerializedName("StatusCode")
    val statusCode: Int,

    @SerializedName("Message")
    val message: String,

    @SerializedName("PMSuryaGharId")
    val pmSuryaGharId: String?,

    @SerializedName("ApprovalId")
    val approvalId: String?
)