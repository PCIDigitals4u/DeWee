package com.pci.dewee_bihar.ui.beneficiaryMoreInfo.energyRequirenment

data class EnergyRequirementResponse(
    val ID: Int,
    val BeneficiaryId: String,
    val LoadEnterprisekW: String?, // assuming it can be null
    val InstallationProposed: Int,
    val TechnicalAssessment: String?, // comma-separated ID list like "1,2"
    val TechnicalAssessment_Other: String?,
    val CapacityInstallation: String?,
    val SolarPVInstalledkW: String?,
    val IsActive: Boolean,
    val Version: String?,
    val uuid: String,
    val SynDate: String,
    val IsMobile: Boolean,
    val CreatedBy: String?,
    val CreatedOn: String?,
    val UpdatedBy: String?,
    val UpdatedOn: String?,
    val Latitude: String?,
    val Longitude: String?,
    val Location: String?,
    val LoginName: String?
)
