package com.pci.dewee.ui.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Local Room entity mirroring the CustomerProfile JSON payload 1:1 so the
 * offline-saved row can be serialized back to that exact shape on sync.
 *
 * `uuid` is the local primary key (generated on-device at save time — same
 * pattern as your other entities like CreditProfileEntity/TblBeneficiary).
 * `CustomerId` stays as the server's all-zero GUID placeholder until the
 * server assigns a real one after sync.
 *
 * `isExported` follows the same convention as your other tables
 * (updateIsExportedX(uuid, exported) in Repository) so this can be picked
 * up by whatever sync/export job already walks the other entities.
 */
@Entity(tableName = "customer_profile")
data class CustomerProfileEntity(
    @PrimaryKey
    val uuid: String,

    val CustomerId: String = "00000000-0000-0000-0000-000000000000",
    val ApplicationDate: String,   // yyyy-MM-dd
    val StateId: Int,
    val DistrictId: Int,
    val BlockId: Int,
    val PanchayatId: Int,
    val VillageWard: String,
    val PinCode: String,
    val ApplicantName: String,
    val DOB: String,               // yyyy-MM-dd
    val Gender: String,
    val FatherHusbandName: String,
    val AadhaarNumber: String,
    val PANNumber: String?,        // optional
    val MobileNumber: String,
    val AlternateMobileNumber: String?, // optional
    val EmailId: String,
    val TypeOfProgramId: Int,
    val TypeOfRelative: Int,
    val Other_TypeOfRelative: String?,
    val IsSHGMember: Boolean,
    val SHGName: String?,
    val MemberName: String?,
    val VOName: String?,
    val CLFName: String?,
    val IsRegisteredInPMSGY: Boolean,
    val SiteAddress: String,
    val Latitude: String,
    val Longitude: String,
    val Location: String,
    val ProgramBFYId: Int,
    val SysDate: String,           // yyyy-MM-dd'T'HH:mm:ss
    val IsVersion: String,
    val CreatedBy: String,

    // Not in the JSON schema, but needed locally to track sync status —
    // matches the isExported pattern already used across your other tables.
    val isExported: Int = 0
)