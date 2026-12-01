package com.example.mtickets

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.mtickets.network.Red
import com.example.mtickets.ui.componentes.BarraSuperior
import com.example.mtickets.ui.componentes.Selector
import com.example.mtickets.ui.componentes.SelectorFotos
import com.example.mtickets.ui.theme.MTicketsTheme
import com.example.mtickets.viewmodel.CrearTicketViewModel
import com.example.mtickets.viewmodel.ViewModelFactory
import com.example.mtickets.viewmodel.validarTicket

class CrearTicketActivity : ComponentActivity() {

    private val vm: CrearTicketViewModel by viewModels { ViewModelFactory(Red.obtener(applicationContext)) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MTicketsTheme {
                PantallaCrearTicket(
                    vm = vm,
                    onVolver = { finish() },
                    onSesionVencida = {
                        vm.cerrarSesion()
                        finish()
                    }
                )
            }
        }
    }
}

@Composable
fun PantallaCrearTicket(vm: CrearTicketViewModel, onVolver: () -> Unit, onSesionVencida: () -> Unit) {
    val estado by vm.estado.collectAsState()

    var titulo by rememberSaveable { mutableStateOf("") }
    var descripcion by rememberSaveable { mutableStateOf("") }
    var detalleUbicacion by rememberSaveable { mutableStateOf("") }
    var categoriaId by rememberSaveable { mutableStateOf<Int?>(null) }
    var ubicacionId by rememberSaveable { mutableStateOf<Int?>(null) }
    var fotos by rememberSaveable { mutableStateOf(listOf<String>()) }

    LaunchedEffect(estado.sesionVencida) {
        if (estado.sesionVencida) onSesionVencida()
    }

    val catalogosListos = estado.categorias.isNotEmpty() && estado.ubicaciones.isNotEmpty()

    Scaffold(
        topBar = { BarraSuperior(titulo = "Nuevo ticket", onVolver = onVolver) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (estado.cargandoCatalogos) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    Text(
                        text = "Cargando categorías y ubicaciones… si el servidor estaba inactivo puede tardar hasta un minuto.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            } else if (!catalogosListos) {
                Text(
                    text = estado.error.ifBlank { "No se pudieron cargar las categorías y ubicaciones." },
                    color = MaterialTheme.colorScheme.error
                )
                OutlinedButton(onClick = { vm.cargarCatalogos() }) { Text("Reintentar") }
            }

            OutlinedTextField(
                value = titulo,
                onValueChange = { titulo = it },
                label = { Text("Título del problema") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Selector(
                etiqueta = "Categoría",
                opciones = estado.categorias,
                seleccionado = estado.categorias.find { it.id == categoriaId },
                texto = { it.nombre },
                onSeleccion = { categoriaId = it?.id }
            )

            Selector(
                etiqueta = "Ubicación en la escuela",
                opciones = estado.ubicaciones,
                seleccionado = estado.ubicaciones.find { it.id == ubicacionId },
                texto = { it.nombre },
                onSeleccion = { ubicacionId = it?.id }
            )

            OutlinedTextField(
                value = detalleUbicacion,
                onValueChange = { detalleUbicacion = it },
                label = { Text("Detalle de la ubicación (opcional)") },
                supportingText = { Text("Ej: segundo piso, cerca de la ventana") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = descripcion,
                onValueChange = { descripcion = it },
                label = { Text("Descripción") },
                supportingText = { Text("Mínimo 10 caracteres") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "Fotografías (opcional)",
                style = MaterialTheme.typography.titleSmall
            )
            SelectorFotos(
                rutas = fotos,
                onCambio = { fotos = it }
            )

            Text(
                text = "Esta aplicación no reemplaza los procedimientos de emergencia: " +
                        "si hay riesgo inmediato, avisa por los canales que defina la escuela.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (estado.error.isNotBlank() && catalogosListos) {
                Text(text = estado.error, color = MaterialTheme.colorScheme.error)
            }

            if (estado.enviando) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    Text(text = "Enviando el reporte y las fotos…", style = MaterialTheme.typography.bodySmall)
                }
            }

            Button(
                onClick = {
                    vm.enviar(
                        titulo = titulo,
                        descripcion = descripcion,
                        categoriaId = categoriaId,
                        ubicacionId = ubicacionId,
                        detalleUbicacion = detalleUbicacion,
                        fotos = fotos
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !estado.enviando && catalogosListos &&
                        validarTicket(titulo, descripcion, categoriaId, ubicacionId)
            ) {
                Text("Enviar reporte")
            }
        }
    }

    val codigo = estado.codigoCreado
    if (codigo != null) {
        val avisoFotos = if (estado.fotosNoSubidas > 0) {
            "\n\n${estado.fotosNoSubidas} foto(s) no se pudieron subir. Puedes avisar por un comentario en el ticket."
        } else ""
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Ticket creado") },
            text = {
                Text("Tu solicitud quedó registrada con el número $codigo. Puedes revisar su avance en \"Mis solicitudes\".$avisoFotos")
            },
            confirmButton = {
                TextButton(onClick = onVolver) { Text("Aceptar") }
            }
        )
    }
}
