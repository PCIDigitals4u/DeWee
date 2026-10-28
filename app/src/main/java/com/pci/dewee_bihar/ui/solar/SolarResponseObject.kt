package com.pci.dewee_bihar.ui.solar

data class SolarResponseObject(
    val SolarShopId_pk: Int,
    val SuryaSakhi: Int,
    val CLF_Id: Int,
    val `data`: Data,
    val message: String,
    val success: Boolean,
    val Id : String,
    val StatusCode: Int
)