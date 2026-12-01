package com.example.mtickets

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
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
import androidx.compose.ui.unit.dp
import com.example.mtickets.network.Red
import com.example.mtickets.ui.componentes.BarraSuperior
import com.example.mtickets.ui.theme.MTicketsTheme
import com.example.mtickets.viewmodel.CatalogosViewModel
import com.example.mtickets.viewmodel.ItemCatalogo
import com.example.mtickets.viewmodel.TipoCatalogo
import com.example.mtickets.viewmodel.ViewModelFactory
import com.example.mtickets.viewmodel.validarNombreCatalogo

class CatalogosActivity : ComponentActivity() {

    private val vm: CatalogosViewModel by viewModels { ViewModelFactory(Red.obtener(applicationContext)) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MTicketsTheme {
                PantallaCatalogos(vm = vm, onVolver = { finish() })
            }
        }
    }
}

@Composable
fun PantallaCatalogos(vm: CatalogosViewModel, onVolver: () -> Unit) {
    val estado by vm.estado.collectAsState()
    val snackbar = remember { SnackbarHostState() }

    var edicion by remember { mutableStateOf<ItemCatalogo?>(null) }
    var porEliminar by remember { mutableStateOf<ItemCatalogo?>(null) }

    LaunchedEffect(estado.sesionVencida) {
        if (estado.sesionVencida) onVolver()
    }
    LaunchedEffect(estado.mensaje) {
        if (estado.mensaje.isNotEmpty()) {
            snackbar.showSnackbar(estado.mensaje)
            vm.mensajeMostrado()
        }
    }

    Scaffold(
        topBar = { BarraSuperior(titulo = "Categorías y ubicaciones", onVolver = onVolver) },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            if (estado.esAdministrador) {
                ExtendedFloatingActionButton(
                    onClick = { edicion = ItemCatalogo(-1, "") },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Agregar ${estado.tipo.singular}") }
                )
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (!estado.esAdministrador) {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text("Solo el administrador puede editar estos datos.")
                }
                return@Column
            }

            PrimaryTabRow(selectedTabIndex = estado.tipo.ordinal) {
                TipoCatalogo.entries.forEach { tipo ->
                    Tab(
                        selected = estado.tipo == tipo,
                        onClick = { vm.cambiarTipo(tipo) },
                        text = { Text(tipo.plural) }
                    )
                }
            }

            if (estado.guardando || (estado.cargando && estado.items.isNotEmpty())) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (estado.error.isNotEmpty() && estado.items.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(estado.error, color = MaterialTheme.colorScheme.error)
                    Button(onClick = { vm.cargar() }, modifier = Modifier.padding(top = 16.dp)) {
                        Text("Reintentar")
                    }
                }
            } else if (estado.cargando && estado.items.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                if (estado.error.isNotEmpty()) {
                    Text(
                        text = estado.error,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)
                    )
                }
                if (estado.items.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text("No hay ${estado.tipo.plural.lowercase()} registradas.")
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(estado.items, key = { it.id }) { item ->
                            FilaCatalogo(
                                item = item,
                                onEditar = { edicion = item },
                                onEliminar = { porEliminar = item }
                            )
                        }
                    }
                }
            }
        }
    }

    edicion?.let { item ->
        DialogoNombre(
            titulo = if (item.id < 0) "Nueva ${estado.tipo.singular}" else "Editar ${estado.tipo.singular}",
            inicial = item.nombre,
            onCancelar = { edicion = null },
            onGuardar = { nombre ->
                if (item.id < 0) vm.crear(nombre) else vm.editar(item.id, nombre)
                edicion = null
            }
        )
    }

    porEliminar?.let { item ->
        AlertDialog(
            onDismissRequest = { porEliminar = null },
            title = { Text("Eliminar ${estado.tipo.singular}") },
            text = { Text("¿Eliminar \"${item.nombre}\"? Si hay tickets que la usan, el servidor no lo permitirá.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.eliminar(item.id)
                    porEliminar = null
                }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { porEliminar = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun FilaCatalogo(item: ItemCatalogo, onEditar: () -> Unit, onEliminar: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = item.nombre,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onEditar) {
                Icon(Icons.Default.Edit, contentDescription = "Editar ${item.nombre}")
            }
            IconButton(onClick = onEliminar) {
                Icon(Icons.Default.Delete, contentDescription = "Eliminar ${item.nombre}")
            }
        }
    }
}

@Composable
private fun DialogoNombre(
    titulo: String,
    inicial: String,
    onCancelar: () -> Unit,
    onGuardar: (String) -> Unit
) {
    var nombre by remember { mutableStateOf(inicial) }
    var tocado by remember { mutableStateOf(false) }
    val error = if (tocado) validarNombreCatalogo(nombre) else null

    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(titulo) },
        text = {
            OutlinedTextField(
                value = nombre,
                onValueChange = {
                    nombre = it
                    tocado = true
                },
                label = { Text("Nombre") },
                singleLine = true,
                isError = error != null,
                supportingText = { if (error != null) Text(error) },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onGuardar(nombre) },
                enabled = validarNombreCatalogo(nombre) == null
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onCancelar) { Text("Cancelar") } }
    )
}
