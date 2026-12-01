package com.example.mtickets.network

import com.example.mtickets.data.AuthRepositorioRed
import com.example.mtickets.data.Estado
import com.example.mtickets.data.FiltrosTickets
import com.example.mtickets.data.Prioridad
import com.example.mtickets.data.Resultado
import com.example.mtickets.data.Rol
import com.example.mtickets.data.TicketsRepositorioRed
import com.example.mtickets.data.Usuario
import com.example.mtickets.Periodo
import com.example.mtickets.data.Categoria
import com.example.mtickets.data.Ubicacion
import com.example.mtickets.ticketDto
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.time.Instant

private fun errorHttp(codigo: Int, cuerpo: String = "{}") =
    HttpException(Response.error<Any>(codigo, cuerpo.toResponseBody("application/json".toMediaType())))

class AuthRepositorioRedTest {

    private val api = mockk<ApiUsuarios>()
    private val sesion = mockk<SesionStore>()
    private val repo = AuthRepositorioRed(api, sesion)

    @Test
    fun `login correcto guarda token y usuario`() = runTest {
        val dto = UsuarioDto(4, "Andrea Vidal", "Docente", "andrea@mpaz.test", Rol.SOLICITANTE, true)
        coEvery { api.login(LoginRequest("andrea@mpaz.test", "123456")) } returns LoginResponse("tok", "Bearer", dto)
        every { sesion.guardar(any(), any()) } just Runs

        val r = repo.login("andrea@mpaz.test", "123456")

        assertTrue(r is Resultado.Ok)
        verify { sesion.guardar("tok", UsuarioSesion(4, "Andrea Vidal", "Docente", Rol.SOLICITANTE)) }
    }

    @Test
    fun `login con 401 informa credenciales incorrectas y no guarda nada`() = runTest {
        coEvery { api.login(any()) } throws errorHttp(401)

        val r = repo.login("andrea@mpaz.test", "mala-clave")

        assertEquals(Resultado.Error("Correo o contraseña incorrectos"), r)
        verify(exactly = 0) { sesion.guardar(any(), any()) }
    }

    @Test
    fun `login sin red informa que no se pudo conectar`() = runTest {
        coEvery { api.login(any()) } throws IOException("timeout")

        val r = repo.login("andrea@mpaz.test", "123456")

        assertTrue(r is Resultado.Error)
        assertTrue((r as Resultado.Error).mensaje.startsWith("No se pudo conectar"))
        assertFalse(r.sesionVencida)
    }

    @Test
    fun `sesionActual y cerrarSesion delegan en el almacen`() {
        val u = UsuarioSesion(1, "Carlos", "TI", Rol.ADMINISTRADOR)
        every { sesion.usuario() } returns u
        every { sesion.cerrar() } just Runs

        assertEquals(u, repo.sesionActual())
        repo.cerrarSesion()

        verify { sesion.cerrar() }
    }
}

class TicketsRepositorioRedTest {

    private val api = mockk<ApiTickets>()
    private val apiUsuarios = mockk<ApiUsuarios>()
    private val repo = TicketsRepositorioRed(api, apiUsuarios)

    @Test
    fun `listar convierte el DTO del backend a la vista de la app`() = runTest {
        coEvery { api.listar(null, null, null, null, null, null) } returns listOf(ticketDto(7))

        val r = repo.listar(FiltrosTickets()) as Resultado.Ok

        val t = r.valor.single()
        assertEquals(7, t.id)
        assertEquals("Proyector y audiovisual", t.categoria)
        assertEquals("", t.detalleUbicacion)
        assertEquals(Estado.PENDIENTE, t.estado)
        assertEquals(Instant.parse("2026-11-30T12:00:00Z").toEpochMilli(), t.fechaCreacion)
    }

    @Test
    fun `listar envia los filtros como parametros`() = runTest {
        coEvery { api.listar("ASIGNADO", "ALTA", 3L, 5L, "SIETE_DIAS", null) } returns emptyList()
        val filtros = FiltrosTickets(
            estado = Estado.ASIGNADO,
            prioridad = Prioridad.ALTA,
            categoria = Categoria(3, "Computación"),
            ubicacion = Ubicacion(5, "Biblioteca"),
            periodo = Periodo.SIETE_DIAS
        )

        repo.listar(filtros)

        coVerify { api.listar("ASIGNADO", "ALTA", 3L, 5L, "SIETE_DIAS", null) }
    }

    @Test
    fun `listar filtra por responsable en la app`() = runTest {
        coEvery { api.listar(any(), any(), any(), any(), any(), any()) } returns
                listOf(ticketDto(1, responsableId = 2), ticketDto(2, responsableId = 3), ticketDto(3))
        val filtros = FiltrosTickets(responsable = Usuario(2, "Luis", "Aux", "", "", Rol.RESPONSABLE))

        val r = repo.listar(filtros) as Resultado.Ok

        assertEquals(listOf(1), r.valor.map { it.id })
    }

    @Test
    fun `un 401 en la lista marca sesion vencida`() = runTest {
        coEvery { api.listar(any(), any(), any(), any(), any(), any()) } throws errorHttp(401)

        val r = repo.listar(FiltrosTickets()) as Resultado.Error

        assertTrue(r.sesionVencida)
    }

