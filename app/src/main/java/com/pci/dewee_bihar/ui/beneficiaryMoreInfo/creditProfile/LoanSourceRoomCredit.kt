package com.pci.dewee_bihar.ui.beneficiaryMoreInfo.creditProfile

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(indices = [Index(value = ["LoanSource_Id"], unique = true)])
data class LoanSourceRoomCredit(
    val LoanSourceInEng: String,
    @PrimaryKey
    val LoanSource_Id: Int
): Serializable {
    override fun toString(): String {
        return LoanSourceInEng
    }
}