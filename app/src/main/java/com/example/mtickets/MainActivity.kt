package com.example.mtickets

import android.content.Intent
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.mtickets.network.Red
import com.example.mtickets.ui.componentes.BarraSuperior
import com.example.mtickets.ui.theme.MTicketsTheme
import com.example.mtickets.viewmodel.LoginViewModel
import com.example.mtickets.viewmodel.ViewModelFactory
import com.example.mtickets.viewmodel.validarLogin

class MainActivity : ComponentActivity() {

    private val vm: LoginViewModel by viewModels { ViewModelFactory(Red.obtener(applicationContext)) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MTicketsTheme {
                PantallaLogin(vm)
            }
        }
    }
}

@Composable
fun PantallaLogin(vm: LoginViewModel) {
    val context = LocalContext.current
    val estado by vm.estado.collectAsState()

    var correo by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(estado.usuario) {
        val usuario = estado.usuario
        if (usuario != null) {
            val intent = Intent(context, ListaTicketsActivity::class.java)
            intent.putExtra(EXTRA_USUARIO_ID, usuario.id)
            context.startActivity(intent)
            password = ""
            vm.navegacionRealizada()
        }
    }

    Scaffold(
        topBar = { BarraSuperior("MTickets") }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Solicitudes de mantención",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Escuela Escritora Marcela Paz",
                style = MaterialTheme.typography.bodyMedium
            )

            OutlinedTextField(
                value = correo,
                onValueChange = {
                    correo = it
                    vm.limpiarError()
                },
                label = { Text("Correo electrónico") },
                singleLine = true,
                enabled = !estado.cargando,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    vm.limpiarError()
                },
                label = { Text("Contraseña") },
                singleLine = true,
                enabled = !estado.cargando,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth()
            )

            if (estado.error.isNotEmpty()) {
                Text(text = estado.error, color = MaterialTheme.colorScheme.error)
            }

            if (estado.cargando) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    Text(
                        text = "Conectando con el servidor… la primera vez puede tardar hasta un minuto.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Button(
                onClick = { vm.ingresar(correo, password) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !estado.cargando && validarLogin(correo, password)
            ) {
                Text("Ingresar")
            }
        }
    }
}