    @Test
    fun `un 403 muestra el mensaje que envia el backend`() = runTest {
        coEvery { api.categorias() } throws errorHttp(403, """{"status":403,"error":"Solo el administrador"}""")

        val r = repo.categorias() as Resultado.Error

        assertEquals("Solo el administrador", r.mensaje)
        assertFalse(r.sesionVencida)
    }

    @Test
    fun `un error 500 sin cuerpo usa un mensaje generico`() = runTest {
        coEvery { api.ubicaciones() } throws errorHttp(500, "")

        val r = repo.ubicaciones() as Resultado.Error

        assertTrue(r.mensaje.contains("500"))
    }

    @Test
    fun `categorias y ubicaciones se convierten a los modelos de la app`() = runTest {
        coEvery { api.categorias() } returns listOf(CatalogoDto(1, "Electricidad"))
        coEvery { api.ubicaciones() } returns listOf(CatalogoDto(2, "Patio"))

        assertEquals(listOf(Categoria(1, "Electricidad")), (repo.categorias() as Resultado.Ok).valor)
        assertEquals(listOf(Ubicacion(2, "Patio")), (repo.ubicaciones() as Resultado.Ok).valor)
    }

    @Test
    fun `responsables viene del servicio de usuarios`() = runTest {
        coEvery { apiUsuarios.responsables() } returns
                listOf(ResponsableDto(2, "Luis Pérez", null, Rol.RESPONSABLE, true))

        val r = repo.responsables() as Resultado.Ok

        assertEquals("Luis Pérez", r.valor.single().nombre)
        assertEquals("", r.valor.single().cargo)
    }

    @Test
    fun `crear categoria envia el nombre sin espacios y devuelve el modelo`() = runTest {
        coEvery { api.crearCategoria(NombreRequest("Seguridad")) } returns CatalogoDto(9, "Seguridad")

        val r = repo.crearCategoria("  Seguridad ") as Resultado.Ok

        assertEquals(Categoria(9, "Seguridad"), r.valor)
    }

    @Test
    fun `actualizar categoria usa el id en la ruta`() = runTest {
        coEvery { api.actualizarCategoria(3L, NombreRequest("Aseo")) } returns CatalogoDto(3, "Aseo")

        val r = repo.actualizarCategoria(3, "Aseo") as Resultado.Ok

        assertEquals(Categoria(3, "Aseo"), r.valor)
    }

    @Test
    fun `eliminar categoria en uso devuelve el mensaje 409 del backend`() = runTest {
        coEvery { api.eliminarCategoria(3L) } throws
                errorHttp(409, """{"status":409,"error":"No se puede eliminar: hay tickets que usan esta categoría"}""")

        val r = repo.eliminarCategoria(3) as Resultado.Error

        assertEquals("No se puede eliminar: hay tickets que usan esta categoría", r.mensaje)
    }

    @Test
    fun `eliminar categoria correcto devuelve Ok`() = runTest {
        coEvery { api.eliminarCategoria(3L) } returns Unit

        assertEquals(Resultado.Ok(Unit), repo.eliminarCategoria(3))
    }

    @Test
    fun `crear actualizar y eliminar ubicacion usan sus endpoints`() = runTest {
        coEvery { api.crearUbicacion(NombreRequest("Gimnasio")) } returns CatalogoDto(5, "Gimnasio")
        coEvery { api.actualizarUbicacion(5L, NombreRequest("Cancha")) } returns CatalogoDto(5, "Cancha")
        coEvery { api.eliminarUbicacion(5L) } returns Unit

        assertEquals(Ubicacion(5, "Gimnasio"), (repo.crearUbicacion("Gimnasio") as Resultado.Ok).valor)
        assertEquals(Ubicacion(5, "Cancha"), (repo.actualizarUbicacion(5, "Cancha") as Resultado.Ok).valor)
        assertEquals(Resultado.Ok(Unit), repo.eliminarUbicacion(5))
    }

    @Test
    fun `un error al crear ubicacion o categoria se propaga`() = runTest {
        coEvery { api.crearUbicacion(any()) } throws errorHttp(409, """{"status":409,"error":"Ya existe una ubicación con ese nombre"}""")
        coEvery { api.crearCategoria(any()) } throws IOException("sin red")
        coEvery { api.actualizarUbicacion(any(), any()) } throws errorHttp(404, """{"status":404,"error":"La ubicación no existe"}""")
        coEvery { api.actualizarCategoria(any(), any()) } throws errorHttp(401)

        assertEquals("Ya existe una ubicación con ese nombre", (repo.crearUbicacion("Patio") as Resultado.Error).mensaje)
        assertTrue((repo.crearCategoria("Aseo") as Resultado.Error).mensaje.startsWith("No se pudo conectar"))
        assertEquals("La ubicación no existe", (repo.actualizarUbicacion(1, "X") as Resultado.Error).mensaje)
        assertTrue((repo.actualizarCategoria(1, "X") as Resultado.Error).sesionVencida)
    }
}
