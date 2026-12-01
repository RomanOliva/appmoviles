package com.example.mtickets.data

import com.example.mtickets.network.ErrorApi
import com.google.gson.Gson
import retrofit2.HttpException
import java.io.IOException

sealed class Resultado<out T> {
    data class Ok<T>(val valor: T) : Resultado<T>()
    data class Error(val mensaje: String, val sesionVencida: Boolean = false) : Resultado<Nothing>()
}

internal suspend fun <T> llamar(
    mensajeNoAutorizado: String? = null,
    bloque: suspend () -> T
): Resultado<T> = try {
    Resultado.Ok(bloque())
} catch (e: HttpException) {
    val detalle = mensajeServidor(e)
    when {
        e.code() == 401 && mensajeNoAutorizado != null -> Resultado.Error(mensajeNoAutorizado)
        e.code() == 401 -> Resultado.Error("Tu sesión venció. Ingresa nuevamente.", sesionVencida = true)
        e.code() == 403 -> Resultado.Error(detalle ?: "No tienes permiso para esta acción")
        e.code() in 400..499 -> Resultado.Error(detalle ?: "No se pudo completar la solicitud")
        else -> Resultado.Error(detalle ?: "El servidor tuvo un problema (código ${e.code()}). Intenta de nuevo.")
    }
} catch (e: IOException) {
    Resultado.Error(
        "No se pudo conectar con el servidor. Si estaba inactivo puede tardar hasta un minuto; intenta de nuevo."
    )
}

private fun mensajeServidor(e: HttpException): String? = try {
    val cuerpo = e.response()?.errorBody()?.string()
    if (cuerpo.isNullOrBlank()) null
    else Gson().fromJson(cuerpo, ErrorApi::class.java)?.error?.takeIf { it.isNotBlank() }
} catch (ex: Exception) {
    null
}
