package com.pci.dewee_bihar.ui.data.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import com.pci.dewee_bihar.utill.NoInternetException
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException
import java.net.SocketTimeoutException

class NetworkConnectionInterceptor(
    context: Context
) : Interceptor {

    private val applicationContext = context.applicationContext

    @RequiresApi(Build.VERSION_CODES.M)
    @Throws(IOException::class)
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        try {
            if (!isInternetAvailable()) {
                throw NoInternetException("Make sure you have an active data connection")
            } else if (isConnectionTimedOut(chain)) {
                throw SocketTimeoutException()
            }
            return chain.proceed(request)
        } catch (exception: SocketTimeoutException) {
            exception.printStackTrace()

            try {
                when (exception) {
                    is SocketTimeoutException -> {
                        throw SocketTimeoutException()
                        NoInternetException(SocketTimeoutException().localizedMessage.toString())
                    }

                }
            }catch (e:Exception){
               // e.printStackTrace()
            }
            NoInternetException("Make sure you have an active data connection")
            return chain.proceed(request)
        }
    }

    @RequiresApi(Build.VERSION_CODES.M)
    private fun isInternetAvailable(): Boolean {
        var result = false
        val connectivityManager =
            applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager?
        connectivityManager?.let {
            it.getNetworkCapabilities(connectivityManager.activeNetwork)?.apply {
                result = when {
                    hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> true
                    hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> true
                    else -> false
                }
            }
        }
        return result
    }


    private fun isConnectionTimedOut(chain: Interceptor.Chain): Boolean {
        try {
            val response = chain.proceed(chain.request())
            val content = response.toString()
            response.close()
            Log.d("tag", "isConnectionTimedOut() => $content")
        } catch (e: SocketTimeoutException) {
            return true
        }
        return false
    }

}