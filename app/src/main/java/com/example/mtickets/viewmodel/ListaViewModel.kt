package com.example.mtickets.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mtickets.data.AuthRepositorio
import com.example.mtickets.data.Categoria
import com.example.mtickets.data.FiltrosTickets
import com.example.mtickets.data.Resultado
import com.example.mtickets.data.Rol
import com.example.mtickets.data.TicketVista
import com.example.mtickets.data.TicketsRepositorio
import com.example.mtickets.data.Ubicacion
import com.example.mtickets.data.Usuario
import com.example.mtickets.network.UsuarioSesion
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ListaUiState(
    val usuario: UsuarioSesion? = null,
    val tickets: List<TicketVista> = emptyList(),
    val categorias: List<Categoria> = emptyList(),
    val ubicaciones: List<Ubicacion> = emptyList(),
    val responsables: List<Usuario> = emptyList(),
    val filtros: FiltrosTickets = FiltrosTickets(),
    val cargando: Boolean = true,
    val error: String = "",
    val sesionVencida: Boolean = false
)

class ListaViewModel(
    private val auth: AuthRepositorio,
    private val tickets: TicketsRepositorio
) : ViewModel() {

    private val _estado = MutableStateFlow(ListaUiState(usuario = auth.sesionActual()))
    val estado: StateFlow<ListaUiState> = _estado.asStateFlow()

    private var trabajoLista: Job? = null

    init {
        val usuario = _estado.value.usuario
        if (usuario == null) {
            _estado.update { it.copy(cargando = false, sesionVencida = true) }
        } else if (usuario.rol == Rol.ADMINISTRADOR) {
            cargarCatalogos()
        }
    }

    fun recargar() {
        if (_estado.value.usuario == null) return
        trabajoLista?.cancel()
        _estado.update { it.copy(cargando = true, error = "") }
        trabajoLista = viewModelScope.launch {
            when (val r = tickets.listar(_estado.value.filtros)) {
                is Resultado.Ok -> _estado.update { it.copy(tickets = r.valor, cargando = false, error = "") }
                is Resultado.Error -> _estado.update {
                    it.copy(cargando = false, error = r.mensaje, sesionVencida = r.sesionVencida)
                }
            }
        }
    }

    fun cambiarFiltros(filtros: FiltrosTickets) {
        _estado.update { it.copy(filtros = filtros) }
        recargar()
    }

    fun cerrarSesion() {
        auth.cerrarSesion()
    }

    private fun cargarCatalogos() {
        viewModelScope.launch {
            (tickets.categorias() as? Resultado.Ok)?.let { r ->
                _estado.update { it.copy(categorias = r.valor) }
            }
            (tickets.ubicaciones() as? Resultado.Ok)?.let { r ->
                _estado.update { it.copy(ubicaciones = r.valor) }
            }
            (tickets.responsables() as? Resultado.Ok)?.let { r ->
                _estado.update { it.copy(responsables = r.valor) }
            }
        }
    }
}
