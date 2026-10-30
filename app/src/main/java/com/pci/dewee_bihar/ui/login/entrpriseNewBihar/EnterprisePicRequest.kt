package com.pci.dewee_bihar.ui.login.entrpriseNewBihar

data class EnterprisePicRequest(
    val uuid: String,
    val BeneficiaryId_pk: String,
    val Base64: String,              // "data:image/jpeg;base64,...."
    val FilePathExtension: String    // ".jpg"
)

data class EnterprisePicResponse(
    val Success: Boolean? = null,
    val StatusCode: Int? = null,
    val Message: String? = null,
    val BeneficiaryId: String? = null,
    val uuid: String? = null,
    val EnterprisePhotoPath: String? = null,
    val FilePathExtension: String? = null
)