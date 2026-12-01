package com.example.mtickets.viewmodel

import com.example.mtickets.MainDispatcherRule
import com.example.mtickets.data.AuthRepositorio
import com.example.mtickets.data.Categoria
import com.example.mtickets.data.Resultado
import com.example.mtickets.data.Rol
import com.example.mtickets.data.TicketsRepositorio
import com.example.mtickets.data.TipoEvidencia
import com.example.mtickets.data.Ubicacion
import com.example.mtickets.network.UsuarioSesion
import com.example.mtickets.ticketVista
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CrearTicketViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val auth = mockk<AuthRepositorio>()
    private val repo = mockk<TicketsRepositorio>()
    private val solicitante = UsuarioSesion(4, "Andrea Vidal", "Docente", Rol.SOLICITANTE)

    private val categorias = listOf(Categoria(1, "Infraestructura"), Categoria(2, "Tecnología"))
    private val ubicaciones = listOf(Ubicacion(1, "Biblioteca"))

    private fun conCatalogos() {
        every { auth.sesionActual() } returns solicitante
        coEvery { repo.categorias() } returns Resultado.Ok(categorias)
        coEvery { repo.ubicaciones() } returns Resultado.Ok(ubicaciones)
    }

    @Test
    fun `al iniciar carga categorias y ubicaciones`() {
        conCatalogos()

        val vm = CrearTicketViewModel(auth, repo)

        assertEquals(categorias, vm.estado.value.categorias)
        assertEquals(ubicaciones, vm.estado.value.ubicaciones)
        assertFalse(vm.estado.value.cargandoCatalogos)
        assertEquals("", vm.estado.value.error)
    }

    @Test
    fun `sin sesion marca sesion vencida y no pide catalogos`() {
        every { auth.sesionActual() } returns null

        val vm = CrearTicketViewModel(auth, repo)

        assertTrue(vm.estado.value.sesionVencida)
        coVerify(exactly = 0) { repo.categorias() }
    }

    @Test
    fun `si fallan los catalogos muestra el error y permite reintentar`() {
        every { auth.sesionActual() } returns solicitante
        coEvery { repo.categorias() } returns Resultado.Error("No se pudo conectar con el servidor")
        coEvery { repo.ubicaciones() } returns Resultado.Ok(ubicaciones)
        val vm = CrearTicketViewModel(auth, repo)
        assertEquals("No se pudo conectar con el servidor", vm.estado.value.error)
        assertTrue(vm.estado.value.categorias.isEmpty())

        coEvery { repo.categorias() } returns Resultado.Ok(categorias)
        vm.cargarCatalogos()

        assertEquals("", vm.estado.value.error)
        assertEquals(categorias, vm.estado.value.categorias)
    }

    @Test
    fun `enviar crea el ticket y sube las fotos como PROBLEMA`() {
        conCatalogos()
        coEvery { repo.crear(any(), any(), any(), any(), any()) } returns Resultado.Ok(ticketVista(7))
        coEvery { repo.subirFoto(any(), any(), any()) } returns Resultado.Ok(Unit)
        val vm = CrearTicketViewModel(auth, repo)

        vm.enviar("  Proyector roto ", " No da imagen desde ayer ", 2, 1, " segundo piso ", listOf("/tmp/a.jpg", "/tmp/b.jpg"))

        coVerify { repo.crear("Proyector roto", "No da imagen desde ayer", 2, 1, "segundo piso") }
        coVerify { repo.subirFoto(7, TipoEvidencia.PROBLEMA, "/tmp/a.jpg") }
        coVerify { repo.subirFoto(7, TipoEvidencia.PROBLEMA, "/tmp/b.jpg") }
        assertEquals("MP-0007", vm.estado.value.codigoCreado)
        assertEquals(0, vm.estado.value.fotosNoSubidas)
        assertFalse(vm.estado.value.enviando)
    }

    @Test
    fun `si una foto falla el ticket queda creado y se cuenta la foto no subida`() {
        conCatalogos()
        coEvery { repo.crear(any(), any(), any(), any(), any()) } returns Resultado.Ok(ticketVista(3))
        coEvery { repo.subirFoto(3, any(), "/tmp/a.jpg") } returns Resultado.Ok(Unit)
        coEvery { repo.subirFoto(3, any(), "/tmp/b.jpg") } returns Resultado.Error("Máximo 4 fotos por tipo")
        val vm = CrearTicketViewModel(auth, repo)

        vm.enviar("Proyector roto", "No da imagen desde ayer", 2, 1, "", listOf("/tmp/a.jpg", "/tmp/b.jpg"))

        assertEquals("MP-0003", vm.estado.value.codigoCreado)
        assertEquals(1, vm.estado.value.fotosNoSubidas)
    }

    @Test
    fun `enviar con datos invalidos no llama al servidor`() {
        conCatalogos()
        val vm = CrearTicketViewModel(auth, repo)

        vm.enviar("Hola", "corta", null, 1, "", emptyList())

        coVerify(exactly = 0) { repo.crear(any(), any(), any(), any(), any()) }
        assertTrue(vm.estado.value.error.isNotBlank())
        assertNull(vm.estado.value.codigoCreado)
    }

    @Test
    fun `si el servidor rechaza la creacion muestra el mensaje y no sube fotos`() {
        conCatalogos()
        coEvery { repo.crear(any(), any(), any(), any(), any()) } returns Resultado.Error("La categoría no existe")
        val vm = CrearTicketViewModel(auth, repo)

        vm.enviar("Proyector roto", "No da imagen desde ayer", 2, 1, "", listOf("/tmp/a.jpg"))

        assertEquals("La categoría no existe", vm.estado.value.error)
        assertNull(vm.estado.value.codigoCreado)
        assertFalse(vm.estado.value.enviando)
        coVerify(exactly = 0) { repo.subirFoto(any(), any(), any()) }
    }

    @Test
    fun `un 401 al crear marca la sesion vencida`() {
        conCatalogos()
        coEvery { repo.crear(any(), any(), any(), any(), any()) } returns
            Resultado.Error("Tu sesión venció. Ingresa nuevamente.", sesionVencida = true)
        val vm = CrearTicketViewModel(auth, repo)

        vm.enviar("Proyector roto", "No da imagen desde ayer", 2, 1, "", emptyList())

        assertTrue(vm.estado.value.sesionVencida)
    }

    @Test
    fun `validarTicket exige titulo descripcion categoria y ubicacion`() {
        assertTrue(validarTicket("Título", "Descripción larga", 1, 1))
        assertFalse(validarTicket("Hola", "Descripción larga", 1, 1))
        assertFalse(validarTicket("Título", "corta", 1, 1))
        assertFalse(validarTicket("Título", "Descripción larga", null, 1))
        assertFalse(validarTicket("Título", "Descripción larga", 1, null))
    }
}
