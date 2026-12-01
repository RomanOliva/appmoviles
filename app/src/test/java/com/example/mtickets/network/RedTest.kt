package com.example.mtickets.network

import android.content.Context
import android.content.SharedPreferences
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Test
import java.io.File

class RedTest {

    @Test
    fun `Red arma los repositorios una sola vez`() {
        val prefs = mockk<SharedPreferences>(relaxed = true)
        val contexto = mockk<Context>()
        every { contexto.applicationContext } returns contexto
        every { contexto.getSharedPreferences(any(), any()) } returns prefs
        every { contexto.cacheDir } returns File(System.getProperty("java.io.tmpdir"))

        val primero = Red.obtener(contexto)
        val segundo = Red.obtener(contexto)

        assertNotNull(primero.auth)
        assertNotNull(primero.tickets)
        assertNotNull(primero.clima)
        assertSame(primero, segundo)
    }

    @Test
    fun `las direcciones de los servicios terminan en barra`() {
        listOf(ApiConfig.URL_USUARIOS, ApiConfig.URL_TICKETS, ApiConfig.URL_CLIMA).forEach {
            org.junit.Assert.assertTrue("$it debe terminar en /", it.endsWith("/"))
            org.junit.Assert.assertTrue("$it debe usar https", it.startsWith("https://"))
        }
    }
}
