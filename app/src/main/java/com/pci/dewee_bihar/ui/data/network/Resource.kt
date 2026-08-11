package com.pci.dewee_bihar.ui.data.network

sealed class Resource<T>(
    val data: T? = null,
    val message: String? = null,
    val Id: String?=null
) {

    // We'll wrap our data in this 'Success'
    // class in case of success response from api
    class Success<T>(data: T) : Resource<T>(data = data)

    // We'll pass error message wrapped in this 'Error'
    // class to the UI in case of failure response
    class Message<T>(eMessage: String) : Resource<T>(message = eMessage)

    // We'll just pass object of this Loading
    // class, just before making an api call
    class Loading<T> : Resource<T>()
}