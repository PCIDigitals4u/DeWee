package com.pci.dewee_bihar.ui.login

import com.pci.dewee_bihar.ui.beneficiaryMoreInfo.creditProfile.CreditProfileResponse
import com.pci.dewee_bihar.ui.beneficiaryMoreInfo.creditProfile.LoanSourceRoomCredit
import com.pci.dewee_bihar.ui.beneficiaryMoreInfo.energyRequirenment.EnergyRequirementResponse
import com.pci.dewee_bihar.ui.beneficiaryMoreInfo.installingAndCommisiong.InstallationCommissionResponse
import com.pci.dewee_bihar.ui.clf.CLFInfo
import com.pci.dewee_bihar.ui.data.TypeOfEnterPrise
import com.pci.dewee_bihar.ui.data.db.CustomerProfileEntity
import com.pci.dewee_bihar.ui.data.db.SolarServiceEntity
import com.pci.dewee_bihar.ui.login.entrpriseNewBihar.TblBeneficiaryNewBihar
import com.pci.dewee_bihar.ui.refral.AddRefferalSaveModel
import com.pci.dewee_bihar.ui.solar.AddSolarDataSaveRoom
import com.pci.dewee_bihar.ui.suryaSakhi.SuryaSakhiRoomEntity

data class LoginResponseModel(
    val Block: List<Block>?=null,
    val District: List<District>?=null,
    val GP: List<GP>?=null,
    val State: List<State>?=null,
    val User: List<UserMasterResponse>?=null,
    val BFYD: List<TblBeneficiaryNewBihar>?=null,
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
    val CustomerProfile: List<CustomerProfileResponse>?=null,
    val PMSuryaGhar: List<PMSuryaGharResponse>?=null,
    val InstallationCapacityBR: List<InstallationCapacityBRResponse>? = null,
    val Message: String? = null,
)