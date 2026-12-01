package com.example.mtickets.data

import com.example.mtickets.Periodo
import com.example.mtickets.network.AccionesRequest
import com.example.mtickets.network.ApiTickets
import com.example.mtickets.network.ApiUsuarios
import com.example.mtickets.network.CrearTicketRequest
import com.example.mtickets.network.GestionRequest
import com.example.mtickets.network.LoginRequest
import com.example.mtickets.network.MotivoRequest
import com.example.mtickets.network.NombreRequest
import com.example.mtickets.network.SesionStore
import com.example.mtickets.network.TextoRequest
import com.example.mtickets.network.TicketDto
import com.example.mtickets.network.UsuarioSesion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File

data class FiltrosTickets(
    val estado: Estado? = null,
    val prioridad: Prioridad? = null,
    val categoria: Categoria? = null,
    val ubicacion: Ubicacion? = null,
    val responsable: Usuario? = null,
    val periodo: Periodo? = null
)

interface AuthRepositorio {
    suspend fun login(correo: String, password: String): Resultado<UsuarioSesion>
    fun sesionActual(): UsuarioSesion?
    fun cerrarSesion()
}

interface TicketsRepositorio {
    suspend fun listar(filtros: FiltrosTickets): Resultado<List<TicketVista>>
    suspend fun categorias(): Resultado<List<Categoria>>
    suspend fun ubicaciones(): Resultado<List<Ubicacion>>
    suspend fun responsables(): Resultado<List<Usuario>>

    suspend fun crearCategoria(nombre: String): Resultado<Categoria>
    suspend fun actualizarCategoria(id: Int, nombre: String): Resultado<Categoria>
    suspend fun eliminarCategoria(id: Int): Resultado<Unit>
    suspend fun crearUbicacion(nombre: String): Resultado<Ubicacion>
    suspend fun actualizarUbicacion(id: Int, nombre: String): Resultado<Ubicacion>
    suspend fun eliminarUbicacion(id: Int): Resultado<Unit>

    suspend fun detalle(id: Int): Resultado<DetalleTicket>
    suspend fun crear(
        titulo: String,
        descripcion: String,
        categoriaId: Int,
        ubicacionId: Int,
        detalleUbicacion: String
    ): Resultado<TicketVista>

    suspend fun gestionar(
        id: Int,
        categoriaId: Int,
        prioridad: Prioridad?,
        responsableId: Int?,
        estado: Estado
    ): Resultado<TicketVista>

    suspend fun iniciar(id: Int): Resultado<TicketVista>
    suspend fun solicitarMateriales(id: Int, texto: String): Resultado<TicketVista>
    suspend fun solucionar(id: Int, acciones: String): Resultado<TicketVista>
    suspend fun devolver(id: Int, motivo: String): Resultado<TicketVista>

    suspend fun cancelar(id: Int, motivo: String): Resultado<TicketVista>
    suspend fun confirmar(id: Int): Resultado<TicketVista>
    suspend fun rechazar(id: Int, motivo: String): Resultado<TicketVista>

    suspend fun comentar(id: Int, texto: String): Resultado<ComentarioVista>

    suspend fun subirFoto(ticketId: Int, tipo: TipoEvidencia, ruta: String): Resultado<Unit>

    suspend fun descargarFoto(evidenciaId: Long): Resultado<String>
}

class AuthRepositorioRed(
    private val api: ApiUsuarios,
    private val sesion: SesionStore
) : AuthRepositorio {

    override suspend fun login(correo: String, password: String): Resultado<UsuarioSesion> {
        val respuesta = llamar(mensajeNoAutorizado = "Correo o contraseña incorrectos") {
            api.login(LoginRequest(correo, password))
        }
        return when (respuesta) {
            is Resultado.Ok -> {
                val u = respuesta.valor.usuario
                val usuario = UsuarioSesion(u.id.toInt(), u.nombre, u.cargo ?: "", u.rol)
                sesion.guardar(respuesta.valor.token, usuario)
                Resultado.Ok(usuario)
            }
            is Resultado.Error -> respuesta
        }
    }

    override fun sesionActual(): UsuarioSesion? = sesion.usuario()

    override fun cerrarSesion() = sesion.cerrar()
}

