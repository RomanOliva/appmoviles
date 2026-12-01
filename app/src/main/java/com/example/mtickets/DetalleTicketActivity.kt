package com.example.mtickets

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mtickets.data.Categoria
import com.example.mtickets.data.ComentarioVista
import com.example.mtickets.data.Estado
import com.example.mtickets.data.HistorialVista
import com.example.mtickets.data.Prioridad
import com.example.mtickets.data.Rol
import com.example.mtickets.data.TicketVista
import com.example.mtickets.data.TipoEvidencia
import com.example.mtickets.data.Usuario
import com.example.mtickets.network.Red
import com.example.mtickets.ui.componentes.BarraSuperior
import com.example.mtickets.ui.componentes.EstadoChip
import com.example.mtickets.ui.componentes.FilaDato
import com.example.mtickets.ui.componentes.GaleriaEvidencias
import com.example.mtickets.ui.componentes.SeccionCard
import com.example.mtickets.ui.componentes.Selector
import com.example.mtickets.ui.componentes.SelectorFotos
import com.example.mtickets.ui.componentes.formatearFecha
import com.example.mtickets.ui.theme.MTicketsTheme
import com.example.mtickets.viewmodel.DetalleViewModel
import com.example.mtickets.viewmodel.ViewModelFactory

class DetalleTicketActivity : ComponentActivity() {

    private val vm: DetalleViewModel by viewModels {
        ViewModelFactory(Red.obtener(applicationContext), intent.getIntExtra(EXTRA_TICKET_ID, -1))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MTicketsTheme {
                PantallaDetalle(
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
fun PantallaDetalle(vm: DetalleViewModel, onVolver: () -> Unit, onSesionVencida: () -> Unit) {
    val context = LocalContext.current
    val estado by vm.estado.collectAsState()

    LaunchedEffect(estado.sesionVencida) {
        if (estado.sesionVencida) onSesionVencida()
    }

    LaunchedEffect(estado.mensaje) {
        val mensaje = estado.mensaje
        if (mensaje != null) {
            Toast.makeText(context, mensaje, Toast.LENGTH_LONG).show()
            vm.mensajeMostrado()
        }
    }

    val detalle = estado.detalle
    val usuario = estado.usuario

    Scaffold(
        topBar = { BarraSuperior(titulo = detalle?.ticket?.codigo ?: "Ticket", onVolver = onVolver) }
    ) { innerPadding ->
        if (detalle == null || usuario == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                when {
                    estado.cargando -> Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = "Cargando… si el servidor estaba inactivo puede tardar hasta un minuto.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    else -> Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(text = estado.error.ifBlank { "No se encontró el ticket" })
                        OutlinedButton(onClick = { vm.cargar() }) { Text("Reintentar") }
                    }
                }
            }
        } else {
            val t = detalle.ticket
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ResumenTicket(t)

                GaleriaEvidencias(
                    titulo = "Fotografías del problema",
                    rutas = estado.rutasFotos(TipoEvidencia.PROBLEMA)
                )
                GaleriaEvidencias(
                    titulo = "Evidencia de la solución",
                    rutas = estado.rutasFotos(TipoEvidencia.SOLUCION)
                )

                when (usuario.rol) {
                    Rol.ADMINISTRADOR -> PanelAdministrador(
                        ticket = t,
                        categorias = estado.categorias,
                        responsables = estado.responsables,
                        ocupado = estado.ocupado,
                        onGuardar = { categoriaId, prioridad, responsableId, nuevoEstado ->
                            vm.gestionar(categoriaId, prioridad, responsableId, nuevoEstado)
                        },
                        onCerrar = { categoriaId, prioridad, responsableId ->
                            vm.cerrar(categoriaId, prioridad, responsableId)
                        },
                        onCancelar = { vm.cancelar(it) }
                    )

                    Rol.RESPONSABLE -> PanelResponsable(
                        ticket = t,
                        ocupado = estado.ocupado,
                        onIniciar = { vm.iniciar() },
                        onMateriales = { vm.solicitarMateriales(it) },
                        onSolucionar = { acciones, fotos -> vm.solucionar(acciones, fotos) },
                        onDevolver = { vm.devolver(it) }
                    )

                    Rol.SOLICITANTE -> PanelSolicitante(
                        ticket = t,
                        ocupado = estado.ocupado,
                        onCancelar = { vm.cancelar(it) },
                        onConfirmar = { vm.confirmar() },
                        onRechazar = { vm.rechazar(it) }
                    )
                }

                SeccionHistorial(detalle.historial)

                val cerrado = t.estado == Estado.CERRADO || t.estado == Estado.CANCELADO
                SeccionComentarios(
                    comentarios = detalle.comentarios,
                    habilitado = !cerrado,
                    ocupado = estado.ocupado,
                    onEnviar = { vm.comentar(it) }
                )
            }
        }
    }
}

@Composable
fun ResumenTicket(t: TicketVista) {
    SeccionCard(titulo = t.titulo) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = t.codigo,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            EstadoChip(t.estado)
        }
        HorizontalDivider()

