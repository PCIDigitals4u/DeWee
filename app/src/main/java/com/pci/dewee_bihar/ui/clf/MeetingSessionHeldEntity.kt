package com.pci.dewee_bihar.ui.clf

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey


@Entity(tableName = "meeting_session_held",indices = [Index(value = ["CLFId_fk"], unique = true)])
data class MeetingSessionHeldEntity(
    @PrimaryKey val uuid: String,          // unique ID
    val CLFId_fk: Int?,
    val Version: String,
    val DateofMeeting: String,             // Store as String (e.g., "2025-09-25")
    val NoOfParticipant: Int,
    val IsActive: String,
    val CreatedBy: String,
    val SynDate: String,                    // Store as String (e.g., "2025-09-26 16:55:28.220")
    val isExported: Int                    // Store as String (e.g., "2025-09-26 16:55:28.220")
)