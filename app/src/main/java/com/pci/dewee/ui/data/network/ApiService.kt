package com.pci.dewee.ui.data.network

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
import retrofit2.http.POST

interface ApiService {
    @FormUrlEncoded
    @POST("BeneficiaryJsonPostData") // Replace with your actual endpoint
    fun uploadBeneficiaryData(
        @Field("UserName") userName: String,
        @Field("Password") password: String,
        @Field("Version") version: String,
        @Field("JsonData") jsonData: String
    ): Call<ApiResponse>

    @FormUrlEncoded
    @POST("BeneficiaryJsonPostDataNew") // Replace with your actual endpoint
    fun uploadBeneficiaryDataNew(
        @Field("UserName") userName: String,
        @Field("Password") password: String,
        @Field("Version") version: String,
        @Field("JsonData") jsonData: String
    ): Call<ApiResponse>

    @POST("JsonPostEnterpiseImage")
    fun uploadEnterpriseImage(@Body request: ImageUploadModel): Call<ImageUploadResponse>

    @POST("AddNewReferral") // Replace with your actual endpoint
    fun uploadReffralData(
        @Body addRefferalSaveModel: AddRefferalSaveModel
    ): Call<AddReffralResponseObject>

    @POST("AddSolarShop") // Replace with your actual endpoint
    fun uploadSolarData(@Body addRefferalSaveModel: AddSolarDataSaveRoom): Call<SolarResponseObject>

    @POST("JsonPostInstallationImage")
    fun JsonPostInstallationImage(@Body request: ImageUploadModelInstall): Call<ImageUploadResponse>


}