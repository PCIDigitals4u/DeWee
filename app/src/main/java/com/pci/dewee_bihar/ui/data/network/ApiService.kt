package com.pci.dewee_bihar.ui.data.network

import com.pci.dewee_bihar.ui.login.ApiResponse
import com.pci.dewee_bihar.ui.login.ImageUploadModel
import com.pci.dewee_bihar.ui.login.ImageUploadModelInstall
import com.pci.dewee_bihar.ui.login.ImageUploadResponse
import com.pci.dewee_bihar.ui.refral.AddRefferalSaveModel
import com.pci.dewee_bihar.ui.refral.AddReffralResponseObject
import com.pci.dewee_bihar.ui.solar.AddSolarDataSaveRoom
import com.pci.dewee_bihar.ui.solar.SolarResponseObject
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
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
        @Field("UserName") userName: String,
        @Field("Password") password: String,
        @Field("Version") version: String,
        @Field("JsonData") jsonData: String
    ): Call<ApiResponse>

    @POST("APIService/JsonPostEnterpiseImage")
    fun uploadEnterpriseImage(@Body request: ImageUploadModel): Call<ImageUploadResponse>

    @POST("APIService/AddNewReferral") // Replace with your actual endpoint
    fun uploadReffralData(
        @Body addRefferalSaveModel: AddRefferalSaveModel
    ): Call<AddReffralResponseObject>

    @POST("APIService/AddSolarShop") // Replace with your actual endpoint
    fun uploadSolarData(@Body addRefferalSaveModel: AddSolarDataSaveRoom): Call<SolarResponseObject>

    @POST("APIService/JsonPostInstallationImage")
    fun JsonPostInstallationImage(@Body request: ImageUploadModelInstall): Call<ImageUploadResponse>


}