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


    val mstSMDBaselineQuestion: List<SmdQuestion>? = null,
    val mstSMDBaselineSection: List<SmdSection>? = null,
    val mstSMDAspirationalDistrict: List<SmdOption>? = null,
    val mstSMDAcceptableInterestRate: List<SmdOption>? = null,
    val mstSMDAwarenessAnswer: List<SmdOption>? = null,
    val mstSMDBusinessExpansion: List<SmdOption>? = null,
    val mstSMDCashShortfall: List<SmdOption>? = null,
    val mstSMDCashShortfallAction: List<SmdOption>? = null,
    val mstSMDCommunity: List<SmdOption>? = null,
    val mstSMDCreditSupport: List<SmdOption>? = null,
    val mstSMDCurrentLoanSource: List<SmdOption>? = null,
    val mstSMDCustomerAcquisition: List<SmdOption>? = null,
    val mstSMDEducation: List<SmdOption>? = null,
    val mstSMDEmiFrequency: List<SmdOption>? = null,
    val mstSMDEmiPaymentStatus: List<SmdOption>? = null,
    val mstSMDExpansionBarrier: List<SmdOption>? = null,
    val mstSMDFinanceSource: List<SmdOption>? = null,
    val mstSMDFinancialProduct: List<SmdOption>? = null,
    val mstSMDGovtScheme: List<SmdOption>? = null,
    val mstSMDIncomeDecision: List<SmdOption>? = null,
    val mstSMDInterestRateKnown: List<SmdOption>? = null,
    val mstSMDLoanDecisionFactor: List<SmdOption>? = null,
    val mstSMDLoanPurpose: List<SmdOption>? = null,
    val mstSMDLoanSecurity: List<SmdOption>? = null,
    val mstSMDMoratoriumPeriod: List<SmdOption>? = null,
    val mstBothIdentification: List<SmdOption>? = null,
    val mstSMDPanAadhaarStatus: List<SmdOption>? = null,
    val mstSMDPlannedExpense: List<SmdOption>? = null,
    val mstSMDPreferredLoanSource: List<SmdOption>? = null,
    val mstSMDPreferredLoanTenure: List<SmdOption>? = null,
    val mstSMDRejectionReason: List<SmdOption>? = null,
    val mstSMDSeen: List<SmdOption>? = null,
    val mstSMDTaxReturnStatus: List<SmdOption>? = null,
    val mstSMDTransactionMode: List<SmdOption>? = null,
    val mstSMDTypeOfInstallation: List<SmdOption>? = null,
    val mstSMDUdyamBarrier: List<SmdOption>? = null,
    val mstSMDUdyamIntent: List<SmdOption>? = null,
    val mstSMDYesNotWare: List<SmdOption>? = null,
    val LeadSMD: List<com.google.gson.JsonObject>? = null,

    val Message: String? = null,
)