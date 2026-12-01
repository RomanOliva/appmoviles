package com.example.mtickets.data

import com.example.mtickets.network.ApiClima
import com.example.mtickets.network.ClimaRespuestaDto

data class ClimaActual(
    val temperatura: Double,
    val humedad: Int,
    val viento: Double,
    val descripcion: String
)

data class ClimaDia(
    val fecha: String,
    val descripcion: String,
    val maxima: Double,
    val minima: Double,
    val probLluvia: Int
)

data class Clima(val actual: ClimaActual, val dias: List<ClimaDia>)

fun descripcionClima(codigo: Int?): String = when (codigo) {
    0 -> "Despejado"
    1, 2 -> "Parcialmente nublado"
    3 -> "Nublado"
    45, 48 -> "Niebla"
    51, 53, 55, 56, 57 -> "Llovizna"
    61, 63, 65, 66, 67 -> "Lluvia"
    71, 73, 75, 77 -> "Nieve"
    80, 81, 82 -> "Chubascos"
    85, 86 -> "Nevazón"
    95, 96, 99 -> "Tormenta eléctrica"
    else -> "Sin información"
}

fun ClimaRespuestaDto.aClima(): Clima? {
    val a = current ?: return null
    val d = daily ?: return null
    val fechas = d.time ?: return null
    val actual = ClimaActual(
        temperatura = a.temperatura ?: return null,
        humedad = a.humedad ?: 0,
        viento = a.viento ?: 0.0,
        descripcion = descripcionClima(a.codigo)
    )
    val dias = fechas.indices.mapNotNull { i ->
        val max = d.maxima?.getOrNull(i) ?: return@mapNotNull null
        val min = d.minima?.getOrNull(i) ?: return@mapNotNull null
        ClimaDia(
            fecha = fechas[i],
            descripcion = descripcionClima(d.codigo?.getOrNull(i)),
            maxima = max,
            minima = min,
            probLluvia = d.probLluvia?.getOrNull(i) ?: 0
        )
    }
    return Clima(actual, dias)
}

interface ClimaRepositorio {
    suspend fun santiago(): Resultado<Clima>
}

class ClimaRepositorioRed(private val api: ApiClima) : ClimaRepositorio {

    companion object {
        const val LATITUD_SANTIAGO = -33.4489
        const val LONGITUD_SANTIAGO = -70.6693
        const val CAMPOS_ACTUAL = "temperature_2m,relative_humidity_2m,wind_speed_10m,weather_code"
        const val CAMPOS_DIARIOS = "weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max"
        const val ZONA = "America/Santiago"
        const val DIAS = 5
    }

    override suspend fun santiago(): Resultado<Clima> =
        when (val r = llamar {
            api.pronostico(LATITUD_SANTIAGO, LONGITUD_SANTIAGO, CAMPOS_ACTUAL, CAMPOS_DIARIOS, ZONA, DIAS)
        }) {
            is Resultado.Ok -> r.valor.aClima()?.let { Resultado.Ok(it) }
                ?: Resultado.Error("El servicio del clima respondió con datos incompletos")
            is Resultado.Error -> r
        }
}
