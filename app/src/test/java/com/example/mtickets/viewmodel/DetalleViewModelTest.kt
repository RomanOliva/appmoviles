package com.example.mtickets.viewmodel

import com.example.mtickets.MainDispatcherRule
import com.example.mtickets.data.AuthRepositorio
import com.example.mtickets.data.Categoria
import com.example.mtickets.data.Estado
import com.example.mtickets.data.EvidenciaVista
import com.example.mtickets.data.Prioridad
import com.example.mtickets.data.Resultado
import com.example.mtickets.data.Rol
import com.example.mtickets.data.TicketsRepositorio
import com.example.mtickets.data.TipoEvidencia
import com.example.mtickets.data.Usuario
import com.example.mtickets.detalleTicket
import com.example.mtickets.network.UsuarioSesion
import com.example.mtickets.ticketVista
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DetalleViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val auth = mockk<AuthRepositorio>()
    private val repo = mockk<TicketsRepositorio>()

    private val solicitante = UsuarioSesion(4, "Andrea Vidal", "Docente", Rol.SOLICITANTE)
    private val admin = UsuarioSesion(1, "Carlos Rojas", "Encargado de TI", Rol.ADMINISTRADOR)
    private val responsable = UsuarioSesion(2, "Luis Pérez", "Auxiliar", Rol.RESPONSABLE)

    private fun crear(usuario: UsuarioSesion?, detalle: com.example.mtickets.data.DetalleTicket = detalleTicket(1)): DetalleViewModel {
        every { auth.sesionActual() } returns usuario
        coEvery { repo.detalle(1) } returns Resultado.Ok(detalle)
        coEvery { repo.categorias() } returns Resultado.Ok(listOf(Categoria(1, "Infraestructura")))
        coEvery { repo.responsables() } returns Resultado.Ok(
            listOf(Usuario(2, "Luis Pérez", "Auxiliar", "", "", Rol.RESPONSABLE))
        )
        return DetalleViewModel(auth, repo, 1)
    }

    @Test
    fun `carga el detalle del ticket al iniciar`() {
        val vm = crear(solicitante)

        assertEquals(1, vm.estado.value.detalle?.ticket?.id)
        assertFalse(vm.estado.value.cargando)
        assertEquals("", vm.estado.value.error)
    }

    @Test
    fun `sin sesion marca sesion vencida y no consulta el servidor`() {
        val vm = crear(null)

        assertTrue(vm.estado.value.sesionVencida)
        coVerify(exactly = 0) { repo.detalle(any()) }
    }

    @Test
    fun `si falla la carga muestra el error`() {
        every { auth.sesionActual() } returns solicitante
        coEvery { repo.detalle(1) } returns Resultado.Error("El ticket no existe")

        val vm = DetalleViewModel(auth, repo, 1)

        assertEquals("El ticket no existe", vm.estado.value.error)
        assertNull(vm.estado.value.detalle)
        assertFalse(vm.estado.value.cargando)
    }

    @Test
    fun `el administrador carga categorias y responsables pero el solicitante no`() {
        val vmAdmin = crear(admin)
        assertEquals(1, vmAdmin.estado.value.categorias.size)
        assertEquals(1, vmAdmin.estado.value.responsables.size)

        val vmSolicitante = crear(solicitante)
        assertTrue(vmSolicitante.estado.value.responsables.isEmpty())
    }

    @Test
    fun `descarga las fotos y las separa por tipo`() {
        val evidencias = listOf(
            EvidenciaVista(10, TipoEvidencia.PROBLEMA),
            EvidenciaVista(11, TipoEvidencia.SOLUCION)
        )
        coEvery { repo.descargarFoto(10) } returns Resultado.Ok("/cache/10.jpg")
        coEvery { repo.descargarFoto(11) } returns Resultado.Ok("/cache/11.jpg")

        val vm = crear(solicitante, detalleTicket(1, evidencias = evidencias))

        assertEquals(listOf("/cache/10.jpg"), vm.estado.value.rutasFotos(TipoEvidencia.PROBLEMA))
        assertEquals(listOf("/cache/11.jpg"), vm.estado.value.rutasFotos(TipoEvidencia.SOLUCION))
    }

    @Test
    fun `una foto que no se descarga no rompe la pantalla`() {
        coEvery { repo.descargarFoto(10) } returns Resultado.Error("sin conexión")

        val vm = crear(solicitante, detalleTicket(1, evidencias = listOf(EvidenciaVista(10, TipoEvidencia.PROBLEMA))))

        assertTrue(vm.estado.value.rutasFotos(TipoEvidencia.PROBLEMA).isEmpty())
        assertEquals("", vm.estado.value.error)
    }

    @Test
    fun `gestionar guarda y vuelve a pedir el detalle`() {
        val vm = crear(admin)
        coEvery { repo.gestionar(1, 1, Prioridad.ALTA, 2, Estado.ASIGNADO) } returns Resultado.Ok(ticketVista(1, Estado.ASIGNADO))

        vm.gestionar(1, Prioridad.ALTA, 2, Estado.ASIGNADO)

        coVerify { repo.gestionar(1, 1, Prioridad.ALTA, 2, Estado.ASIGNADO) }
        coVerify(exactly = 2) { repo.detalle(1) }
        assertEquals("Cambios guardados", vm.estado.value.mensaje)
        assertFalse(vm.estado.value.ocupado)
    }

    @Test
    fun `si el servidor rechaza una accion muestra su mensaje y no recarga`() {
        val vm = crear(admin)
        coEvery { repo.gestionar(any(), any(), any(), any(), any()) } returns
            Resultado.Error("Defina la prioridad antes de asignar el ticket")

        vm.gestionar(1, null, 2, Estado.ASIGNADO)

        assertEquals("Defina la prioridad antes de asignar el ticket", vm.estado.value.mensaje)
        coVerify(exactly = 1) { repo.detalle(1) }
        assertFalse(vm.estado.value.ocupado)
    }

    @Test
    fun `cerrar pide el estado CERRADO`() {
        val vm = crear(admin, detalleTicket(1, Estado.SOLUCIONADO))
        coEvery { repo.gestionar(any(), any(), any(), any(), any()) } returns Resultado.Ok(ticketVista(1, Estado.CERRADO))

        vm.cerrar(1, Prioridad.MEDIA, 2)

        coVerify { repo.gestionar(1, 1, Prioridad.MEDIA, 2, Estado.CERRADO) }
        assertEquals("Ticket cerrado", vm.estado.value.mensaje)
    }

    @Test
    fun `el responsable inicia el trabajo`() {
        val vm = crear(responsable, detalleTicket(1, Estado.ASIGNADO))
        coEvery { repo.iniciar(1) } returns Resultado.Ok(ticketVista(1, Estado.EN_PROCESO))

        vm.iniciar()

        coVerify { repo.iniciar(1) }
        assertEquals("Trabajo iniciado", vm.estado.value.mensaje)
    }

    @Test
    fun `solucionar sube las fotos de solucion antes de marcar el ticket`() {
        val vm = crear(responsable, detalleTicket(1, Estado.EN_PROCESO))
        coEvery { repo.subirFoto(1, TipoEvidencia.SOLUCION, any()) } returns Resultado.Ok(Unit)
        coEvery { repo.solucionar(1, any()) } returns Resultado.Ok(ticketVista(1, Estado.SOLUCIONADO))

        vm.solucionar("  Cambié el cable ", listOf("/tmp/s1.jpg"))

        coVerifyOrder {
            repo.subirFoto(1, TipoEvidencia.SOLUCION, "/tmp/s1.jpg")
            repo.solucionar(1, "Cambié el cable")
        }
        assertEquals("Ticket marcado como solucionado", vm.estado.value.mensaje)
    }

    @Test
    fun `solucionar avisa cuando una foto no se pudo subir`() {
        val vm = crear(responsable, detalleTicket(1, Estado.EN_PROCESO))
        coEvery { repo.subirFoto(any(), any(), any()) } returns Resultado.Error("falló")
        coEvery { repo.solucionar(1, any()) } returns Resultado.Ok(ticketVista(1, Estado.SOLUCIONADO))

        vm.solucionar("Cambié el cable", listOf("/tmp/s1.jpg", "/tmp/s2.jpg"))

        assertEquals("Ticket solucionado, pero 2 foto(s) no se pudieron subir", vm.estado.value.mensaje)
    }

    @Test
    fun `las acciones con texto vacio no llaman al servidor`() {
        val vm = crear(responsable, detalleTicket(1, Estado.EN_PROCESO))

        vm.solicitarMateriales("  ")
        vm.solucionar("", emptyList())
        vm.devolver(" ")
        vm.cancelar("")
        vm.rechazar("  ")
        vm.comentar("   ")

        coVerify(exactly = 0) { repo.solicitarMateriales(any(), any()) }
        coVerify(exactly = 0) { repo.solucionar(any(), any()) }
        coVerify(exactly = 0) { repo.devolver(any(), any()) }
        coVerify(exactly = 0) { repo.cancelar(any(), any()) }
        coVerify(exactly = 0) { repo.rechazar(any(), any()) }
        coVerify(exactly = 0) { repo.comentar(any(), any()) }
    }

    @Test
    fun `el solicitante cancela con motivo`() {
        val vm = crear(solicitante)
        coEvery { repo.cancelar(1, "Ya no hace falta") } returns Resultado.Ok(ticketVista(1, Estado.CANCELADO))

        vm.cancelar("  Ya no hace falta ")

        coVerify { repo.cancelar(1, "Ya no hace falta") }
        assertEquals("Ticket cancelado", vm.estado.value.mensaje)
    }

    @Test
    fun `el solicitante confirma y rechaza la solucion`() {
        val vm = crear(solicitante, detalleTicket(1, Estado.SOLUCIONADO))
        coEvery { repo.confirmar(1) } returns Resultado.Ok(ticketVista(1, Estado.CERRADO))
        coEvery { repo.rechazar(1, "Sigue fallando") } returns Resultado.Ok(ticketVista(1, Estado.EN_PROCESO))

        vm.confirmar()
        coVerify { repo.confirmar(1) }

        vm.rechazar("Sigue fallando")
        coVerify { repo.rechazar(1, "Sigue fallando") }
    }

    @Test
    fun `comentar recarga el detalle sin mostrar aviso`() {
        val vm = crear(solicitante)
        coEvery { repo.comentar(1, "Hola") } returns
            Resultado.Ok(com.example.mtickets.data.ComentarioVista(1, "Andrea", Rol.SOLICITANTE, "Hola", 0L))

        vm.comentar(" Hola ")

        coVerify { repo.comentar(1, "Hola") }
        coVerify(exactly = 2) { repo.detalle(1) }
        assertNull(vm.estado.value.mensaje)
    }

    @Test
    fun `un 401 en una accion marca la sesion vencida`() {
        val vm = crear(solicitante)
        coEvery { repo.confirmar(1) } returns Resultado.Error("Tu sesión venció.", sesionVencida = true)

        vm.confirmar()

        assertTrue(vm.estado.value.sesionVencida)
    }

    @Test
    fun `mensajeMostrado limpia el aviso y cerrarSesion delega en el repositorio`() {
        val vm = crear(solicitante)
        every { auth.cerrarSesion() } just Runs
        coEvery { repo.confirmar(1) } returns Resultado.Ok(ticketVista(1, Estado.CERRADO))
        vm.confirmar()
        assertTrue(vm.estado.value.mensaje != null)

        vm.mensajeMostrado()
        vm.cerrarSesion()

        assertNull(vm.estado.value.mensaje)
        verify { auth.cerrarSesion() }
    }
}
