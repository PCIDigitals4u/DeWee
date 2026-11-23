package com.pci.dewee.ui.data.network

import com.pci.dewee.ui.login.AddCallRequest
import com.pci.dewee.ui.login.AddCallResponse
import com.pci.dewee.ui.login.ApiResponse
import com.pci.dewee.ui.login.ImageUploadModel
import com.pci.dewee.ui.login.ImageUploadModelInstall
import com.pci.dewee.ui.login.ImageUploadResponse
import com.pci.dewee.ui.login.UploadResponse
import com.pci.dewee.ui.refral.AddRefferalSaveModel
import com.pci.dewee.ui.refral.AddReffralResponseObject
import com.pci.dewee.ui.solar.AddSolarDataSaveRoom
import com.pci.dewee.ui.solar.SolarResponseObject
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.Header
import retrofit2.http.POST

interface ApiService {
    @FormUrlEncoded
    @POST("APIService/BeneficiaryJsonPostData") // Replace with your actual endpoint
    fun uploadBeneficiaryData(
        @Field("UserName") userName: String,
        @Field("Password") password: String,
        @Field("Version") version: String,
        @Field("JsonData") jsonData: String
    ): Call<ApiResponse>

    @FormUrlEncoded
    @POST("APIService/BeneficiaryJsonPostDataNew") // Replace with your actual endpoint
    fun uploadBeneficiaryDataNew(
        @Header("Authorization") authorization:
        String,
        @Field("UserName") userName: String,
        @Field("Password") password: String,
        @Field("Version") version: String,
        @Field("JsonData") jsonData: String
    ): Call<ApiResponse>

    @POST("APIService/JsonPostEnterpiseImage")

    fun uploadEnterpriseImage( @Header("Authorization") authorization:
                               String,@Body request: ImageUploadModel): Call<ImageUploadResponse>

    @POST("APIService/AddNewReferral") // Replace with your actual endpoint
    fun uploadReffralData(
        @Header("Authorization") authorization:
        String,
        @Body addRefferalSaveModel: AddRefferalSaveModel
    ): Call<AddReffralResponseObject>

    @POST("AddSolarShop") // Replace with your actual endpoint
    fun uploadSolarData(@Body addRefferalSaveModel: AddSolarDataSaveRoom): Call<SolarResponseObject>

    @POST("APIService/JsonPostInstallationImage")
    fun JsonPostInstallationImage( @Header("Authorization") authorization:
                                   String,@Body request: ImageUploadModelInstall): Call<ImageUploadResponse>

    @POST("APIServiceToken/PostDataAddCall")
    fun postDataAddCall(
        @Header("Authorization") token: String,
        @Body request: AddCallRequest
    ): Call<AddCallResponse>
}