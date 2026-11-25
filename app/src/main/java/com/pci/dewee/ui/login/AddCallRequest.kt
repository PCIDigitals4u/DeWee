package com.pci.dewee.ui.login

/** Input: APIServiceToken/PostDataAddCall */
data class AddCallRequest(
    val BFYId_fk: String,
    val Remarks: String,
    val CallingDate: String,   // yyyy-MM-dd
    val CreatedBy: String,
    val CreatedOn: String,     // yyyy-MM-dd
    val Version: String,
    val IsActive: String = "1",
    val uuid: String
)

/** Output */
data class AddCallResponse(
    val success: Boolean = false,
    val message: String? = null,
    val CallingId: Int? = null,
    val BFYId: String? = null,
    val Remarks: String? = null,
    val CreatedOn: String? = null
)
data class CallRemark(
    val callingId: Int? = null,
    val remarks: String = "",
    val createdOn: String = ""
)