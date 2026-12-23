package com.pci.dewee.ui.data.network

import com.google.gson.JsonObject
import com.pci.dewee.ui.login.AddCallRequest
import com.pci.dewee.ui.login.AddCallResponse
import com.pci.dewee.ui.login.ApiResponse
import com.pci.dewee.ui.login.ConsentUploadModel
import com.pci.dewee.ui.login.ConsentUploadResponse
import com.pci.dewee.ui.login.ImageUploadModel
import com.pci.dewee.ui.login.ImageUploadModelInstall
import com.pci.dewee.ui.login.ImageUploadResponse
import com.pci.dewee.ui.login.LeadViewResponse
import com.pci.dewee.ui.login.UploadResponse
import com.pci.dewee.ui.refral.AddRefferalSaveModel
import com.pci.dewee.ui.refral.AddReffralResponseObject
import com.pci.dewee.ui.solar.AddSolarDataSaveRoom
import com.pci.dewee.ui.solar.SolarResponseObject
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query
import retrofit2.http.QueryMap
import retrofit2.http.Streaming

interface ApiService {
    @FormUrlEncoded
    @POST("APIServiceToken/BeneficiaryJsonPostData") // Replace with your actual endpoint
    fun uploadBeneficiaryData(
        @Field("UserName") userName: String,
        @Field("Password") password: String,
        @Field("Version") version: String,
        @Field("JsonData") jsonData: String
    ): Call<ApiResponse>

    @FormUrlEncoded
    @POST("APIServiceToken/BeneficiaryJsonPostDataNew") // Replace with your actual endpoint
    fun uploadBeneficiaryDataNew(
        @Header("Authorization") authorization:
        String,
        @Field("UserName") userName: String,
        @Field("Password") password: String,
        @Field("Version") version: String,
        @Field("JsonData") jsonData: String
    ): Call<ApiResponse>

    @POST("APIServiceToken/JsonPostEnterpiseImage")

    fun uploadEnterpriseImage(
        @Header("Authorization") authorization:
        String, @Body request: ImageUploadModel
    ): Call<ImageUploadResponse>

    @POST("APIServiceToken/AddNewReferral") // Replace with your actual endpoint
    fun uploadReffralData(
        @Header("Authorization") authorization:
        String,
        @Body addRefferalSaveModel: AddRefferalSaveModel
    ): Call<AddReffralResponseObject>

    @POST("AddSolarShop") // Replace with your actual endpoint
    fun uploadSolarData(@Body addRefferalSaveModel: AddSolarDataSaveRoom): Call<SolarResponseObject>

    @POST("APIServiceToken/JsonPostInstallationImage")
    fun JsonPostInstallationImage(
        @Header("Authorization") authorization:
        String, @Body request: ImageUploadModelInstall
    ): Call<ImageUploadResponse>

    @POST("APIServiceToken/PostDataAddCall")
    fun postDataAddCall(
        @Header("Authorization") token: String,
        @Body request: AddCallRequest
    ): Call<AddCallResponse>

    @GET("APIServiceToken/GetEnterpiresLeadView")
    fun getEnterpriseLeadView(
        @Header("Authorization") auth: String,
        @Query("uuid") uuid: String
    ): Call<LeadViewResponse>
    @GET("APIServiceToken/ReferralView")
    fun getReferralView(
        @Header("Authorization") auth: String,
        @Query("uuid") uuid: String
    ): Call<JsonObject>
    @POST("APIServiceToken/PostJsonConsent")
    fun postJsonConsent(
        @Header("Authorization") token: String,
        @Body body: ConsentUploadModel
    ): Call<ConsentUploadResponse>
    @POST("APIServiceToken/SMDLeadPostJsonData")
    fun postSmdLead(
        @Header("Authorization") token: String,
        @Body body: RequestBody
    ): Call<ResponseBody>
    @GET("APIServiceToken/GetJsonSMDList")
    fun getSmdLeadView(
        @Header("Authorization") token: String,   // getEnterpriseLeadView mein jo header hai wahi
        @Query("uuid") uuid: String
    ): Call<ResponseBody>
    @POST("APIServiceToken/extensionformjson")
    fun getInstallationLabels(
        @Header("Authorization") token: String,
        @Query("Langauge") language: String
    ): Call<ResponseBody>
    @POST("APIServiceToken/PostDataAddCall")
    fun postCallSurvey(
        @Header("Authorization") token: String,
        @Body body: RequestBody
    ): Call<ResponseBody>
    @GET("APIServiceToken/GetCallingSurveyList")
    fun getCallingSurveyList(
        @Header("Authorization") token: String,
        @Query("BFYId_fk") beneficiaryId: String
    ): Call<okhttp3.ResponseBody>
    @Streaming
    @GET("APIServiceToken/GetEnterpriseWithInstallationList")
    fun getAllBeneficiaryListQAAA(
        @Header("Authorization") token: String,
        @QueryMap filters: Map<String, String>
    ): Call<ResponseBody>

    @GET("APIServiceToken/GetAllDistrict")
    fun getAllDistrictQaa(@Header("Authorization") token: String,
                          @Query("StateId") stateId: String): Call<ResponseBody>

    @GET("APIServiceToken/GetAllBlock")
    fun getAllBlockQaa(@Header("Authorization") token: String,
                       @Query("StateId") stateId: String,
                       @Query("DistrictId") districtId: String): Call<ResponseBody>

    @GET("APIServiceToken/GetAllGP")
    fun getAllGpQaa(@Header("Authorization") token: String,
                    @Query("StateId") stateId: String,
                    @Query("DistrictId") districtId: String,
                    @Query("BlockId") blockId: String): Call<ResponseBody>
}