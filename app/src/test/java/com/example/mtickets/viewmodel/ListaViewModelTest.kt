package com.example.mtickets.viewmodel

import com.example.mtickets.MainDispatcherRule
import com.example.mtickets.data.AuthRepositorio
import com.example.mtickets.data.Categoria
import com.example.mtickets.data.Estado
import com.example.mtickets.data.FiltrosTickets
import com.example.mtickets.data.Resultado
import com.example.mtickets.data.Rol
import com.example.mtickets.data.TicketsRepositorio
import com.example.mtickets.data.Ubicacion
import com.example.mtickets.data.Usuario
import com.example.mtickets.network.UsuarioSesion
import com.example.mtickets.ticketVista
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ListaViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val auth = mockk<AuthRepositorio>()
    private val repo = mockk<TicketsRepositorio>()

    private val solicitante = UsuarioSesion(4, "Andrea Vidal", "Docente", Rol.SOLICITANTE)
    private val admin = UsuarioSesion(1, "Carlos Rojas", "Encargado de TI", Rol.ADMINISTRADOR)

    @Test
    fun `solicitante carga sus tickets y no pide catalogos`() {
        every { auth.sesionActual() } returns solicitante
        coEvery { repo.listar(any()) } returns Resultado.Ok(listOf(ticketVista(1), ticketVista(2)))

        val vm = ListaViewModel(auth, repo)
        vm.recargar()

        assertEquals(2, vm.estado.value.tickets.size)
        assertFalse(vm.estado.value.cargando)
        coVerify(exactly = 0) { repo.categorias() }
    }

    @Test
    fun `administrador carga catalogos y responsables al iniciar`() {
        every { auth.sesionActual() } returns admin
        coEvery { repo.categorias() } returns Resultado.Ok(listOf(Categoria(1, "Electricidad")))
        coEvery { repo.ubicaciones() } returns Resultado.Ok(listOf(Ubicacion(1, "Biblioteca")))
        coEvery { repo.responsables() } returns
                Resultado.Ok(listOf(Usuario(2, "Luis Pérez", "Auxiliar", "", "", Rol.RESPONSABLE)))

        val vm = ListaViewModel(auth, repo)

        assertEquals(1, vm.estado.value.categorias.size)
        assertEquals("Biblioteca", vm.estado.value.ubicaciones.first().nombre)
        assertEquals("Luis Pérez", vm.estado.value.responsables.first().nombre)
    }

    @Test
    fun `error de red deja el mensaje y conserva la sesion`() {
        every { auth.sesionActual() } returns solicitante
        coEvery { repo.listar(any()) } returns Resultado.Error("No se pudo conectar con el servidor.")

        val vm = ListaViewModel(auth, repo)
        vm.recargar()

        assertEquals("No se pudo conectar con el servidor.", vm.estado.value.error)
        assertFalse(vm.estado.value.cargando)
        assertFalse(vm.estado.value.sesionVencida)
    }

    @Test
    fun `un 401 marca la sesion como vencida`() {
        every { auth.sesionActual() } returns solicitante
        coEvery { repo.listar(any()) } returns Resultado.Error("Tu sesión venció.", sesionVencida = true)

        val vm = ListaViewModel(auth, repo)
        vm.recargar()

        assertTrue(vm.estado.value.sesionVencida)
    }

    @Test
    fun `sin sesion guardada pide volver al login y no llama al servidor`() {
        every { auth.sesionActual() } returns null

        val vm = ListaViewModel(auth, repo)
        vm.recargar()

        assertTrue(vm.estado.value.sesionVencida)
        coVerify(exactly = 0) { repo.listar(any()) }
    }

    @Test
    fun `cambiar filtros vuelve a consultar con esos filtros`() {
        every { auth.sesionActual() } returns solicitante
        coEvery { repo.listar(any()) } returns Resultado.Ok(emptyList())
        val vm = ListaViewModel(auth, repo)

        vm.cambiarFiltros(FiltrosTickets(estado = Estado.ASIGNADO))

        coVerify { repo.listar(match { it.estado == Estado.ASIGNADO }) }
        assertEquals(Estado.ASIGNADO, vm.estado.value.filtros.estado)
    }

    @Test
    fun `cerrar sesion borra la sesion guardada`() {
        every { auth.sesionActual() } returns solicitante
        every { auth.cerrarSesion() } just Runs
        val vm = ListaViewModel(auth, repo)

        vm.cerrarSesion()

        verify { auth.cerrarSesion() }
    }
}
