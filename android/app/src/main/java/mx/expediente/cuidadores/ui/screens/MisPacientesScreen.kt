package mx.expediente.cuidadores.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import mx.expediente.cuidadores.data.MiPaciente

/** Lista de pacientes asignados; tocar uno lo deja como paciente seleccionado. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MisPacientesScreen(
    vm: PacientesViewModel,
    nombreUsuario: String?,
    pacienteSeleccionadoId: String?,
    onSeleccionado: () -> Unit,
    onCerrarSesion: () -> Unit,
) {
    // Se recarga cada vez que se vuelve a esta pantalla (las asignaciones se hacen en la web).
    LaunchedEffect(Unit) { vm.cargarMisPacientes() }
    var porQuitar by remember { mutableStateOf<MiPaciente?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("¿A quién vas a cuidar?")
                        if (nombreUsuario != null) {
                            Text(nombreUsuario, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onCerrarSesion) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Cerrar sesión")
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                vm.cargando && vm.misPacientes.isEmpty() ->
                    CircularProgressIndicator(Modifier.align(Alignment.Center))

                vm.error != null && vm.misPacientes.isEmpty() ->
                    EstadoVacio("No se pudo cargar la lista", vm.error ?: "") {
                        Button(onClick = { vm.cargarMisPacientes() }) { Text("Reintentar") }
                    }

                vm.misPacientes.isEmpty() ->
                    EstadoVacio(
                        "Aún no tienes pacientes",
                        "Pide al médico que te asigne a tu paciente desde la web y luego toca Actualizar.",
                    ) {
                        Button(onClick = { vm.cargarMisPacientes() }) { Text("Actualizar") }
                    }

                else -> LazyColumn(
                    contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item { MensajeError(vm.error) }
                    items(vm.misPacientes, key = { it.id }) { p ->
                        TarjetaMiPaciente(
                            p = p,
                            seleccionado = p.id == pacienteSeleccionadoId,
                            onClick = { vm.seleccionar(p, onSeleccionado) },
                            onQuitar = { porQuitar = p },
                        )
                    }
                }
            }
        }
    }

    porQuitar?.let { p ->
        AlertDialog(
            onDismissRequest = { porQuitar = null },
            title = { Text("Dejar de cuidar") },
            text = { Text("¿Quitar a ${p.nombreCompleto} de tu lista? Su historial se conserva.") },
            confirmButton = {
                TextButton(onClick = { vm.dejarDeCuidar(p); porQuitar = null }) { Text("Quitar") }
            },
            dismissButton = { TextButton(onClick = { porQuitar = null }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun TarjetaMiPaciente(p: MiPaciente, seleccionado: Boolean, onClick: () -> Unit, onQuitar: () -> Unit) {
    Card(
        Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = if (seleccionado) {
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        } else {
            CardDefaults.cardColors()
        },
    ) {
        Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(p.nombreCompleto, style = MaterialTheme.typography.titleMedium)
                val datos = datosPaciente(p.edad, p.genero, p.estado)
                if (datos.isNotEmpty()) Text(datos, style = MaterialTheme.typography.bodyMedium)
                val rol = listOfNotNull(
                    etiquetaTipo(p.tipoCuidador),
                    p.parentesco,
                    if (p.esPrincipal) "Cuidador principal" else null,
                ).joinToString(" · ")
                if (rol.isNotEmpty()) {
                    Text(rol, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                if (seleccionado) Text("Seleccionado", style = MaterialTheme.typography.labelMedium)
            }
            IconButton(onClick = onQuitar) {
                Icon(Icons.Filled.Delete, contentDescription = "Dejar de cuidar a ${p.nombreCompleto}")
            }
        }
    }
}
