package com.example.mtickets.network

import android.content.Context
import com.example.mtickets.data.AuthRepositorio
import com.example.mtickets.data.AuthRepositorioRed
import com.example.mtickets.data.ClimaRepositorio
import com.example.mtickets.data.ClimaRepositorioRed
import com.example.mtickets.data.TicketsRepositorio
import com.example.mtickets.data.TicketsRepositorioRed
import okhttp3.OkHttpClient
import java.io.File
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object Red {

    class Contenedor(
        val sesion: SesionStore,
        val auth: AuthRepositorio,
        val tickets: TicketsRepositorio,
        val clima: ClimaRepositorio
    )

    @Volatile
    private var instancia: Contenedor? = null

    fun obtener(context: Context): Contenedor =
        instancia ?: synchronized(this) {
            instancia ?: crear(context.applicationContext).also { instancia = it }
        }

    private fun crear(context: Context): Contenedor {
        val sesion = SesionPrefs(context)

        val cliente = OkHttpClient.Builder()
            .connectTimeout(ApiConfig.TIMEOUT_SEGUNDOS, TimeUnit.SECONDS)
            .readTimeout(ApiConfig.TIMEOUT_SEGUNDOS, TimeUnit.SECONDS)
            .writeTimeout(ApiConfig.TIMEOUT_SEGUNDOS, TimeUnit.SECONDS)
            .addInterceptor { cadena ->
                val token = sesion.token()
                val peticion = if (token != null) {
                    cadena.request().newBuilder()
                        .header("Authorization", "Bearer $token")
                        .build()
                } else {
                    cadena.request()
                }
                cadena.proceed(peticion)
            }
            .build()

        fun retrofit(url: String) = Retrofit.Builder()
            .baseUrl(url)
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        val apiUsuarios = retrofit(ApiConfig.URL_USUARIOS).create(ApiUsuarios::class.java)
        val apiTickets = retrofit(ApiConfig.URL_TICKETS).create(ApiTickets::class.java)

        val clienteExterno = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
        val apiClima = Retrofit.Builder()
            .baseUrl(ApiConfig.URL_CLIMA)
            .client(clienteExterno)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiClima::class.java)

        return Contenedor(
            sesion = sesion,
            auth = AuthRepositorioRed(apiUsuarios, sesion),
            tickets = TicketsRepositorioRed(apiTickets, apiUsuarios, File(context.cacheDir, "evidencias")),
            clima = ClimaRepositorioRed(apiClima)
        )
    }
}
