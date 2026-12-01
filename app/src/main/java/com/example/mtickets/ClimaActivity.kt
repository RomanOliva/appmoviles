package com.example.mtickets

import android.os.Bundle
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mtickets.data.Clima
import com.example.mtickets.data.ClimaDia
import com.example.mtickets.network.Red
import com.example.mtickets.ui.componentes.BarraSuperior
import com.example.mtickets.ui.componentes.SeccionCard
import com.example.mtickets.ui.theme.MTicketsTheme
import com.example.mtickets.viewmodel.ClimaViewModel
import com.example.mtickets.viewmodel.ViewModelFactory
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

class ClimaActivity : ComponentActivity() {

    private val vm: ClimaViewModel by viewModels { ViewModelFactory(Red.obtener(applicationContext)) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MTicketsTheme {
                PantallaClima(vm = vm, onVolver = { finish() })
            }
        }
    }
}

@Composable
fun PantallaClima(vm: ClimaViewModel, onVolver: () -> Unit) {
    val estado by vm.estado.collectAsState()

    Scaffold(topBar = { BarraSuperior(titulo = "Clima en Santiago", onVolver = onVolver) }) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            val clima = estado.clima
            when {
                estado.cargando -> Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator()
                    Text("Consultando el clima…", modifier = Modifier.padding(top = 12.dp))
                }

                estado.error.isNotEmpty() -> Column(
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(estado.error, color = MaterialTheme.colorScheme.error)
                    Button(onClick = { vm.cargar() }, modifier = Modifier.padding(top = 16.dp)) {
                        Text("Reintentar")
                    }
                }

                clima != null -> ContenidoClima(clima)
            }
        }
    }
}

@Composable
private fun ContenidoClima(clima: Clima) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SeccionCard("Ahora") {
            Text(
                text = "${clima.actual.temperatura.redondear()} °C",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(clima.actual.descripcion, style = MaterialTheme.typography.titleMedium)
            Text("Humedad: ${clima.actual.humedad}%", style = MaterialTheme.typography.bodyMedium)
            Text("Viento: ${clima.actual.viento.redondear()} km/h", style = MaterialTheme.typography.bodyMedium)
        }

        SeccionCard("Próximos días") {
            clima.dias.forEach { DiaClima(it) }
        }

        Text(
            text = "Datos: Open-Meteo.com",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DiaClima(dia: ClimaDia) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(nombreDia(dia.fecha), fontWeight = FontWeight.SemiBold)
                Text(dia.descripcion, style = MaterialTheme.typography.bodySmall)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("${dia.minima.redondear()}° / ${dia.maxima.redondear()}°")
                Text("Lluvia: ${dia.probLluvia}%", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

private fun Double.redondear(): Int = Math.round(this).toInt()

private fun nombreDia(iso: String): String = runCatching {
    val f = LocalDate.parse(iso)
    val dia = f.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("es-CL")).replaceFirstChar { it.uppercase() }
    "$dia ${f.dayOfMonth}/${f.monthValue}"
}.getOrDefault(iso)
