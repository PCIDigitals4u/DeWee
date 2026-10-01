package com.pci.dewee_bihar.ui.login

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Local Room entity mirroring the "PM Surya Ghar" JSON payload 1:1, same
 * pattern as CustomerProfileEntity — `uuid` is the local primary key
 * (generated on-device at save time), and `isExported` tracks local sync
 * status so it can be picked up by the same upload/export flow.
 *
 * `CustomerId` links this row back to the CustomerProfileEntity it was
 * raised from (that entity's own `CustomerId` field, or its `uuid` if the
 * server hasn't assigned a CustomerId yet — see the ViewModel's onSave()).
 * `VerificationId` is a separate identifier the server expects for the
 * underlying verification record; until the actual source is confirmed,
 * the ViewModel passes the CustomerProfileEntity's `uuid` for this too.
 *
 * Property names match the server JSON keys exactly so Gson().toJson(entity)
 * sends the right keys, same convention as CustomerProfileEntity.
 */
@Entity(tableName = "pm_surya_ghar")
data class PMSuryaGharEntity(
    @PrimaryKey
    val uuid: String,

    val CustomerId: String,
    val VerificationId: String,
    val ProgramBFYId: Int,

    val RegistrationDate: String,          // yyyy-MM-dd
    val PMSuryaGharRegistrationID: String,
    val ConsumerNumber: String,
    val DISCOMName: String,
    val ConsumerName: String,
    val SanctionedLoad: Double?,           // kW, optional
    val ProposedSolarCapacity: Double?,    // kW, optional
    val ElectricityMeterType: String,      // "Single phase" | "Double phase" | "Three phase"
    val RoofType: String,                  // "RCC" | "Tin Shed"
    val Remarks: String?,

    val IsApproved: Boolean,               // Decision: Approve = true, Reject = false
    val ApprovalRemarks: String,
    val CombinedDocumentPath: String?,     // Aadhaar, Electricity Bill and Bank A/c Details (PDF)
    val JeevikaIdPath: String?,            // Jeevika ID Document (PDF)

    val CreatedBy: String,
    val IsVersion: String,
    val SysDate: String,                   // yyyy-MM-dd'T'HH:mm:ss

    // Not in the JSON schema, but needed locally to track sync status —
    // matches the isExported pattern already used across your other tables.
    var isExported: Int = 0,
    val ApprovalId: String? = null,
    val PMSuryaGharId: String?=null
)