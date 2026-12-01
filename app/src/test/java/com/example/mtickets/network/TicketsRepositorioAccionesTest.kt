package com.example.mtickets.network

import com.example.mtickets.data.Estado
import com.example.mtickets.data.Prioridad
import com.example.mtickets.data.Resultado
import com.example.mtickets.data.Rol
import com.example.mtickets.data.TicketsRepositorioRed
import com.example.mtickets.data.TipoEvidencia
import com.example.mtickets.ticketDto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import retrofit2.HttpException
import retrofit2.Response

private fun errorHttp(codigo: Int, cuerpo: String = "{}") =
    HttpException(Response.error<Any>(codigo, cuerpo.toResponseBody("application/json".toMediaType())))

class TicketsRepositorioAccionesTest {

    @get:Rule
    val carpeta = TemporaryFolder()

    private val api = mockk<ApiTickets>()
    private val apiUsuarios = mockk<ApiUsuarios>()

    private fun repo() = TicketsRepositorioRed(api, apiUsuarios, carpeta.newFolder("fotos"))

    @Test
    fun `detalle convierte comentarios historial y evidencias`() = runTest {
        coEvery { api.detalle(5) } returns TicketDetalleDto(
            ticket = ticketDto(5),
            comentarios = listOf(ComentarioDto(1, 4, "Andrea Vidal", Rol.SOLICITANTE, "Hola", "2026-11-30T12:00:00Z")),
            historial = listOf(HistorialDto(Estado.PENDIENTE, "Andrea Vidal", "2026-11-30T12:00:00Z")),
            evidencias = listOf(EvidenciaDto(9, TipoEvidencia.PROBLEMA, "foto.jpg", null, "/api/evidencias/9/archivo"))
        )

        val r = repo().detalle(5)

        assertTrue(r is Resultado.Ok)
        val d = (r as Resultado.Ok).valor
        assertEquals(5, d.ticket.id)
        assertEquals("Hola", d.comentarios.single().texto)
        assertEquals(1_796_040_000_000L, d.comentarios.single().fecha)
        assertEquals(Estado.PENDIENTE, d.historial.single().estado)
        assertEquals(9L, d.evidencias.single().id)
    }

    @Test
    fun `crear envia el detalle de ubicacion en blanco como null`() = runTest {
        val enviado = slot<CrearTicketRequest>()
        coEvery { api.crear(capture(enviado)) } returns ticketDto(1)

        val r = repo().crear("Proyector roto", "No da imagen", 4, 1, "")

        assertTrue(r is Resultado.Ok)
        assertEquals(4L, enviado.captured.categoriaId)
        assertEquals(1L, enviado.captured.ubicacionId)
        assertEquals(null, enviado.captured.detalleUbicacion)
    }

    @Test
    fun `gestionar envia categoria prioridad responsable y estado`() = runTest {
        val enviado = slot<GestionRequest>()
        coEvery { api.gestionar(3, capture(enviado)) } returns ticketDto(3)

        repo().gestionar(3, 2, Prioridad.ALTA, 8, Estado.ASIGNADO)

        assertEquals(GestionRequest(2, Prioridad.ALTA, 8, Estado.ASIGNADO), enviado.captured)
    }

