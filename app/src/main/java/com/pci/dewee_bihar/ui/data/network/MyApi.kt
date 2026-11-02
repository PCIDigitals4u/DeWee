package com.pci.dewee_bihar.ui.data.network


import com.google.gson.GsonBuilder
import com.pci.dewee_bihar.ui.clf.CLFInfo
import com.pci.dewee_bihar.ui.clf.MeetingSessionHeldEntity
import com.pci.dewee_bihar.ui.gp.AddGpRoomTable
import com.pci.dewee_bihar.ui.login.BeneficiaryModelResponse
import com.pci.dewee_bihar.ui.login.CustomerProfileApiRequest
import com.pci.dewee_bihar.ui.login.CustomerProfileApiResponse
import com.pci.dewee_bihar.ui.login.InstallationEntityBihar
import com.pci.dewee_bihar.ui.login.InstallationUploadResponseBihar
import com.pci.dewee_bihar.utill.AppConstant
import com.pci.dewee_bihar.ui.login.LoginRequestModel
import com.pci.dewee_bihar.ui.login.LoginResponseModel
import com.pci.dewee_bihar.ui.login.PMSuryaGharEntity
import com.pci.dewee_bihar.ui.login.PMSuryaGharUploadResponse
import com.pci.dewee_bihar.ui.login.TblBeneficiary
import com.pci.dewee_bihar.ui.login.entrpriseNewBihar.BeneficiaryResponseBihar
import com.pci.dewee_bihar.ui.login.entrpriseNewBihar.EnterprisePicRequest
import com.pci.dewee_bihar.ui.login.entrpriseNewBihar.EnterprisePicResponse
import com.pci.dewee_bihar.ui.login.entrpriseNewBihar.TblBeneficiaryNewBihar
import com.pci.dewee_bihar.ui.solar.AddSolarDataSaveRoom
import com.pci.dewee_bihar.ui.solar.SolarResponseObject
import com.pci.dewee_bihar.ui.suryaSakhi.SuryaSakhiRoomEntity
import com.pci.dewee_bihar.utill.MyJsonConverter
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Call
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.Body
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

    /*@POST("APIService/LoginPostDataNewBR")
    suspend fun userLoginPhase2New(
        @Body loginRequestModel: LoginRequestModel
    ): Response<LoginResponseModel>*/

    @POST("APIService/LoginPostDataNewTestedBR")
    suspend fun userLoginPhase2New(
        @Body loginRequestModel: LoginRequestModel
    ): Response<LoginResponseModel>

    /* @POST("APIService/LoginPostDataNewBR")
     suspend fun userLoginPhase3New(
         @Body loginRequestModel: LoginRequestModel
     ): Response<LoginResponseModel>*/
    @POST("APIService/LoginPostDataNewTestedBR")
    suspend fun userLoginPhase3New(
        @Body loginRequestModel: LoginRequestModel
    ): Response<LoginResponseModel>

    @POST("APIService/AddSolarShop")
    suspend fun uploadMethodReFifth(
        @Body arrayList: AddSolarDataSaveRoom
    ): Response<SolarResponseObject>

    @POST("APIService/AddCLF")
    suspend fun uploadCLFData(
        @Body arrayList: CLFInfo
    ): Response<SolarResponseObject>

    @POST("APIService/AddCreditProfile")
    suspend fun uploadCreditProfileData(
        @Body arrayList: RequestBody
    ): Response<SolarResponseObject>

    @POST("APIService/AddEnergyRequirement")
    suspend fun uploadEnergyRequiremnt(
        @Body arrayList: RequestBody
    ): Response<SolarResponseObject>

    @POST("APIService/AddInstallationCommission")
    suspend fun uploadInstallmentData(
        @Body arrayList: RequestBody
    ): Response<SolarResponseObject>

    @POST("APIService/AddSuryaSakhi")
    suspend fun uploadSuryaSakhiData(
        @Body arrayList: SuryaSakhiRoomEntity
    ): Response<SolarResponseObject>

    @POST("APIService/AddCLFSessionHeld")
    suspend fun uploadCLFSessionHeldData(
        @Body arrayList: MeetingSessionHeldEntity
    ): Response<SolarResponseObject>

    @POST("APIService/AddPanchayat")
    suspend fun uploadGPData(
        @Body arrayList: AddGpRoomTable
    ): Response<SolarResponseObject>

    @POST("APIService/beneficiarymodeljson")
    suspend fun getBeneficiaryModel(
        @Query("Langauge") language: String
    ): Response<BeneficiaryModelResponse>

    @Headers("Content-Type: application/json")
    @POST("APIStateBihar/PostCustomer")
    suspend fun postCustomer(
        @Header("Authorization") authorization: String = "Bearer Bihar_DeWee_API_Bearer_Token_7f3a9c2e8b1d4f6a5e9c3b7d2f8a4e6c",
        @Body body: CustomerProfileApiRequest
    ): Response<CustomerProfileApiResponse>

    /*  @Headers("Content-Type: application/json")
      @POST("APIStateBihar/PostProgramBFYCustomer")
      suspend fun postCustomerJeevika(
          @Header("Authorization") authorization: String = "Bearer Bihar_DeWee_API_Bearer_Token_7f3a9c2e8b1d4f6a5e9c3b7d2f8a4e6c",
          @Body body: CustomerProfileApiRequest
      ): Response<CustomerProfileApiResponse>*/
    @Headers("Content-Type: application/json")
    @POST("APIBRState/PostDataCustomerProfile")
    suspend fun postCustomerJeevika(
        @Header("Authorization") authorization: String = "Bearer Bihar_DeWee_API_Bearer_Token_7f3a9c2e8b1d4f6a5e9c3b7d2f8a4e6c",
        @Body body: CustomerProfileApiRequest
    ): Response<CustomerProfileApiResponse>

    @POST("APIBRState/PostDataPMSGY")
    suspend fun uploadPmSuryaGhar(
        @Header("Authorization") authorization: String = "Bearer Bihar_DeWee_API_Bearer_Token_7f3a9c2e8b1d4f6a5e9c3b7d2f8a4e6c",
        @Body entity: PMSuryaGharEntity
    ): Response<PMSuryaGharUploadResponse>

    @POST("APIBRState/PostDataInstallationBR")
    suspend fun uploadInstallationBihar(
        @Header("Authorization") authorization: String = "Bearer Bihar_DeWee_API_Bearer_Token_7f3a9c2e8b1d4f6a5e9c3b7d2f8a4e6c",
        @Body entity: InstallationEntityBihar
    ): Response<InstallationUploadResponseBihar>

    @POST("APIBRState/PostDataUploadEnterprisePIC")
    fun uploadEnterprisePic(
        @Header("Authorization") authorization: String,
        @Body request: EnterprisePicRequest
    ): Call<EnterprisePicResponse>

    @POST("APIBRState/PostBRBFYPostData")
    fun postBrbfyData( @Header("Authorization") authorization: String,@Body request: TblBeneficiaryNewBihar): Call<BeneficiaryResponseBihar>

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