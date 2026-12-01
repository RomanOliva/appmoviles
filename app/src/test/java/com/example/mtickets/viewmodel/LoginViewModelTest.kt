package com.example.mtickets.viewmodel

import com.example.mtickets.MainDispatcherRule
import com.example.mtickets.data.AuthRepositorio
import com.example.mtickets.data.Resultado
import com.example.mtickets.data.Rol
import com.example.mtickets.network.UsuarioSesion
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LoginViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val auth = mockk<AuthRepositorio>()
    private val usuario = UsuarioSesion(4, "Andrea Vidal", "Docente de Lenguaje", Rol.SOLICITANTE)

    @Test
    fun `login correcto entrega el usuario y quita el cargando`() {
        coEvery { auth.login("andrea@mpaz.test", "123456") } returns Resultado.Ok(usuario)
        val vm = LoginViewModel(auth)

        vm.ingresar("  andrea@mpaz.test ", "123456")

        assertEquals(usuario, vm.estado.value.usuario)
        assertFalse(vm.estado.value.cargando)
        assertEquals("", vm.estado.value.error)
    }

    @Test
    fun `credenciales incorrectas muestran el mensaje y no navegan`() {
        coEvery { auth.login(any(), any()) } returns Resultado.Error("Correo o contraseña incorrectos")
        val vm = LoginViewModel(auth)

        vm.ingresar("andrea@mpaz.test", "equivocada")

        assertEquals("Correo o contraseña incorrectos", vm.estado.value.error)
        assertNull(vm.estado.value.usuario)
        assertFalse(vm.estado.value.cargando)
    }

    @Test
    fun `datos invalidos no llaman al servidor`() {
        val vm = LoginViewModel(auth)

        vm.ingresar("sin-arroba", "123456")
        vm.ingresar("andrea@mpaz.test", "123")

        assertTrue(vm.estado.value.error.isNotEmpty())
        coVerify(exactly = 0) { auth.login(any(), any()) }
    }

    @Test
    fun `navegacionRealizada limpia el usuario para no navegar dos veces`() {
        coEvery { auth.login(any(), any()) } returns Resultado.Ok(usuario)
        val vm = LoginViewModel(auth)
        vm.ingresar("andrea@mpaz.test", "123456")

        vm.navegacionRealizada()

        assertNull(vm.estado.value.usuario)
    }

    @Test
    fun `limpiarError borra el mensaje`() {
        val vm = LoginViewModel(auth)
        vm.ingresar("", "")
        assertTrue(vm.estado.value.error.isNotEmpty())

        vm.limpiarError()

        assertEquals("", vm.estado.value.error)
    }

    @Test
    fun `validarLogin exige correo con arroba y clave de 6 o mas`() {
        assertTrue(validarLogin("a@b.cl", "123456"))
        assertFalse(validarLogin("ab.cl", "123456"))
        assertFalse(validarLogin("a@b.cl", "12345"))
        assertFalse(validarLogin("", ""))
    }
}
