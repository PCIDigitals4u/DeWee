package com.pci.dewee_bihar.ui.login

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity
data class State(
    val StateId_pk: Int,
    val StateName: String
): Serializable {
    @PrimaryKey(autoGenerate = true)
    var marterListidState: Int = 0

    override fun toString(): String {
        return StateName
    }
}