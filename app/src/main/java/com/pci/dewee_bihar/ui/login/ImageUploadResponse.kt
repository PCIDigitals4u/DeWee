package com.pci.dewee_bihar.ui.login

import com.google.gson.annotations.SerializedName

data class ImageUploadResponse(
    val Table: List<UploadStatus> = emptyList()
)

data class UploadStatus(
    val statuscode: String? = null,
    val msg: String? = null,
    val ID: String? = null,
    val BFYuuid: String? = null,

    // Lead image response
    val EnterpriseImgPath: String? = null,
    val IsImageLead: Int? = null,

    // Installation & Commissioning image response
    @SerializedName("EnterpriseImgPathInstalled")
    val EnterpriseImgPathInstalled: String? = null,
    @SerializedName("IsImageInstalled")
    val IsImageInstalled: Int? = null
)

/**
 * Image tabhi uploaded maani jayegi jab statuscode "200" ho AUR server ne image ka path diya ho.
 * Installation response me EnterpriseImgPathInstalled aata hai,
 * Lead response me EnterpriseImgPath. Dono me se jo mile wo use hoga.
 * Return: server par saved image ka path, ya null agar upload sahi nahi hua.
 */
fun ImageUploadResponse?.uploadedPath(): String? {
    val row = this?.Table?.firstOrNull() ?: return null
    if (row.statuscode != "200") return null

    // Optional: agar pakka ho ki IsImageInstalled == 1 hi success hai, to ye line uncomment karo
    // if (row.IsImageInstalled != null && row.IsImageInstalled != 1) return null

    val path = row.EnterpriseImgPathInstalled ?: row.EnterpriseImgPath
    return path?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
}

/** Popup me dikhane ke liye fail hone ki wajah. */
fun ImageUploadResponse?.failureReason(): String {
    val row = this?.Table?.firstOrNull() ?: return "Server did not send any response."
    return when {
        row.statuscode != "200" ->
            row.msg?.takeIf { it.isNotBlank() } ?: "Server error (code ${row.statuscode ?: "unknown"})."
        else -> "Server did not save the image (image path is empty)."
    }
}