package com.example.mtickets.network

import com.example.mtickets.data.ClimaRepositorioRed
import com.example.mtickets.data.Resultado
import com.example.mtickets.data.aClima
import com.example.mtickets.data.descripcionClima
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

private fun respuesta(
    actual: ClimaActualDto? = ClimaActualDto(21.6, 45, 9.5, 1),
    diario: ClimaDiarioDto? = ClimaDiarioDto(
        time = listOf("2026-11-30", "2026-12-01"),
        codigo = listOf(0, 61),
        maxima = listOf(29.0, 24.5),
        minima = listOf(11.0, 10.2),
        probLluvia = listOf(0, 70)
    )
) = ClimaRespuestaDto(actual, diario)

class ClimaTest {

    @Test
    fun `los codigos WMO se traducen a texto en español`() {
        assertEquals("Despejado", descripcionClima(0))
        assertEquals("Parcialmente nublado", descripcionClima(2))
        assertEquals("Nublado", descripcionClima(3))
        assertEquals("Niebla", descripcionClima(45))
        assertEquals("Llovizna", descripcionClima(53))
        assertEquals("Lluvia", descripcionClima(63))
        assertEquals("Nieve", descripcionClima(73))
        assertEquals("Chubascos", descripcionClima(81))
        assertEquals("Nevazón", descripcionClima(85))
        assertEquals("Tormenta eléctrica", descripcionClima(95))
        assertEquals("Sin información", descripcionClima(null))
        assertEquals("Sin información", descripcionClima(1234))
    }

    @Test
    fun `la respuesta de Open-Meteo se convierte al modelo de la app`() {
        val clima = respuesta().aClima()!!

        assertEquals(21.6, clima.actual.temperatura, 0.001)
        assertEquals(45, clima.actual.humedad)
        assertEquals("Parcialmente nublado", clima.actual.descripcion)
        assertEquals(2, clima.dias.size)
        assertEquals("Lluvia", clima.dias[1].descripcion)
        assertEquals(70, clima.dias[1].probLluvia)
        assertEquals(10.2, clima.dias[1].minima, 0.001)
    }

    @Test
    fun `sin bloque actual o diario la respuesta es invalida`() {
        assertNull(respuesta(actual = null).aClima())
        assertNull(respuesta(diario = null).aClima())
        assertNull(respuesta(diario = ClimaDiarioDto(null, null, null, null, null)).aClima())
        assertNull(respuesta(actual = ClimaActualDto(null, null, null, null)).aClima())
    }

    @Test
    fun `los dias sin temperaturas se omiten`() {
        val diario = ClimaDiarioDto(
            time = listOf("2026-11-30", "2026-12-01"),
            codigo = listOf(0, 0),
            maxima = listOf(null, 25.0),
            minima = listOf(10.0, 12.0),
            probLluvia = null
        )

        val clima = respuesta(diario = diario).aClima()!!

        assertEquals(listOf("2026-12-01"), clima.dias.map { it.fecha })
        assertEquals(0, clima.dias.single().probLluvia)
    }

    @Test
    fun `el repositorio devuelve el clima de Santiago`() = runTest {
        val api = mockk<ApiClima>()
        coEvery {
            api.pronostico(
                ClimaRepositorioRed.LATITUD_SANTIAGO, ClimaRepositorioRed.LONGITUD_SANTIAGO,
                ClimaRepositorioRed.CAMPOS_ACTUAL, ClimaRepositorioRed.CAMPOS_DIARIOS,
                ClimaRepositorioRed.ZONA, ClimaRepositorioRed.DIAS
            )
        } returns respuesta()

        val r = ClimaRepositorioRed(api).santiago()

        assertTrue(r is Resultado.Ok)
        assertEquals(2, (r as Resultado.Ok).valor.dias.size)
    }

    @Test
    fun `una respuesta incompleta se informa como error`() = runTest {
        val api = mockk<ApiClima>()
        coEvery { api.pronostico(any(), any(), any(), any(), any(), any()) } returns respuesta(actual = null)

        val r = ClimaRepositorioRed(api).santiago()

        assertEquals(Resultado.Error("El servicio del clima respondió con datos incompletos"), r)
    }

    @Test
    fun `sin internet el repositorio informa que no se pudo conectar`() = runTest {
        val api = mockk<ApiClima>()
        coEvery { api.pronostico(any(), any(), any(), any(), any(), any()) } throws IOException("sin red")

        val r = ClimaRepositorioRed(api).santiago() as Resultado.Error

        assertTrue(r.mensaje.startsWith("No se pudo conectar"))
    }
}
