package com.pci.dewee.ui.login

import com.pci.dewee.ui.beneficiaryMoreInfo.creditProfile.CreditProfileResponse
import com.pci.dewee.ui.beneficiaryMoreInfo.creditProfile.LoanSourceRoomCredit
import com.pci.dewee.ui.beneficiaryMoreInfo.energyRequirenment.EnergyRequirementResponse
import com.pci.dewee.ui.beneficiaryMoreInfo.installingAndCommisiong.InstallationCommissionResponse
import com.pci.dewee.ui.clf.CLFInfo
import com.pci.dewee.ui.data.TypeOfEnterPrise
import com.pci.dewee.ui.refral.AddRefferalSaveModel
import com.pci.dewee.ui.solar.AddSolarDataSaveRoom
import com.pci.dewee.ui.suryaSakhi.SuryaSakhiRoomEntity

data class LoginResponseModel(
    val Block: List<Block>,
    val District: List<District>,
    val GP: List<GP>,
    val State: List<State>,
    val User: List<UserMasterResponse>,
    val BFYD: List<TblBeneficiary>,
    val TYPEEnterprise: List<TypeOfEnterPrise>,
    val CLFMeeting: List<CLFInfo>,
    val SolarShop: List<AddSolarDataSaveRoom>,
    val Referral: List<AddRefferalSaveModel>,
    val CreditProfile: List<CreditProfileResponse>,
    val EnergyRequirement: List<EnergyRequirementResponse>,
    val InstallationCommission: List<InstallationCommissionResponse>,
    val SuryaSakhi: List<SuryaSakhiRoomEntity>,
    val LoanSource: List<LoanSourceRoomCredit>
)