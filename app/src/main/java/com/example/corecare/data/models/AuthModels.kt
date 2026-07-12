package com.example.corecare.data.models

import com.google.gson.annotations.SerializedName

data class RegisterRequest(
    val emailOrPhone: String,
    val password: String,
    val name: String? = null,
    val age: Int? = null,
    val height: Double? = null
)

data class LoginResponse(
    @SerializedName("status") val status: String,
    @SerializedName("message") val message: String,
    @SerializedName("user_id") val userId: Int?,
    @SerializedName("user_data") val userData: UserData?
)

data class RegisterResponse(
    @SerializedName("status") val status: String,
    @SerializedName("message") val message: String,
    @SerializedName("user_id") val userId: Int?
)

data class UserData(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("email") val email: String,
    @SerializedName("phone") val phone: String,
    @SerializedName("age") val age: Int? = null,
    @SerializedName("gender") val gender: String? = null,
    @SerializedName("height") val height: Double? = null,
    @SerializedName("avatar") val avatar: String? = null
)

data class CommonResponse(
    @SerializedName("status") val status: String,
    @SerializedName("message") val message: String
)
