package com.pci.dewee.ui.login

import com.google.gson.annotations.SerializedName

data class LoginRequestModel(
    @SerializedName("Password")
    val Password: String,

    @SerializedName("RememberMe")
    val RememberMe: Boolean,

    @SerializedName("UserName")
    val UserName: String
)