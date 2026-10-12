package com.pci.dewee.ui.data.network


import com.google.gson.GsonBuilder
import com.pci.dewee.ui.beneficiaryMoreInfo.creditProfile.CreditProfileEntity
import com.pci.dewee.ui.clf.CLFInfo
import com.pci.dewee.ui.clf.MeetingSessionHeldEntity
import com.pci.dewee.ui.gp.AddGpRoomTable
import com.pci.dewee.ui.login.BeneficiaryModelResponse

import com.pci.dewee.utill.AppConstant
import com.pci.dewee.ui.login.LoginRequestModel
import com.pci.dewee.ui.login.LoginResponseModel
import com.pci.dewee.ui.solar.AddSolarDataSaveRoom
import com.pci.dewee.ui.solar.SolarResponseObject
import com.pci.dewee.ui.suryaSakhi.SuryaSakhiRoomEntity
import com.pci.dewee.utill.MyJsonConverter
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.logging.HttpLoggingInterceptor
import org.json.JSONObject
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Query
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager


interface MyApi {

    @POST("APIService/LoginPostData")
    suspend fun userLoginPhase2New(
        @Body loginRequestModel: LoginRequestModel
    ): Response<LoginResponseModel>

  /*  @POST("APIService/LoginPostDataNew")
    suspend fun userLoginPhase3New(
        @Body loginRequestModel: LoginRequestModel
    ): Response<LoginResponseModel>*/

    @POST("APIServiceToken/LoginPostDataNew")
    suspend fun userLoginPhase3New(
        @Header("Authorization") authorization:
        String ,
        @Body loginRequestModel: LoginRequestModel
    ): Response<LoginResponseModel>

    @POST("APIServiceToken/AddSolarShop")
    suspend fun uploadMethodReFifth(
        @Header("Authorization") authorization:
        String,
        @Body arrayList: AddSolarDataSaveRoom
    ): Response<SolarResponseObject>

    @POST("APIServiceToken/AddCLF")
    suspend fun uploadCLFData(
        @Header("Authorization") authorization:
        String,
        @Body arrayList: CLFInfo
    ): Response<SolarResponseObject>

    @POST("APIServiceToken/AddCreditProfile")
    suspend fun uploadCreditProfileData(
        @Header("Authorization") authorization:
        String,
        @Body arrayList: RequestBody
    ): Response<SolarResponseObject>

    @POST("APIServiceToken/AddEnergyRequirement")
    suspend fun uploadEnergyRequiremnt(
        @Header("Authorization") authorization:
        String,
        @Body arrayList: RequestBody
    ): Response<SolarResponseObject>

    @POST("APIServiceToken/AddInstallationCommission")
    suspend fun uploadInstallmentData(
        @Header("Authorization") authorization:
        String,
        @Body arrayList: RequestBody
    ): Response<SolarResponseObject>

    @POST("APIServiceToken/AddSuryaSakhi")
    suspend fun uploadSuryaSakhiData(
        @Header("Authorization") authorization:
        String,
        @Body arrayList: SuryaSakhiRoomEntity
    ): Response<SolarResponseObject>

    @POST("APIServiceToken/AddCLFSessionHeld")
    suspend fun uploadCLFSessionHeldData(
        @Header("Authorization") authorization:
        String,
        @Body arrayList: MeetingSessionHeldEntity
    ): Response<SolarResponseObject>

    @POST("APIServiceToken/AddPanchayat")
    suspend fun uploadGPData(
        @Header("Authorization") authorization:
        String,
        @Body arrayList: AddGpRoomTable
    ): Response<SolarResponseObject>

    @POST("APIServiceToken/beneficiarymodeljson")
    suspend fun getBeneficiaryModel(
        @Header("Authorization") authorization:
        String,
        @Query("Langauge") language: String
    ): Response<BeneficiaryModelResponse>

    companion object {
        operator fun invoke(
            networkConnectionInterceptor: NetworkConnectionInterceptor
        ): MyApi {
//            val okkHttpclient = OkHttpClient.Builder()
//                .addInterceptor(networkConnectionInterceptor)
//                .readTimeout(5, TimeUnit.MINUTES)
//                .connectTimeout(2, TimeUnit.MINUTES)
//                .build()
//
//
//            val gson = GsonBuilder().setDateFormat("dd-MM-yyyy").setLenient().create()
//
//            return Retrofit.Builder()
//                .client(okkHttpclient)
//                .baseUrl(AppConstant.domain)
//                .addConverterFactory(MyJsonConverter.create(gson))
//                .build()
//                .create(MyApi::class.java)

//            val gson = GsonBuilder().setDateFormat("dd-MM-yyyy").setLenient().create()
            val gson = GsonBuilder().setDateFormat("yyyy-MM-dd'T'HH:mm:ss").setLenient().create()
            val interceptor = HttpLoggingInterceptor()
            interceptor.setLevel(HttpLoggingInterceptor.Level.BODY)

            // Create a trust manager that does not validate certificate chains
            val trustAllCerts = arrayOf<TrustManager>(
                object : X509TrustManager {
                    override fun checkClientTrusted(
                        chain: Array<out X509Certificate>?,
                        authType: String?
                    ) {
                    }

                    override fun checkServerTrusted(
                        chain: Array<out X509Certificate>?,
                        authType: String?
                    ) {
                    }

                    override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
                }
            )

            // Install the all-trusting trust manager
            val sslContext = SSLContext.getInstance("SSL")
            sslContext.init(null, trustAllCerts, java.security.SecureRandom())

            // Create an ssl socket factory with our all-trusting manager
            val sslSocketFactory = sslContext.socketFactory

            val builder: OkHttpClient.Builder = OkHttpClient.Builder()
            builder.sslSocketFactory(sslSocketFactory, trustAllCerts[0] as X509TrustManager)
            builder.hostnameVerifier { _, _ -> true }  // Disable hostname verification

            // Add other configurations
            builder.interceptors().add(interceptor)
            builder.connectTimeout(2, TimeUnit.MINUTES)
            builder.readTimeout(2, TimeUnit.MINUTES)

            val client: OkHttpClient = builder.build()
            val retrofit: Retrofit = Retrofit.Builder()
                .baseUrl(AppConstant.domain)
                .addConverterFactory(MyJsonConverter.create(gson))
                .client(client)
                .build()

            return retrofit.create(MyApi::class.java)


        }
    }
}