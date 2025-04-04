package com.pci.dewee.ui.login

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(indices = [Index(value = ["uuid"], unique = true)])
data class TblBeneficiary(
    val Age: String,
    val AlternateMobileNo: String,
    val BlockId: Int,
    val CLF: String,
    val CaptureDate: String,
    val CategoryBusinessInstallationId: Int,
    val CreatedBy: String,
    val CreatedOn: String,
    val DGCapacity: String,
    val DGYesAverageDailyHours: String,
    val DOB: String,
    val DistrictId: Int,
    val EnterpriseBusinId_other: String,
    val EnterpriseOwner_Gender: String,
    var EnterprisePhotoPath: String,
    val GPId: Int,
    val Guardian_Gender: String,
    val ISMobile: Int,
    val IsActive: Boolean,
    val IsSamePrimayMobileNo: Boolean,
    val Latitude: String,
    val Location: String,
    val Longitude: String,
    val NameofEnterprise: String,
    val NameofEnterpriseOwner: String,
    val NameofGuardian: String,
    val NameofSHG: String,
    val NameofSHGMember: String,
    val NatureofSpaceId: Int,
    val NatureofSpace_other: String,
    val OtherSourceEnergyMachineId: String,
    val Pincode: Int,
    val PrimaryMobileNo: String,
    val Selection_RegCode: String,
    val SiteAddress1st: String,
    val SiteAddress2nd: String,
    val SolarInstallationId: Int,
    val SpaceAvailableId: Int,
    val SpaceAvailable_Area: String,
    val StateId: Int,
    val SynDate: String,
    val Temp_RegCode: String,
    val TypeofEnterpriseBusinId: Int,
    val TypeofRelative: Int,
    val VO: String,
    val Village: String,
    val WhatsAppMobileNo: String,
    val YNDieselGenerator: String,
    val YNFinancialSupport: String,
    val YNGovtSchemessubsidy: String,
    val YNGridconnection: String,
    val YNMotorAppliances: String,
    val YearOfSHG: Int,
    val uuid: String,
    val isExported: Int
) : Serializable {
    @PrimaryKey(autoGenerate = true)
    var marterListidDisfrfesrg: Int = 0

}