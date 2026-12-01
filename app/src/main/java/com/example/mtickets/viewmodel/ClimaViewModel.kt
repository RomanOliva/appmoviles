package com.example.mtickets.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mtickets.data.Clima
import com.example.mtickets.data.ClimaRepositorio
import com.example.mtickets.data.Resultado
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ClimaUiState(
    val clima: Clima? = null,
    val cargando: Boolean = true,
    val error: String = ""
)

class ClimaViewModel(private val repo: ClimaRepositorio) : ViewModel() {

    private val _estado = MutableStateFlow(ClimaUiState())
    val estado: StateFlow<ClimaUiState> = _estado.asStateFlow()

    init {
        cargar()
    }

    fun cargar() {
        _estado.update { it.copy(cargando = true, error = "") }
        viewModelScope.launch {
            when (val r = repo.santiago()) {
                is Resultado.Ok -> _estado.update { ClimaUiState(clima = r.valor, cargando = false) }
                is Resultado.Error -> _estado.update { it.copy(cargando = false, error = r.mensaje) }
            }
        }
    }
}
