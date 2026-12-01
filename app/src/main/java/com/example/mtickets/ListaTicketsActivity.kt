package com.example.mtickets

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mtickets.data.Estado
import com.example.mtickets.data.FiltrosTickets
import com.example.mtickets.data.Prioridad
import com.example.mtickets.data.Rol
import com.example.mtickets.network.Red
import com.example.mtickets.ui.componentes.BarraSuperior
import com.example.mtickets.ui.componentes.Selector
import com.example.mtickets.ui.componentes.TarjetaTicket
import com.example.mtickets.ui.theme.MTicketsTheme
import com.example.mtickets.viewmodel.ListaViewModel
import com.example.mtickets.viewmodel.ViewModelFactory

class ListaTicketsActivity : ComponentActivity() {

    private val vm: ListaViewModel by viewModels { ViewModelFactory(Red.obtener(applicationContext)) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MTicketsTheme {
                PantallaLista(
                    vm = vm,
                    onCerrarSesion = {
                        vm.cerrarSesion()
                        finish()
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.recargar()
    }
}

enum class Periodo(val etiqueta: String) {
    HOY("Hoy"),
    SIETE_DIAS("Últimos 7 días"),
    TREINTA_DIAS("Últimos 30 días")
}

@Composable
fun PantallaLista(vm: ListaViewModel, onCerrarSesion: () -> Unit) {
    val context = LocalContext.current
    val estado by vm.estado.collectAsState()
    val u = estado.usuario
    val filtros = estado.filtros

    var mostrarFiltros by remember { mutableStateOf(false) }
    var menuAbierto by remember { mutableStateOf(false) }

    LaunchedEffect(estado.sesionVencida) {
        if (estado.sesionVencida) onCerrarSesion()
    }

    val esAdmin = u?.rol == Rol.ADMINISTRADOR
    val esSolicitante = u?.rol == Rol.SOLICITANTE

    val titulo = when (u?.rol) {
        Rol.SOLICITANTE -> "Mis solicitudes"
        Rol.ADMINISTRADOR -> "Bandeja de tickets"
        Rol.RESPONSABLE -> "Mis tickets asignados"
        null -> "MTickets"
    }

    Scaffold(
        topBar = {
            BarraSuperior(
                titulo = titulo,
                acciones = {
                    if (esAdmin) {
                        IconButton(onClick = { mostrarFiltros = !mostrarFiltros }) {
                            Icon(Icons.Default.FilterList, contentDescription = "Filtros")
                        }
                    }
                    Box {
                        IconButton(onClick = { menuAbierto = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Más opciones")
                        }
                        DropdownMenu(
                            expanded = menuAbierto,
                            onDismissRequest = { menuAbierto = false }
                        ) {
                            if (esAdmin) {
                                DropdownMenuItem(
                                    text = { Text("Categorías y ubicaciones") },
                                    onClick = {
                                        menuAbierto = false
                                        context.startActivity(Intent(context, CatalogosActivity::class.java))
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Clima en Santiago") },
                                onClick = {
                                    menuAbierto = false
                                    context.startActivity(Intent(context, ClimaActivity::class.java))
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Cerrar sesión") },
                                onClick = {
                                    menuAbierto = false
                                    onCerrarSesion()
                                }
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (esSolicitante && u != null) {
                ExtendedFloatingActionButton(
                    onClick = {
                        val intent = Intent(context, CrearTicketActivity::class.java)
                        intent.putExtra(EXTRA_USUARIO_ID, u.id)
                        context.startActivity(intent)
                    },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Nuevo ticket") }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (u != null) {
                Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
                    Text(
                        text = u.nombre,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${u.cargo} · ${u.rol.etiqueta}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            if (estado.cargando && estado.tickets.isNotEmpty()) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            }

            if (esAdmin && mostrarFiltros) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Selector(
                            etiqueta = "Estado",
                            opciones = Estado.entries,
                            seleccionado = filtros.estado,
                            texto = { it.etiqueta },
                            onSeleccion = { vm.cambiarFiltros(filtros.copy(estado = it)) },
                            textoVacio = "Todos"
                        )
                        Selector(
                            etiqueta = "Prioridad",
                            opciones = Prioridad.entries,
                            seleccionado = filtros.prioridad,
                            texto = { it.etiqueta },
                            onSeleccion = { vm.cambiarFiltros(filtros.copy(prioridad = it)) },
                            textoVacio = "Todas"
                        )
                        Selector(
                            etiqueta = "Categoría",
                            opciones = estado.categorias,
                            seleccionado = filtros.categoria,
                            texto = { it.nombre },
                            onSeleccion = { vm.cambiarFiltros(filtros.copy(categoria = it)) },
                            textoVacio = "Todas"
                        )
                        Selector(
                            etiqueta = "Ubicación",
                            opciones = estado.ubicaciones,
                            seleccionado = filtros.ubicacion,
                            texto = { it.nombre },
                            onSeleccion = { vm.cambiarFiltros(filtros.copy(ubicacion = it)) },
                            textoVacio = "Todas"
                        )
                        Selector(
                            etiqueta = "Responsable",
                            opciones = estado.responsables,
                            seleccionado = filtros.responsable,
                            texto = { it.nombre },
                            onSeleccion = { vm.cambiarFiltros(filtros.copy(responsable = it)) },
                            textoVacio = "Todos"
                        )
                        Selector(
                            etiqueta = "Fecha de creación",
                            opciones = Periodo.entries,
                            seleccionado = filtros.periodo,
                            texto = { it.etiqueta },
                            onSeleccion = { vm.cambiarFiltros(filtros.copy(periodo = it)) },
                            textoVacio = "Todas las fechas"
                        )
                        TextButton(onClick = { vm.cambiarFiltros(FiltrosTickets()) }) {
                            Text("Limpiar filtros")
                        }
                    }
                }
            }

            when {
                estado.cargando && estado.tickets.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Conectando con el servidor…",
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = "Si estaba inactivo, la primera vez puede tardar hasta un minuto.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                estado.error.isNotEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = estado.error,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(onClick = { vm.recargar() }) {
                                Text("Reintentar")
                            }
                        }
                    }
                }

                estado.tickets.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when (u?.rol) {
                                Rol.SOLICITANTE -> "Aún no has creado tickets. Usa el botón \"Nuevo ticket\"."
                                Rol.RESPONSABLE -> "No tienes tickets asignados por ahora."
                                else -> "No hay tickets que coincidan con los filtros."
                            },
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }

                else -> {
                    Text(
                        text = "${estado.tickets.size} ticket(s)",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(start = 16.dp, top = 8.dp)
                    )
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(estado.tickets, key = { it.id }) { ticket ->
                            TarjetaTicket(ticket = ticket) {
                                val intent = Intent(context, DetalleTicketActivity::class.java)
                                intent.putExtra(EXTRA_TICKET_ID, ticket.id)
                                intent.putExtra(EXTRA_USUARIO_ID, u?.id ?: -1)
                                context.startActivity(intent)
                            }
                        }
                    }
                }
            }
        }
    }
}
