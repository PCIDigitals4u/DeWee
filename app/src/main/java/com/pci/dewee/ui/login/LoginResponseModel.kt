package com.pci.dewee.ui.login

import com.pci.dewee.ui.beneficiaryMoreInfo.creditProfile.CreditProfileResponse
import com.pci.dewee.ui.beneficiaryMoreInfo.creditProfile.LoanSourceRoomCredit
import com.pci.dewee.ui.beneficiaryMoreInfo.energyRequirenment.EnergyRequirementResponse
import com.pci.dewee.ui.beneficiaryMoreInfo.installingAndCommisiong.InstallationCommissionResponse
import com.pci.dewee.ui.clf.CLFInfo
import com.pci.dewee.ui.data.TypeOfEnterPrise
import com.pci.dewee.ui.data.db.SolarServiceEntity
import com.pci.dewee.ui.refral.AddRefferalSaveModel
import com.pci.dewee.ui.solar.AddSolarDataSaveRoom
import com.pci.dewee.ui.suryaSakhi.SuryaSakhiRoomEntity

data class LoginResponseModel(
    val Block: List<Block>?=null,
    val District: List<District>?=null,
    val GP: List<GP>?=null,
    val State: List<State>?=null,
    val User: List<UserMasterResponse>?=null,
    val BFYD: List<TblBeneficiary>?=null,
    val TYPEEnterprise: List<TypeOfEnterPrise>?=null,
    val CLFMeeting: List<CLFInfo>?=null,
    val SolarShop: List<AddSolarDataSaveRoom>?=null,
    val Referral: List<AddRefferalSaveModel>?=null,
    val CreditProfile: List<CreditProfileResponse>?=null,
    val EnergyRequirement: List<EnergyRequirementResponse>?=null,
    val InstallationCommission: List<InstallationCommissionResponse>?=null,
    val SuryaSakhi: List<SuryaSakhiRoomEntity>?=null,
    val LoanSource: List<LoanSourceRoomCredit>?=null,
    val EducationalAttainment: List<EducationalAttainmentEntity>?=null,
    val mstEnterpriseCategory: List<EnterpriseCategoryEntity>?=null,
    val mstTypeofSolarServices: List<SolarServiceEntity>?=null,
    val mstTypeOfInstallation: List<TypeOfInstallationEntity>?=null,
    val Message: String? = null,
)