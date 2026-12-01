package com.example.mtickets.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mtickets.data.AuthRepositorio
import com.example.mtickets.data.Categoria
import com.example.mtickets.data.DetalleTicket
import com.example.mtickets.data.Estado
import com.example.mtickets.data.EvidenciaVista
import com.example.mtickets.data.Prioridad
import com.example.mtickets.data.Resultado
import com.example.mtickets.data.Rol
import com.example.mtickets.data.TicketsRepositorio
import com.example.mtickets.data.TipoEvidencia
import com.example.mtickets.data.Usuario
import com.example.mtickets.network.UsuarioSesion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class DetalleUiState(
    val usuario: UsuarioSesion? = null,
    val detalle: DetalleTicket? = null,
    val categorias: List<Categoria> = emptyList(),
    val responsables: List<Usuario> = emptyList(),
    val fotos: Map<Long, String> = emptyMap(),
    val cargando: Boolean = true,
    val error: String = "",
    val ocupado: Boolean = false,
    val mensaje: String? = null,
    val sesionVencida: Boolean = false
) {
    fun rutasFotos(tipo: TipoEvidencia): List<String> =
        detalle?.evidencias.orEmpty()
            .filter { it.tipo == tipo }
            .mapNotNull { fotos[it.id] }
}

class DetalleViewModel(
    private val auth: AuthRepositorio,
    private val repo: TicketsRepositorio,
    private val ticketId: Int
) : ViewModel() {

    private val _estado = MutableStateFlow(DetalleUiState(usuario = auth.sesionActual()))
    val estado: StateFlow<DetalleUiState> = _estado.asStateFlow()

    init {
        val usuario = _estado.value.usuario
        if (usuario == null) {
            _estado.update { it.copy(cargando = false, sesionVencida = true) }
        } else {
            cargar()
            if (usuario.rol == Rol.ADMINISTRADOR) cargarOpcionesAdmin()
        }
    }

    fun cargar() {
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = "") }
            recargarDetalle()
        }
    }

    private suspend fun recargarDetalle() {
        when (val r = repo.detalle(ticketId)) {
            is Resultado.Ok -> {
                _estado.update { it.copy(detalle = r.valor, cargando = false, error = "") }
                descargarFotos(r.valor.evidencias)
            }

            is Resultado.Error -> _estado.update {
                it.copy(cargando = false, error = r.mensaje, sesionVencida = r.sesionVencida)
            }
        }
    }

    private suspend fun descargarFotos(evidencias: List<EvidenciaVista>) {
        evidencias.forEach { evidencia ->
            if (_estado.value.fotos.containsKey(evidencia.id)) return@forEach
            val r = repo.descargarFoto(evidencia.id)
            if (r is Resultado.Ok) {
                _estado.update { it.copy(fotos = it.fotos + (evidencia.id to r.valor)) }
            }
        }
    }

    private fun cargarOpcionesAdmin() {
        viewModelScope.launch {
            (repo.categorias() as? Resultado.Ok)?.let { r -> _estado.update { it.copy(categorias = r.valor) } }
            (repo.responsables() as? Resultado.Ok)?.let { r -> _estado.update { it.copy(responsables = r.valor) } }
        }
    }

    private fun ejecutar(exito: () -> String?, bloque: suspend () -> Resultado<*>) {
        if (_estado.value.ocupado) return
        _estado.update { it.copy(ocupado = true) }
        viewModelScope.launch {
            when (val r = bloque()) {
                is Resultado.Ok -> {
                    recargarDetalle()
                    _estado.update { it.copy(ocupado = false, mensaje = exito()) }
                }

                is Resultado.Error -> _estado.update {
                    it.copy(ocupado = false, mensaje = r.mensaje, sesionVencida = r.sesionVencida)
                }
            }
        }
    }

    fun gestionar(categoriaId: Int, prioridad: Prioridad?, responsableId: Int?, estado: Estado) =
        ejecutar({ "Cambios guardados" }) {
            repo.gestionar(ticketId, categoriaId, prioridad, responsableId, estado)
        }

    fun cerrar(categoriaId: Int, prioridad: Prioridad?, responsableId: Int?) =
        ejecutar({ "Ticket cerrado" }) {
            repo.gestionar(ticketId, categoriaId, prioridad, responsableId, Estado.CERRADO)
        }

    fun iniciar() = ejecutar({ "Trabajo iniciado" }) { repo.iniciar(ticketId) }

    fun solicitarMateriales(texto: String) {
        if (texto.isBlank()) return
        ejecutar({ "Solicitud registrada" }) { repo.solicitarMateriales(ticketId, texto.trim()) }
    }

    fun solucionar(acciones: String, fotos: List<String>) {
        if (acciones.isBlank()) return
        var fallidas = 0
        ejecutar({
            if (fallidas > 0) "Ticket solucionado, pero $fallidas foto(s) no se pudieron subir"
            else "Ticket marcado como solucionado"
        }) {
            fotos.forEach { ruta ->
                if (repo.subirFoto(ticketId, TipoEvidencia.SOLUCION, ruta) is Resultado.Error) fallidas++
                runCatching { File(ruta).delete() }
            }
            repo.solucionar(ticketId, acciones.trim())
        }
    }

    fun devolver(motivo: String) {
        if (motivo.isBlank()) return
        ejecutar({ "Ticket devuelto al administrador" }) { repo.devolver(ticketId, motivo.trim()) }
    }

    fun cancelar(motivo: String) {
        if (motivo.isBlank()) return
        ejecutar({ "Ticket cancelado" }) { repo.cancelar(ticketId, motivo.trim()) }
    }

    fun confirmar() = ejecutar({ "Solución confirmada, ticket cerrado" }) { repo.confirmar(ticketId) }

    fun rechazar(motivo: String) {
        if (motivo.isBlank()) return
        ejecutar({ "Solución rechazada, el ticket vuelve a estar en proceso" }) { repo.rechazar(ticketId, motivo.trim()) }
    }

    fun comentar(texto: String) {
        if (texto.isBlank()) return
        ejecutar({ null }) { repo.comentar(ticketId, texto.trim()) }
    }

    fun mensajeMostrado() {
        _estado.update { it.copy(mensaje = null) }
    }

    fun cerrarSesion() {
        auth.cerrarSesion()
    }
}
