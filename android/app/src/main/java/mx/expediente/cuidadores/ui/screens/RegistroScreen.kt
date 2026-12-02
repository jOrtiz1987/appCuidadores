package mx.expediente.cuidadores.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

/** Alta de cuidador: crea un usuario con role 'cuidador'. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistroScreen(vm: AuthViewModel, onRegistrado: () -> Unit, onVolver: () -> Unit) {
    var nombre by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmar by rememberSaveable { mutableStateOf("") }
    val cambio: (String) -> Unit = { vm.limpiarError() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nuevo cuidador") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "Con esta cuenta podrás elegir a los pacientes que cuidas.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Campo(nombre, { nombre = it; cambio(it) }, "Nombre completo", habilitado = !vm.cargando)
            Campo(email, { email = it; cambio(it) }, "Correo", tipo = KeyboardType.Email, habilitado = !vm.cargando)
            Campo(password, { password = it; cambio(it) }, "Contraseña (mínimo 8)", esPassword = true, habilitado = !vm.cargando)
            Campo(confirmar, { confirmar = it; cambio(it) }, "Confirmar contraseña", esPassword = true, ultimo = true, habilitado = !vm.cargando)
            MensajeError(vm.error)
            Button(
                onClick = { vm.registrar(nombre, email, password, confirmar, onRegistrado) },
                enabled = !vm.cargando,
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                if (vm.cargando) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Text("Crear cuenta")
            }
        }
    }
}
