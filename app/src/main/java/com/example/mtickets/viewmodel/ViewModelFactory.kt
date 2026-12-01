package com.example.mtickets.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.mtickets.network.Red

class ViewModelFactory(
    private val red: Red.Contenedor,
    private val ticketId: Int = -1
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(LoginViewModel::class.java) -> LoginViewModel(red.auth) as T
        modelClass.isAssignableFrom(ListaViewModel::class.java) -> ListaViewModel(red.auth, red.tickets) as T
        modelClass.isAssignableFrom(CrearTicketViewModel::class.java) -> CrearTicketViewModel(red.auth, red.tickets) as T
        modelClass.isAssignableFrom(DetalleViewModel::class.java) -> DetalleViewModel(red.auth, red.tickets, ticketId) as T
        modelClass.isAssignableFrom(CatalogosViewModel::class.java) -> CatalogosViewModel(red.auth, red.tickets) as T
        modelClass.isAssignableFrom(ClimaViewModel::class.java) -> ClimaViewModel(red.clima) as T
        else -> throw IllegalArgumentException("ViewModel desconocido: ${modelClass.name}")
    }
}