        val ubicacion = if (t.detalleUbicacion.isNotBlank()) "${t.ubicacion} (${t.detalleUbicacion})" else t.ubicacion
        FilaDato("Categoría", t.categoria)
        FilaDato("Ubicación", ubicacion)
        FilaDato("Prioridad", t.prioridad?.etiqueta ?: "Sin definir")
        FilaDato("Solicitante", "${t.solicitante} · ${t.cargoSolicitante}")
        FilaDato("Responsable", t.responsable ?: "Sin asignar")
        FilaDato("Creado", formatearFecha(t.fechaCreacion))
        if (t.fechaAsignacion != null) FilaDato("Asignado", formatearFecha(t.fechaAsignacion))
        if (t.fechaSolucion != null) FilaDato("Solucionado", formatearFecha(t.fechaSolucion))
        if (t.fechaCierre != null) FilaDato("Cerrado", formatearFecha(t.fechaCierre))
        if (t.materiales.isNotBlank()) FilaDato("Requiere", t.materiales)

        HorizontalDivider()
        Text(text = "Descripción", style = MaterialTheme.typography.labelLarge)
        Text(text = t.descripcion)
    }
}

@Composable
fun SeccionHistorial(historial: List<HistorialVista>) {
    SeccionCard(titulo = "Historial de estados") {
        if (historial.isEmpty()) {
            Text("Sin movimientos")
        }
        historial.forEach { h ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                EstadoChip(h.estado)
                Column(horizontalAlignment = Alignment.End) {
                    Text(text = h.usuario, style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = formatearFecha(h.fecha),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun SeccionComentarios(
    comentarios: List<ComentarioVista>,
    habilitado: Boolean,
    ocupado: Boolean,
    onEnviar: (String) -> Unit
) {
    var texto by rememberSaveable { mutableStateOf("") }

    SeccionCard(titulo = "Comentarios") {
        if (comentarios.isEmpty()) {
            Text("Aún no hay comentarios")
        }
        comentarios.forEach { c ->
            Column {
                Text(
                    text = "${c.autor} (${c.rol.etiqueta}) · ${formatearFecha(c.fecha)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(text = c.texto)
            }
        }

        HorizontalDivider()

        if (habilitado) {
            OutlinedTextField(
                value = texto,
                onValueChange = { texto = it },
                label = { Text("Escribe un comentario") },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    onEnviar(texto.trim())
                    texto = ""
                },
                enabled = texto.isNotBlank() && !ocupado,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Enviar comentario")
            }
        } else {
            Text(
                text = "El ticket está cerrado o cancelado: ya no admite comentarios.",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
fun DialogoMotivo(
    titulo: String,
    etiqueta: String,
    textoConfirmar: String,
    onConfirmar: (String) -> Unit,
    onCerrar: () -> Unit
) {
    var motivo by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text(titulo) },
        text = {
            OutlinedTextField(
                value = motivo,
                onValueChange = { motivo = it.take(1000) },
                label = { Text(etiqueta) },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                enabled = motivo.isNotBlank(),
                onClick = {
                    onConfirmar(motivo.trim())
                    onCerrar()
                }
            ) { Text(textoConfirmar) }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) { Text("Volver") }
        }
    )
}

@Composable
fun PanelAdministrador(
    ticket: TicketVista,
    categorias: List<Categoria>,
    responsables: List<Usuario>,
    ocupado: Boolean,
    onGuardar: (categoriaId: Int, prioridad: Prioridad?, responsableId: Int?, estado: Estado) -> Unit,
    onCerrar: (categoriaId: Int, prioridad: Prioridad?, responsableId: Int?) -> Unit,
    onCancelar: (String) -> Unit
) {
    var categoria by remember(ticket, categorias) { mutableStateOf(categorias.find { it.id == ticket.categoriaId }) }
    var prioridad by remember(ticket) { mutableStateOf(ticket.prioridad) }
    var responsable by remember(ticket, responsables) { mutableStateOf(responsables.find { it.id == ticket.responsableId }) }
    var estado by remember(ticket) { mutableStateOf(ticket.estado) }
    var pidiendoMotivo by remember { mutableStateOf(false) }

    val bloqueado = ticket.estado == Estado.CERRADO || ticket.estado == Estado.CANCELADO

    SeccionCard(titulo = "Gestión del ticket (administrador)") {
        if (bloqueado) {
            Text("Este ticket está ${ticket.estado.etiqueta.lowercase()} y ya no admite cambios.")
        } else {
            val categoriaId = categoria?.id ?: ticket.categoriaId

            Selector(
                etiqueta = "Categoría (confirmar)",
                opciones = categorias,
                seleccionado = categoria,
                texto = { it.nombre },
                onSeleccion = { categoria = it }
            )
            Selector(
                etiqueta = "Prioridad",
                opciones = Prioridad.entries,
                seleccionado = prioridad,
                texto = { it.etiqueta },
                onSeleccion = { prioridad = it },
                textoVacio = "Sin definir"
            )
            Selector(
                etiqueta = "Responsable (asignar o reasignar)",
                opciones = responsables,
                seleccionado = responsable,
                texto = { "${it.nombre} · ${it.cargo}" },
                onSeleccion = { responsable = it },
                textoVacio = "Sin asignar"
            )
            Selector(
                etiqueta = "Estado",
                opciones = Estado.entries.filter { it != Estado.CANCELADO },
                seleccionado = estado,
                texto = { it.etiqueta },
                onSeleccion = { if (it != null) estado = it }
            )

            Button(
                onClick = { onGuardar(categoriaId, prioridad, responsable?.id, estado) },
                enabled = !ocupado,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Guardar cambios")
            }

            if (ticket.estado == Estado.SOLUCIONADO) {
                OutlinedButton(
                    onClick = { onCerrar(categoriaId, prioridad, responsable?.id) },
                    enabled = !ocupado,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Confirmar solución y cerrar ticket")
                }
            }

            TextButton(
                onClick = { pidiendoMotivo = true },
                enabled = !ocupado,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Cancelar ticket", color = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (pidiendoMotivo) {
        DialogoMotivo(
            titulo = "Cancelar ticket",
            etiqueta = "Motivo de la cancelación",
            textoConfirmar = "Cancelar ticket",
            onConfirmar = onCancelar,
            onCerrar = { pidiendoMotivo = false }
        )
    }
}

@Composable
fun PanelResponsable(
    ticket: TicketVista,
    ocupado: Boolean,
    onIniciar: () -> Unit,
    onMateriales: (String) -> Unit,
    onSolucionar: (acciones: String, fotos: List<String>) -> Unit,
    onDevolver: (String) -> Unit
) {
    var materiales by rememberSaveable { mutableStateOf("") }
    var acciones by rememberSaveable { mutableStateOf("") }
    var fotos by rememberSaveable { mutableStateOf(listOf<String>()) }
    var devolviendo by remember { mutableStateOf(false) }

    SeccionCard(titulo = "Trabajo del responsable") {
        when (ticket.estado) {
            Estado.ASIGNADO -> {
                Text("Cuando comiences a trabajar en este problema, cambia el estado a \"En proceso\".")
                Button(
                    onClick = onIniciar,
                    enabled = !ocupado,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Iniciar trabajo (En proceso)")
                }
                TextButton(
                    onClick = { devolviendo = true },
                    enabled = !ocupado,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Devolver al administrador")
                }
            }

            Estado.EN_PROCESO -> {
                OutlinedTextField(
                    value = materiales,
                    onValueChange = { materiales = it },
                    label = { Text("Materiales o información que necesitas") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        onMateriales(materiales.trim())
                        materiales = ""
                    },
                    enabled = materiales.isNotBlank() && !ocupado,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Informar que necesito materiales")
                }

                HorizontalDivider()

                Text("Evidencia de la reparación (opcional)", style = MaterialTheme.typography.titleSmall)
                SelectorFotos(rutas = fotos, onCambio = { fotos = it })

                OutlinedTextField(
                    value = acciones,
                    onValueChange = { acciones = it },
                    label = { Text("Acciones realizadas") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onSolucionar(acciones.trim(), fotos)
                        acciones = ""
                        fotos = emptyList()
                    },
                    enabled = acciones.isNotBlank() && !ocupado,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Marcar como solucionado")
                }

                TextButton(
                    onClick = { devolviendo = true },
                    enabled = !ocupado,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Devolver al administrador")
                }
            }

            Estado.SOLUCIONADO -> {
                Text("Marcaste este ticket como solucionado. Queda pendiente la confirmación del solicitante o el cierre por parte del administrador.")
            }

            else -> {
                Text("Este ticket está ${ticket.estado.etiqueta.lowercase()}.")
            }
        }
    }

    if (devolviendo) {
        DialogoMotivo(
            titulo = "Devolver ticket",
            etiqueta = "Motivo de la devolución",
            textoConfirmar = "Devolver",
            onConfirmar = onDevolver,
            onCerrar = { devolviendo = false }
        )
    }
}

@Composable
fun PanelSolicitante(
    ticket: TicketVista,
    ocupado: Boolean,
    onCancelar: (String) -> Unit,
    onConfirmar: () -> Unit,
    onRechazar: (String) -> Unit
) {
    var cancelando by remember { mutableStateOf(false) }
    var rechazando by remember { mutableStateOf(false) }

    val puedeCancelar = ticket.estado == Estado.PENDIENTE || ticket.estado == Estado.REVISADO
    val puedeResponder = ticket.estado == Estado.SOLUCIONADO
    if (!puedeCancelar && !puedeResponder) return

    SeccionCard(titulo = "Tu solicitud") {
        if (puedeCancelar) {
            Text("Mientras no esté asignada puedes cancelar la solicitud.")
            OutlinedButton(
                onClick = { cancelando = true },
                enabled = !ocupado,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Cancelar solicitud", color = MaterialTheme.colorScheme.error)
            }
        }

        if (puedeResponder) {
            Text("El responsable indicó que el problema quedó solucionado. ¿Estás de acuerdo?")
            Button(
                onClick = onConfirmar,
                enabled = !ocupado,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Confirmar solución")
            }
            OutlinedButton(
                onClick = { rechazando = true },
                enabled = !ocupado,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Rechazar solución")
            }
        }
    }

    if (cancelando) {
        DialogoMotivo(
            titulo = "Cancelar solicitud",
            etiqueta = "Motivo de la cancelación",
            textoConfirmar = "Cancelar solicitud",
            onConfirmar = onCancelar,
            onCerrar = { cancelando = false }
        )
    }
    if (rechazando) {
        DialogoMotivo(
            titulo = "Rechazar solución",
            etiqueta = "¿Qué sigue sin funcionar?",
            textoConfirmar = "Rechazar",
            onConfirmar = onRechazar,
            onCerrar = { rechazando = false }
        )
    }
}
