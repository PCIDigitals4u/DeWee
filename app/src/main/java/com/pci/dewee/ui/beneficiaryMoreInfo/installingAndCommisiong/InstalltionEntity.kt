package com.pci.dewee.ui.beneficiaryMoreInfo.installingAndCommisiong

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(indices = [Index(value = ["beneficiaryID"], unique = true)])
data class InstalltionEntity(
    @PrimaryKey var uuid: String,
    val installationDate: String,
    val vendorName: String?,
    val commissioningDate: String?,
    val trainingDate: String?,
    val ghgEmission: String?,
    val womenCount: String?,
    val inverterName: String?,
    val inverterWarranty: String?,
    val batteryName: String?,
    val batteryWarranty: String?,
    val solarName: String?,
    val solarWarranty: String?,
    val vfbMotorName: String?,
    val vfbWarranty: String?,
    val maintenanceDue: String?,
    val customerContact: String?,
    val handoverDate: String?,
    val recordDate: String,
    val isExported: Int,
    val beneficiaryID: String,
    val enterpriseImagePath: String,
    val NoofWomenEntrepreneurs: String,
    val NameofWomenEntrepreneurs: String,
    val isExportedImage: Int,
    val NameofLocalProvider: String,
    val Latitude: String?,
    val Longitude: String?,
    val Location: String?,
    val ID: Int,
    val MonthlyAmountSaved: String?,
    val UpdatedBy: String?,
    val EnterpriseImagePathRoot: String?,
    val SolarPowerVInstalledkw: String?,
    val IsBattery: Int? = null,

    val IsInstSptSchemeSubsidy: Boolean? = null,
    val IfYesSchemeSubsidy: String? = null,
    val TypeOfInstallationId: Int? = null


)