package com.example.mtickets.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mtickets.data.AuthRepositorio
import com.example.mtickets.data.Resultado
import com.example.mtickets.network.UsuarioSesion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val cargando: Boolean = false,
    val error: String = "",
    val usuario: UsuarioSesion? = null
)

fun validarLogin(correo: String, password: String): Boolean {
    return correo.isNotBlank() &&
            correo.contains("@") &&
            password.isNotBlank() &&
            password.length >= 6
}

class LoginViewModel(private val auth: AuthRepositorio) : ViewModel() {

    private val _estado = MutableStateFlow(LoginUiState())
    val estado: StateFlow<LoginUiState> = _estado.asStateFlow()

    fun ingresar(correo: String, password: String) {
        if (_estado.value.cargando) return
        if (!validarLogin(correo, password)) {
            _estado.update { it.copy(error = "Ingresa un correo válido y una contraseña de al menos 6 caracteres") }
            return
        }
        _estado.update { it.copy(cargando = true, error = "") }
        viewModelScope.launch {
            when (val r = auth.login(correo.trim(), password)) {
                is Resultado.Ok -> _estado.value = LoginUiState(usuario = r.valor)
                is Resultado.Error -> _estado.value = LoginUiState(error = r.mensaje)
            }
        }
    }

    fun limpiarError() {
        _estado.update { it.copy(error = "") }
    }

    fun navegacionRealizada() {
        _estado.update { it.copy(usuario = null) }
    }
}
