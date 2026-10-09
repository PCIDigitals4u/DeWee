package com.pci.dewee.ui.login

data class ImageUploadResponse(
    val Table: List<UploadStatus> = emptyList()
)

data class UploadStatus(
    val statuscode: String? = null,
    val msg: String? = null,
    val ID: String? = null,
    val BFYuuid: String? = null,
    val EnterpriseImgPath: String? = null,
    val IsImageLead: Int? = null
)

/**
 * Image tabhi uploaded maani jayegi jab statuscode "200" ho AUR server ne image ka path diya ho.
 * Return: server par saved image ka path, ya null agar upload sahi nahi hua.
 */
fun ImageUploadResponse?.uploadedPath(): String? {
    val row = this?.Table?.firstOrNull() ?: return null
    if (row.statuscode != "200") return null
    return row.EnterpriseImgPath?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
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