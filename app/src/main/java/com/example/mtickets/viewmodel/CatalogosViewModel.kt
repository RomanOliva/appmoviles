package com.example.mtickets.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mtickets.data.AuthRepositorio
import com.example.mtickets.data.Categoria
import com.example.mtickets.data.Resultado
import com.example.mtickets.data.Rol
import com.example.mtickets.data.TicketsRepositorio
import com.example.mtickets.data.Ubicacion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ItemCatalogo(val id: Int, val nombre: String)

enum class TipoCatalogo(val singular: String, val plural: String) {
    CATEGORIA("categoría", "Categorías"),
    UBICACION("ubicación", "Ubicaciones")
}

data class CatalogosUiState(
    val tipo: TipoCatalogo = TipoCatalogo.CATEGORIA,
    val categorias: List<ItemCatalogo> = emptyList(),
    val ubicaciones: List<ItemCatalogo> = emptyList(),
    val cargando: Boolean = true,
    val guardando: Boolean = false,
    val error: String = "",
    val mensaje: String = "",
    val sesionVencida: Boolean = false,
    val esAdministrador: Boolean = true
) {
    val items: List<ItemCatalogo> get() = if (tipo == TipoCatalogo.CATEGORIA) categorias else ubicaciones
}

fun validarNombreCatalogo(nombre: String): String? {
    val n = nombre.trim()
    return when {
        n.isEmpty() -> "El nombre es obligatorio"
        n.length < 3 -> "Debe tener al menos 3 caracteres"
        n.length > 100 -> "Máximo 100 caracteres"
        else -> null
    }
}

class CatalogosViewModel(
    private val auth: AuthRepositorio,
    private val repo: TicketsRepositorio
) : ViewModel() {

    private val _estado = MutableStateFlow(
        CatalogosUiState(esAdministrador = auth.sesionActual()?.rol == Rol.ADMINISTRADOR)
    )
    val estado: StateFlow<CatalogosUiState> = _estado.asStateFlow()

    init {
        if (_estado.value.esAdministrador) cargar()
        else _estado.update { it.copy(cargando = false) }
    }

    fun cambiarTipo(tipo: TipoCatalogo) {
        _estado.update { it.copy(tipo = tipo, error = "", mensaje = "") }
    }

    fun mensajeMostrado() {
        _estado.update { it.copy(mensaje = "", error = "") }
    }

    fun cargar() {
        _estado.update { it.copy(cargando = true, error = "") }
        viewModelScope.launch {
            val cats = repo.categorias()
            val ubis = repo.ubicaciones()
            _estado.update { actual ->
                var nuevo = actual.copy(cargando = false)
                when (cats) {
                    is Resultado.Ok -> nuevo = nuevo.copy(categorias = cats.valor.map { ItemCatalogo(it.id, it.nombre) })
                    is Resultado.Error -> nuevo = nuevo.copy(error = cats.mensaje, sesionVencida = cats.sesionVencida)
                }
                when (ubis) {
                    is Resultado.Ok -> nuevo = nuevo.copy(ubicaciones = ubis.valor.map { ItemCatalogo(it.id, it.nombre) })
                    is Resultado.Error -> if (nuevo.error.isEmpty()) {
                        nuevo = nuevo.copy(error = ubis.mensaje, sesionVencida = ubis.sesionVencida)
                    }
                }
                nuevo
            }
        }
    }

    fun crear(nombre: String) {
        val error = validarNombreCatalogo(nombre)
        if (error != null) {
            _estado.update { it.copy(error = error) }
            return
        }
        ejecutar("Se agregó correctamente") { tipo ->
            when (tipo) {
                TipoCatalogo.CATEGORIA -> repo.crearCategoria(nombre).mapear()
                TipoCatalogo.UBICACION -> repo.crearUbicacion(nombre).mapear()
            }
        }
    }

    fun editar(id: Int, nombre: String) {
        val error = validarNombreCatalogo(nombre)
        if (error != null) {
            _estado.update { it.copy(error = error) }
            return
        }
        ejecutar("Se actualizó correctamente") { tipo ->
            when (tipo) {
                TipoCatalogo.CATEGORIA -> repo.actualizarCategoria(id, nombre).mapear()
                TipoCatalogo.UBICACION -> repo.actualizarUbicacion(id, nombre).mapear()
            }
        }
    }

    fun eliminar(id: Int) {
        ejecutar("Se eliminó correctamente") { tipo ->
            when (tipo) {
                TipoCatalogo.CATEGORIA -> repo.eliminarCategoria(id)
                TipoCatalogo.UBICACION -> repo.eliminarUbicacion(id)
            }
        }
    }

    private fun ejecutar(exito: String, operacion: suspend (TipoCatalogo) -> Resultado<Unit>) {
        if (_estado.value.guardando) return
        val tipo = _estado.value.tipo
        _estado.update { it.copy(guardando = true, error = "", mensaje = "") }
        viewModelScope.launch {
            when (val r = operacion(tipo)) {
                is Resultado.Ok -> {
                    _estado.update { it.copy(guardando = false, mensaje = exito) }
                    cargar()
                }
                is Resultado.Error -> _estado.update {
                    it.copy(guardando = false, error = r.mensaje, sesionVencida = r.sesionVencida)
                }
            }
        }
    }

    private fun <T> Resultado<T>.mapear(): Resultado<Unit> = when (this) {
        is Resultado.Ok -> Resultado.Ok(Unit)
        is Resultado.Error -> this
    }
}
