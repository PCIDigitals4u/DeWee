package com.pci.dewee_bihar.ui.data.db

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
/*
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
)*/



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
 *
 * `Age` and the Employee/Posting block below are pulled in from
 * JeevikaProfileEntity — kept nullable since a plain customer-profile save
 * (no employee context) is still valid and shouldn't require them.
 * `typeOfProgramId`/`programBFYId` from Jeevika's Employee section were
 * intentionally NOT duplicated here — they're the same data as the
 * existing `TypeOfProgramId`/`ProgramBFYId` fields below, just different
 * casing.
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
    val Age: Int? = null,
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

    // ---- Employee / Posting fields, pulled in from JeevikaProfileEntity ----
    // Nullable: only relevant when this profile was saved through a
    // staff/employee-driven flow. A standalone customer save can leave
    // these null.
    val nameofEmployee: String? = null,
    val employeeOfficeId: String? = null,
    val doj: String? = null,                 // yyyy-MM-dd
    val designation: String? = null,
    val BlockSPMUBPCU: String? = null,       // "Block" | "SPMU" | "BPCU"
    val stateOfPostingId: Int? = null,
    val districtOfPostingId: Int? = null,
    val blockOfPostingId: Int? = null,       // null when BlockSPMUBPCU != "Block"
    val officialMobileNo: String? = null,
    val officialEmailId: String? = null,
    val officeAddress: String? = null,
    val uuidPostinguuid: String? = null,

    // Not in the JSON schema, but needed locally to track sync status —
    // matches the isExported pattern already used across your other tables.
    val isExported: Int = 0
)