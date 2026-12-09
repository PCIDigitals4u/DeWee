package com.pci.dewee.ui.data.network

import com.pci.dewee.ui.login.ConsentEntity
import com.pci.dewee.utill.ApiException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.lang.StringBuilder
import java.net.SocketException
import java.net.UnknownHostException

abstract class SafeApiRequest {
    suspend fun <T : Any> apiRequest(call: suspend () -> Response<T>): T {
        val response = call.invoke()
        if (response.isSuccessful) {
            return response.body()!!
        } else {
            val error = response.errorBody()?.string()
            val message = StringBuilder()

            error?.let {
                try {
                    // Parse the error JSON
                    val errorJson = JSONObject(it)

                    // Extract the error description directly if it's a string
                    val errorDescription = errorJson.optString("error_description", "Unknown error")
                    message.append(errorDescription)

                } catch (e: JSONException) {
                    // Handle JSON parsing errors
                    message.append("Failed to parse error response.")
                }
            }

// Append the error code or response message
            message.append(response.message())
            throw ApiException(message.toString())
        }
    }


    // we'll use this function in all
    // repos to handle api errors.
    suspend fun <T : Any> safeApiCallNew(apiToBeCalled: suspend () -> Response<T>): Resource<T> {

        // Returning api response
        // wrapped in Resource class
        return withContext(Dispatchers.IO) {
            try {

                // Here we are calling api lambda
                // function that will return response
                // wrapped in Retrofit's Response class
                val response: Response<T> = apiToBeCalled()

                if (response.isSuccessful) {
                    // In case of success response we
                    // are returning Resource.Success object
                    // by passing our data in it.
                    Resource.Success(data = response.body()!!)
                } else {
                    // parsing apis own custom json error
                    // Simply returning apis own failure message
                    Resource.Message(eMessage = "Error code is: " + response.code())
                }

            } catch (e: NoSuchMethodException) {
                Resource.Message(eMessage = e.message.toString())
            } catch (e: UnknownHostException) {
                Resource.Message("Please check your network connection")
            } catch (e: SocketException) {
                Resource.Message(eMessage = e.message.toString())
            } catch (e: NoSuchMethodException) {
                Resource.Message(eMessage = e.message.toString())
            } catch (e: HttpException) {
                // Returning HttpException's message
                // wrapped in Resource.Error
                Resource.Message(eMessage = e.message ?: "Something went wrong in Http call")
            } catch (e: IOException) {
                // Returning no internet message
                // wrapped in Resource.Error
                Resource.Message("Server error try again. Once again")
            } catch (e: Exception) {
                // Returning 'Something went wrong' in case
                // of unknown error wrapped in Resource.Error
                Resource.Message(eMessage = "Something went wrong, Please try again")
            }
        }
    }

}
