package com.example.mtickets.network

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface ApiUsuarios {

    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequest): LoginResponse

    @GET("api/usuarios/responsables")
    suspend fun responsables(): List<ResponsableDto>
}