class TicketsRepositorioRed(
    private val api: ApiTickets,
    private val apiUsuarios: ApiUsuarios,
    private val carpetaFotos: File = File(System.getProperty("java.io.tmpdir"), "mtickets_evidencias")
) : TicketsRepositorio {

    private suspend fun accion(bloque: suspend () -> TicketDto): Resultado<TicketVista> =
        when (val r = llamar { bloque() }) {
            is Resultado.Ok -> Resultado.Ok(r.valor.aVista())
            is Resultado.Error -> r
        }

    override suspend fun listar(filtros: FiltrosTickets): Resultado<List<TicketVista>> {
        val respuesta = llamar {
            api.listar(
                estado = filtros.estado?.name,
                prioridad = filtros.prioridad?.name,
                categoriaId = filtros.categoria?.id?.toLong(),
                ubicacionId = filtros.ubicacion?.id?.toLong(),
                periodo = filtros.periodo?.name,
                q = null
            )
        }
        return when (respuesta) {
            is Resultado.Ok -> {
                val lista = respuesta.valor.map { it.aVista() }
                val responsableId = filtros.responsable?.id
                Resultado.Ok(if (responsableId == null) lista else lista.filter { it.responsableId == responsableId })
            }
            is Resultado.Error -> respuesta
        }
    }

    override suspend fun categorias(): Resultado<List<Categoria>> =
        when (val r = llamar { api.categorias() }) {
            is Resultado.Ok -> Resultado.Ok(r.valor.map { it.aCategoria() })
            is Resultado.Error -> r
        }

    override suspend fun ubicaciones(): Resultado<List<Ubicacion>> =
        when (val r = llamar { api.ubicaciones() }) {
            is Resultado.Ok -> Resultado.Ok(r.valor.map { it.aUbicacion() })
            is Resultado.Error -> r
        }

    override suspend fun responsables(): Resultado<List<Usuario>> =
        when (val r = llamar { apiUsuarios.responsables() }) {
            is Resultado.Ok -> Resultado.Ok(r.valor.map { it.aUsuario() })
            is Resultado.Error -> r
        }

    override suspend fun crearCategoria(nombre: String): Resultado<Categoria> =
        when (val r = llamar { api.crearCategoria(NombreRequest(nombre.trim())) }) {
            is Resultado.Ok -> Resultado.Ok(r.valor.aCategoria())
            is Resultado.Error -> r
        }

    override suspend fun actualizarCategoria(id: Int, nombre: String): Resultado<Categoria> =
        when (val r = llamar { api.actualizarCategoria(id.toLong(), NombreRequest(nombre.trim())) }) {
            is Resultado.Ok -> Resultado.Ok(r.valor.aCategoria())
            is Resultado.Error -> r
        }

    override suspend fun eliminarCategoria(id: Int): Resultado<Unit> =
        llamar { api.eliminarCategoria(id.toLong()) }

    override suspend fun crearUbicacion(nombre: String): Resultado<Ubicacion> =
        when (val r = llamar { api.crearUbicacion(NombreRequest(nombre.trim())) }) {
            is Resultado.Ok -> Resultado.Ok(r.valor.aUbicacion())
            is Resultado.Error -> r
        }

    override suspend fun actualizarUbicacion(id: Int, nombre: String): Resultado<Ubicacion> =
        when (val r = llamar { api.actualizarUbicacion(id.toLong(), NombreRequest(nombre.trim())) }) {
            is Resultado.Ok -> Resultado.Ok(r.valor.aUbicacion())
            is Resultado.Error -> r
        }

    override suspend fun eliminarUbicacion(id: Int): Resultado<Unit> =
        llamar { api.eliminarUbicacion(id.toLong()) }

    override suspend fun detalle(id: Int): Resultado<DetalleTicket> =
        when (val r = llamar { api.detalle(id.toLong()) }) {
            is Resultado.Ok -> Resultado.Ok(r.valor.aDetalle())
            is Resultado.Error -> r
        }

    override suspend fun crear(
        titulo: String,
        descripcion: String,
        categoriaId: Int,
        ubicacionId: Int,
        detalleUbicacion: String
    ): Resultado<TicketVista> = accion {
        api.crear(
            CrearTicketRequest(
                titulo = titulo,
                descripcion = descripcion,
                categoriaId = categoriaId.toLong(),
                ubicacionId = ubicacionId.toLong(),
                detalleUbicacion = detalleUbicacion.ifBlank { null }
            )
        )
    }

    override suspend fun gestionar(
        id: Int,
        categoriaId: Int,
        prioridad: Prioridad?,
        responsableId: Int?,
        estado: Estado
    ): Resultado<TicketVista> = accion {
        api.gestionar(id.toLong(), GestionRequest(categoriaId.toLong(), prioridad, responsableId?.toLong(), estado))
    }

    override suspend fun iniciar(id: Int) = accion { api.iniciar(id.toLong()) }

    override suspend fun solicitarMateriales(id: Int, texto: String) =
        accion { api.materiales(id.toLong(), TextoRequest(texto)) }

    override suspend fun solucionar(id: Int, acciones: String) =
        accion { api.solucion(id.toLong(), AccionesRequest(acciones)) }

    override suspend fun devolver(id: Int, motivo: String) =
        accion { api.devolver(id.toLong(), MotivoRequest(motivo)) }

    override suspend fun cancelar(id: Int, motivo: String) =
        accion { api.cancelar(id.toLong(), MotivoRequest(motivo)) }

    override suspend fun confirmar(id: Int) = accion { api.confirmar(id.toLong()) }

    override suspend fun rechazar(id: Int, motivo: String) =
        accion { api.rechazar(id.toLong(), MotivoRequest(motivo)) }

    override suspend fun comentar(id: Int, texto: String): Resultado<ComentarioVista> =
        when (val r = llamar { api.comentar(id.toLong(), TextoRequest(texto)) }) {
            is Resultado.Ok -> Resultado.Ok(r.valor.aVista())
            is Resultado.Error -> r
        }

    override suspend fun subirFoto(ticketId: Int, tipo: TipoEvidencia, ruta: String): Resultado<Unit> {
        val archivo = File(ruta)
        if (!archivo.exists()) return Resultado.Error("No se encontró la foto en el teléfono")

        val parte = MultipartBody.Part.createFormData(
            "archivo",
            archivo.name,
            archivo.asRequestBody("image/jpeg".toMediaType())
        )
        val tipoCuerpo = tipo.name.toRequestBody("text/plain".toMediaType())

        return when (val r = llamar { api.subirEvidencia(ticketId.toLong(), tipoCuerpo, parte) }) {
            is Resultado.Ok -> Resultado.Ok(Unit)
            is Resultado.Error -> r
        }
    }

    override suspend fun descargarFoto(evidenciaId: Long): Resultado<String> {
        val destino = File(carpetaFotos, "evidencia_$evidenciaId.jpg")
        if (destino.exists() && destino.length() > 0) return Resultado.Ok(destino.absolutePath)

        return llamar {
            withContext(Dispatchers.IO) {
                carpetaFotos.mkdirs()
                try {
                    api.archivo(evidenciaId).use { cuerpo ->
                        destino.outputStream().use { salida -> cuerpo.byteStream().copyTo(salida) }
                    }
                } catch (e: Exception) {
                    destino.delete()
                    throw e
                }
                destino.absolutePath
            }
        }
    }
}
