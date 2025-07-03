package com.pci.dewee.ui.solar

data class SolarResponseObject(
    val SolarShopId_pk: Int,
    val `data`: Data,
    val message: String,
    val success: Boolean
)