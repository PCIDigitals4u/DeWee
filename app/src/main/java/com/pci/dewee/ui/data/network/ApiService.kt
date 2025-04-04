package com.pci.dewee.ui.data.network

import com.pci.dewee.ui.login.ApiResponse
import com.pci.dewee.ui.login.ImageUploadModel
import com.pci.dewee.ui.login.ImageUploadResponse
import com.pci.dewee.ui.login.UploadResponse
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

    @POST("JsonPostEnterpiseImage")
    fun uploadEnterpriseImage(@Body request: ImageUploadModel): Call<ImageUploadResponse>
}