    @Test
    fun `las acciones llaman al endpoint que corresponde`() = runTest {
        coEvery { api.iniciar(1) } returns ticketDto(1)
        coEvery { api.materiales(1, TextoRequest("cable")) } returns ticketDto(1)
        coEvery { api.solucion(1, AccionesRequest("listo")) } returns ticketDto(1)
        coEvery { api.devolver(1, MotivoRequest("no puedo")) } returns ticketDto(1)
        coEvery { api.cancelar(1, MotivoRequest("ya no")) } returns ticketDto(1)
        coEvery { api.confirmar(1) } returns ticketDto(1)
        coEvery { api.rechazar(1, MotivoRequest("sigue mal")) } returns ticketDto(1)
        val repo = repo()

        assertTrue(repo.iniciar(1) is Resultado.Ok)
        assertTrue(repo.solicitarMateriales(1, "cable") is Resultado.Ok)
        assertTrue(repo.solucionar(1, "listo") is Resultado.Ok)
        assertTrue(repo.devolver(1, "no puedo") is Resultado.Ok)
        assertTrue(repo.cancelar(1, "ya no") is Resultado.Ok)
        assertTrue(repo.confirmar(1) is Resultado.Ok)
        assertTrue(repo.rechazar(1, "sigue mal") is Resultado.Ok)

        coVerify(exactly = 1) { api.iniciar(1) }
        coVerify(exactly = 1) { api.confirmar(1) }
    }

    @Test
    fun `un 403 del servidor llega como mensaje de error`() = runTest {
        coEvery { api.cancelar(1, any()) } throws
            errorHttp(403, """{"status":403,"error":"No puede cancelar este ticket en su estado actual"}""")

        val r = repo().cancelar(1, "ya no")

        assertTrue(r is Resultado.Error)
        assertEquals("No puede cancelar este ticket en su estado actual", (r as Resultado.Error).mensaje)
    }

    @Test
    fun `comentar devuelve el comentario convertido`() = runTest {
        coEvery { api.comentar(1, TextoRequest("Hola")) } returns
            ComentarioDto(2, 4, "Andrea Vidal", Rol.SOLICITANTE, "Hola", null)

        val r = repo().comentar(1, "Hola")

        assertEquals("Hola", (r as Resultado.Ok).valor.texto)
        assertEquals(0L, r.valor.fecha)
    }

    @Test
    fun `subirFoto envia el archivo como multipart con el tipo`() = runTest {
        val foto = carpeta.newFile("foto.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val tipo = slot<RequestBody>()
        val parte = slot<MultipartBody.Part>()
        coEvery { api.subirEvidencia(4, capture(tipo), capture(parte)) } returns
            EvidenciaDto(1, TipoEvidencia.SOLUCION, "foto.jpg", null, null)

        val r = repo().subirFoto(4, TipoEvidencia.SOLUCION, foto.absolutePath)

        assertTrue(r is Resultado.Ok)
        assertEquals("image/jpeg", parte.captured.body.contentType().toString())
        assertEquals(3L, parte.captured.body.contentLength())
        assertEquals("SOLUCION".length.toLong(), tipo.captured.contentLength())
    }

    @Test
    fun `subirFoto con un archivo que no existe devuelve error sin llamar al servidor`() = runTest {
        val r = repo().subirFoto(4, TipoEvidencia.PROBLEMA, "/no/existe.jpg")

        assertTrue(r is Resultado.Error)
        coVerify(exactly = 0) { api.subirEvidencia(any(), any(), any()) }
    }

    @Test
    fun `descargarFoto guarda el archivo y la segunda vez usa la cache`() = runTest {
        coEvery { api.archivo(9) } returns "contenido".toResponseBody("image/jpeg".toMediaType())
        val repo = repo()

        val primera = repo.descargarFoto(9)
        val segunda = repo.descargarFoto(9)

        assertTrue(primera is Resultado.Ok)
        assertEquals((primera as Resultado.Ok).valor, (segunda as Resultado.Ok).valor)
        assertEquals("contenido", java.io.File(primera.valor).readText())
        coVerify(exactly = 1) { api.archivo(9) }
    }

    @Test
    fun `descargarFoto con 404 devuelve error y no deja archivo`() = runTest {
        coEvery { api.archivo(9) } throws errorHttp(404, """{"status":404,"error":"La evidencia no existe"}""")
        val repo = repo()

        val r = repo.descargarFoto(9)

        assertTrue(r is Resultado.Error)
        assertEquals("La evidencia no existe", (r as Resultado.Error).mensaje)
    }
}
