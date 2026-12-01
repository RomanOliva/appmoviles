package com.example.mtickets.network

import android.content.Context
import android.content.SharedPreferences
import com.example.mtickets.data.Rol
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SesionPrefsTest {

    private val editor = mockk<SharedPreferences.Editor>()
    private val prefs = mockk<SharedPreferences>()
    private val contexto = mockk<Context>()

    private val sesion: SesionPrefs

    init {
        every { contexto.getSharedPreferences("sesion_mtickets", Context.MODE_PRIVATE) } returns prefs
        every { prefs.edit() } returns editor
        every { editor.putString(any(), any()) } returns editor
        every { editor.putInt(any(), any()) } returns editor
        every { editor.clear() } returns editor
        every { editor.apply() } just Runs
        sesion = SesionPrefs(contexto)
    }

    private fun guardado(id: Int = 4, rol: String? = "SOLICITANTE", token: String? = "tok") {
        every { prefs.getString("token", null) } returns token
        every { prefs.getInt("id", -1) } returns id
        every { prefs.getString("rol", null) } returns rol
        every { prefs.getString("nombre", "") } returns "Andrea Vidal"
        every { prefs.getString("cargo", "") } returns "Docente"
    }

    @Test
    fun `token devuelve el guardado`() {
        every { prefs.getString("token", null) } returns "abc"
        assertEquals("abc", sesion.token())
    }

    @Test
    fun `usuario devuelve los datos guardados`() {
        guardado()
        assertEquals(UsuarioSesion(4, "Andrea Vidal", "Docente", Rol.SOLICITANTE), sesion.usuario())
    }

    @Test
    fun `sin id guardado no hay usuario`() {
        guardado(id = -1)
        assertNull(sesion.usuario())
    }

    @Test
    fun `sin token no hay usuario`() {
        guardado(token = null)
        assertNull(sesion.usuario())
    }

    @Test
    fun `un rol desconocido o ausente no genera usuario`() {
        guardado(rol = "INVENTADO")
        assertNull(sesion.usuario())
        guardado(rol = null)
        assertNull(sesion.usuario())
    }

    @Test
    fun `guardar escribe token y datos del usuario`() {
        sesion.guardar("tok", UsuarioSesion(1, "Carlos Rojas", "TI", Rol.ADMINISTRADOR))

        verify { editor.putString("token", "tok") }
        verify { editor.putInt("id", 1) }
        verify { editor.putString("nombre", "Carlos Rojas") }
        verify { editor.putString("cargo", "TI") }
        verify { editor.putString("rol", "ADMINISTRADOR") }
        verify { editor.apply() }
    }

    @Test
    fun `cerrar borra todo lo guardado`() {
        sesion.cerrar()

        verify { editor.clear() }
        verify { editor.apply() }
    }
}
