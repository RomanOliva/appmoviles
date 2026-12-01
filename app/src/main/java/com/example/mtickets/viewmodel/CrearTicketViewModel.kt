package com.example.mtickets.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mtickets.data.AuthRepositorio
import com.example.mtickets.data.Categoria
import com.example.mtickets.data.Resultado
import com.example.mtickets.data.TicketsRepositorio
import com.example.mtickets.data.TipoEvidencia
import com.example.mtickets.data.Ubicacion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class CrearUiState(
    val categorias: List<Categoria> = emptyList(),
    val ubicaciones: List<Ubicacion> = emptyList(),
    val cargandoCatalogos: Boolean = true,
    val enviando: Boolean = false,
    val error: String = "",
    val codigoCreado: String? = null,
    val fotosNoSubidas: Int = 0,
    val sesionVencida: Boolean = false
)

fun validarTicket(titulo: String, descripcion: String, categoriaId: Int?, ubicacionId: Int?): Boolean {
    return titulo.trim().length >= 5 &&
            descripcion.trim().length >= 10 &&
            categoriaId != null &&
            ubicacionId != null
}

class CrearTicketViewModel(
    private val auth: AuthRepositorio,
    private val repo: TicketsRepositorio
) : ViewModel() {

    private val _estado = MutableStateFlow(CrearUiState())
    val estado: StateFlow<CrearUiState> = _estado.asStateFlow()

    init {
        if (auth.sesionActual() == null) {
            _estado.update { it.copy(cargandoCatalogos = false, sesionVencida = true) }
        } else {
            cargarCatalogos()
        }
    }

    fun cargarCatalogos() {
        _estado.update { it.copy(cargandoCatalogos = true, error = "") }
        viewModelScope.launch {
            val categorias = repo.categorias()
            val ubicaciones = repo.ubicaciones()

            _estado.update { actual ->
                var nuevo = actual.copy(cargandoCatalogos = false)
                if (categorias is Resultado.Ok) nuevo = nuevo.copy(categorias = categorias.valor)
                if (ubicaciones is Resultado.Ok) nuevo = nuevo.copy(ubicaciones = ubicaciones.valor)

                val fallo = listOf(categorias, ubicaciones).filterIsInstance<Resultado.Error>().firstOrNull()
                if (fallo != null) {
                    nuevo = nuevo.copy(error = fallo.mensaje, sesionVencida = fallo.sesionVencida)
                }
                nuevo
            }
        }
    }

    fun enviar(
        titulo: String,
        descripcion: String,
        categoriaId: Int?,
        ubicacionId: Int?,
        detalleUbicacion: String,
        fotos: List<String>
    ) {
        if (_estado.value.enviando) return
        if (categoriaId == null || ubicacionId == null || !validarTicket(titulo, descripcion, categoriaId, ubicacionId)) {
            _estado.update { it.copy(error = "Revisa el título, la descripción, la categoría y la ubicación") }
            return
        }

        _estado.update { it.copy(enviando = true, error = "") }
        viewModelScope.launch {
            when (val r = repo.crear(titulo.trim(), descripcion.trim(), categoriaId, ubicacionId, detalleUbicacion.trim())) {
                is Resultado.Ok -> {
                    var fallidas = 0
                    fotos.forEach { ruta ->
                        if (repo.subirFoto(r.valor.id, TipoEvidencia.PROBLEMA, ruta) is Resultado.Error) fallidas++
                        runCatching { File(ruta).delete() }
                    }
                    _estado.update {
                        it.copy(enviando = false, codigoCreado = r.valor.codigo, fotosNoSubidas = fallidas)
                    }
                }

                is Resultado.Error -> _estado.update {
                    it.copy(enviando = false, error = r.mensaje, sesionVencida = r.sesionVencida)
                }
            }
        }
    }

    fun limpiarError() {
        _estado.update { it.copy(error = "") }
    }

    fun cerrarSesion() {
        auth.cerrarSesion()
    }
}
