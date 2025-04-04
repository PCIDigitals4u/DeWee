package com.pci.dewee.ui.login

data class LoginRequestModel(
    val Password: String,
    val RememberMe: Boolean,
    val UserName: String
)