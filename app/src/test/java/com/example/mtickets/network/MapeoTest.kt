package com.example.mtickets.network

import com.example.mtickets.data.isoAMillis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MapeoTest {

    @Test
    fun `fecha ISO valida se convierte a milisegundos`() {
        assertEquals(1_767_225_600_000L, isoAMillis("2026-01-01T00:00:00Z"))
    }

    @Test
    fun `null o texto invalido devuelven null`() {
        assertNull(isoAMillis(null))
        assertNull(isoAMillis("ayer"))
    }
}
