package com.pci.dewee.ui.login

data class BeneficiaryModelResponse(
    val status: String,
    val message: String,
    val Success: Boolean,
    val Data: List<Map<String, LanguageLabel>>
)

data class LanguageLabel(
    val Hindi: String?,
    val English: String?,
    val Odisha: String?,
    val Karnatak: String?,
    val Marathi: String?,
)