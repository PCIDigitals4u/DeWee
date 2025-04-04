package com.pci.dewee.ui.login

data class ImageUploadResponse(
    val Table: List<UploadStatus>
)

data class UploadStatus(
    val statuscode: String,
    val msg: String?
)
