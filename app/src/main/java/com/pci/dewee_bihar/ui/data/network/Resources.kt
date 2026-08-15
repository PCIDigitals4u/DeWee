package com.pci.dewee_bihar.ui.data.network

sealed class Resources<T>(
    val data: T? = null,
    val loadingMessage: String? = null,
    val message: String? = null,
    val noInternetMessage: String? = null
) {

    class Success<T>(data: T? = null) : Resources<T>(data = data)
    class Loading<T>(loadingMessage: String) : Resources<T>(loadingMessage = loadingMessage)
    class Error<T>(eMessage: String): Resources<T>(message = eMessage)
    class NoInternet<T>(noInternetMessage: String): Resources<T>(noInternetMessage = noInternetMessage)
}