package com.pci.dewee.ui.login

data class LoginResponseModel(
    val Block: List<Block>,
    val District: List<District>,
    val GP: List<GP>,
    val State: List<State>
)