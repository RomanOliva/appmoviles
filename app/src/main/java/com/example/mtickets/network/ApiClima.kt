package com.example.mtickets.network

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Query

interface ApiClima {

    @GET("v1/forecast")
    suspend fun pronostico(
        @Query("latitude") latitud: Double,
        @Query("longitude") longitud: Double,
        @Query("current") actual: String,
        @Query("daily") diario: String,
        @Query("timezone") zona: String,
        @Query("forecast_days") dias: Int
    ): ClimaRespuestaDto
}

data class ClimaRespuestaDto(
    val current: ClimaActualDto?,
    val daily: ClimaDiarioDto?
)

data class ClimaActualDto(
    @SerializedName("temperature_2m") val temperatura: Double?,
    @SerializedName("relative_humidity_2m") val humedad: Int?,
    @SerializedName("wind_speed_10m") val viento: Double?,
    @SerializedName("weather_code") val codigo: Int?
)

data class ClimaDiarioDto(
    val time: List<String>?,
    @SerializedName("weather_code") val codigo: List<Int?>?,
    @SerializedName("temperature_2m_max") val maxima: List<Double?>?,
    @SerializedName("temperature_2m_min") val minima: List<Double?>?,
    @SerializedName("precipitation_probability_max") val probLluvia: List<Int?>?
)
