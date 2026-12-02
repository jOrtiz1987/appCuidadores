package mx.expediente.cuidadores.ui.bitacora

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import mx.expediente.cuidadores.data.Contacto
import mx.expediente.cuidadores.data.PlanCuidados
import mx.expediente.cuidadores.data.Repositorio
import mx.expediente.cuidadores.ui.screens.EstadoVacio
import mx.expediente.cuidadores.ui.screens.MensajeError

// =====================================================================
// PLAN DE CUIDADOS
// =====================================================================

class PlanViewModel(private val repo: Repositorio, private val pacienteId: String) : ViewModel() {
    var plan by mutableStateOf<PlanCuidados?>(null)
        private set
    var cargado by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var guardando by mutableStateOf(false)
        private set

    fun cargar() {
        error = null
        viewModelScope.launch {
            repo.plan(pacienteId).onSuccess { plan = it; cargado = true }.onFailure { error = it.message }
        }
    }

    fun guardar(p: PlanCuidados, onOk: () -> Unit) {
        if (guardando) return
        guardando = true
        error = null
        viewModelScope.launch {
            repo.guardarPlan(pacienteId, p).onSuccess { onOk(); cargar() }.onFailure { error = it.message }
            guardando = false
        }
    }
}

@Composable
fun PlanScreen(vm: PlanViewModel, soloLectura: Boolean, onVolver: () -> Unit) {
    LaunchedEffect(Unit) { vm.cargar() }
    var editando by remember { mutableStateOf(false) }

    Scaffold(topBar = { BarraFormulario("Plan de cuidados", onVolver) }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                !vm.cargado && vm.error == null -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                !vm.cargado -> EstadoVacio("No se pudo cargar el plan", vm.error ?: "") {
                    Button(onClick = { vm.cargar() }) { Text("Reintentar") }
                }
                editando -> EditarPlan(vm, vm.plan ?: PlanCuidados()) { editando = false }
                else -> VerPlan(vm.plan, soloLectura) { editando = true }
            }
        }
    }
}

private fun etiquetasPlan(p: PlanCuidados): List<Pair<String, String?>> = listOf(
    "Dieta" to p.dieta,
    "Textura de alimentos" to p.texturaAlimentos,
    "Meta de líquidos" to p.metaLiquidosMl?.let { "$it ml al día" },
    "Movilidad" to p.movilidad,
    "Ayudas técnicas" to p.ayudasTecnicas,
    "Riesgo de caídas" to p.riesgoCaidas?.replaceFirstChar { it.uppercase() },
    "Cambios de posición" to p.cambiosPosicionHoras?.takeIf { it > 0 }?.let { "Cada $it h" },
    "Rutina de sueño" to p.rutinaSueno,
    "Gustos y costumbres" to p.preferencias,
    "Qué lo calma" to p.queLoCalma,
    "Voluntad anticipada" to p.directivasAnticipadas,
    "Notas" to p.notas,
)

@Composable
private fun VerPlan(plan: PlanCuidados?, soloLectura: Boolean, onEditar: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val campos = plan?.let { etiquetasPlan(it).filter { (_, v) -> !v.isNullOrBlank() } }.orEmpty()
        if (campos.isEmpty()) {
            Text("Aún no hay plan de cuidados. Es lo que cualquier cuidador nuevo debe saber: dieta, movilidad, qué lo calma…")
        }
        campos.forEach { (titulo, valor) ->
            Column {
                Text(titulo, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text(valor ?: "", style = MaterialTheme.typography.bodyLarge)
            }
        }
        plan?.actualizadoPorNombre?.let {
            Text(
                "Actualizado por $it · ${Fechas.corta(plan?.fechaActualizacion)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (!soloLectura) {
            Button(onClick = onEditar, modifier = Modifier.fillMaxWidth()) { Text(if (campos.isEmpty()) "Llenar plan" else "Editar") }
        }
    }
}

@Composable
private fun EditarPlan(vm: PlanViewModel, p: PlanCuidados, onListo: () -> Unit) {
    var dieta by remember { mutableStateOf(p.dieta ?: "") }
    var textura by remember { mutableStateOf(p.texturaAlimentos ?: "") }
    var meta by remember { mutableStateOf(p.metaLiquidosMl?.toString() ?: "") }
    var movilidad by remember { mutableStateOf(p.movilidad ?: "") }
    var ayudas by remember { mutableStateOf(p.ayudasTecnicas ?: "") }
    var riesgo by remember { mutableStateOf(p.riesgoCaidas) }
    var cambios by remember { mutableStateOf(p.cambiosPosicionHoras?.toString() ?: "") }
    var sueno by remember { mutableStateOf(p.rutinaSueno ?: "") }
    var preferencias by remember { mutableStateOf(p.preferencias ?: "") }
    var calma by remember { mutableStateOf(p.queLoCalma ?: "") }
    var directivas by remember { mutableStateOf(p.directivasAnticipadas ?: "") }
    var notas by remember { mutableStateOf(p.notas ?: "") }
    var errorLocal by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CampoTexto(dieta, { dieta = it }, "Dieta y restricciones", lineas = 2)
        CampoTexto(textura, { textura = it }, "Textura (normal, picada, papilla, espesante)")
        CampoTexto(meta, { meta = it }, "Meta de líquidos al día (ml)", numerico = true)
        CampoTexto(movilidad, { movilidad = it }, "Movilidad (independiente, andadera, silla, encamado)")
        CampoTexto(ayudas, { ayudas = it }, "Ayudas técnicas (órtesis, lentes, auxiliar auditivo…)")
        OpcionesChips(listOf("bajo" to "Bajo", "medio" to "Medio", "alto" to "Alto"), riesgo, { riesgo = it }, "Riesgo de caídas")
        CampoTexto(cambios, { cambios = it }, "Cambios de posición cada (horas)", numerico = true)
        CampoTexto(sueno, { sueno = it }, "Rutina de sueño")
        CampoTexto(preferencias, { preferencias = it }, "Gustos y costumbres", lineas = 2)
        CampoTexto(calma, { calma = it }, "Qué lo calma", lineas = 2)
        CampoTexto(directivas, { directivas = it }, "Voluntad anticipada", lineas = 2)
        CampoTexto(notas, { notas = it }, "Notas", lineas = 2)
        MensajeError(errorLocal ?: vm.error)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onListo) { Text("Cancelar") }
            Button(
                enabled = !vm.guardando,
                onClick = {
                    errorLocal = when {
                        meta.isNotBlank() && meta.aInt() == null -> "La meta de líquidos debe ser un número entero"
                        cambios.isNotBlank() && cambios.aInt() == null -> "Los cambios de posición deben ser un número entero"
                        else -> null
                    }
                    if (errorLocal == null) {
                        vm.guardar(
                            PlanCuidados(
                                dieta = dieta.oNull(), texturaAlimentos = textura.oNull(), metaLiquidosMl = meta.aInt(),
                                movilidad = movilidad.oNull(), ayudasTecnicas = ayudas.oNull(), riesgoCaidas = riesgo,
                                cambiosPosicionHoras = cambios.aInt(), rutinaSueno = sueno.oNull(),
                                preferencias = preferencias.oNull(), queLoCalma = calma.oNull(),
                                directivasAnticipadas = directivas.oNull(), notas = notas.oNull(),
                            ),
                            onListo,
                        )
                    }
                },
            ) { Text(if (vm.guardando) "Guardando…" else "Guardar") }
        }
    }
}

// =====================================================================
// CONTACTOS
// =====================================================================

class ContactosViewModel(private val repo: Repositorio, private val pacienteId: String) : ViewModel() {
    var contactos by mutableStateOf<List<Contacto>>(emptyList())
        private set
    var cargando by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var errorGuardar by mutableStateOf<String?>(null)
    var guardando by mutableStateOf(false)
        private set

    fun cargar() {
        cargando = true
        error = null
        viewModelScope.launch {
            repo.contactos(pacienteId).onSuccess { contactos = it }.onFailure { error = it.message }
            cargando = false
        }
    }

    fun guardar(c: Contacto, onOk: () -> Unit) {
        if (guardando) return
        guardando = true
        errorGuardar = null
        viewModelScope.launch {
            repo.guardarContacto(pacienteId, c).onSuccess { onOk(); cargar() }.onFailure { errorGuardar = it.message }
            guardando = false
        }
    }

    fun borrar(c: Contacto) {
        viewModelScope.launch {
            repo.borrarContacto(pacienteId, c.id).onSuccess { cargar() }.onFailure { error = it.message }
        }
    }
}

@Composable
fun ContactosScreen(vm: ContactosViewModel, soloLectura: Boolean, onVolver: () -> Unit) {
    LaunchedEffect(Unit) { vm.cargar() }
    var editando by remember { mutableStateOf<Contacto?>(null) }
    var porBorrar by remember { mutableStateOf<Contacto?>(null) }
    val context = LocalContext.current

    Scaffold(
        topBar = { BarraFormulario("Contactos", onVolver) },
        floatingActionButton = {
            if (!soloLectura) {
                ExtendedFloatingActionButton(
                    onClick = { vm.errorGuardar = null; editando = Contacto(nombre = "") },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Agregar contacto") },
                )
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                vm.cargando && vm.contactos.isEmpty() -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                vm.contactos.isEmpty() -> EstadoVacio(
                    if (vm.error != null) "No se pudo cargar" else "Sin contactos",
                    vm.error ?: "Agrega a quién llamar en una emergencia y quién es el responsable legal.",
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item { MensajeError(vm.error) }
                    items(vm.contactos, key = { it.id }) { c ->
                        TarjetaContacto(
                            c = c,
                            soloLectura = soloLectura,
                            onLlamar = { tel ->
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$tel")))
                            },
                            onEditar = { vm.errorGuardar = null; editando = c },
                            onBorrar = { porBorrar = c },
                        )
                    }
                }
            }
        }
    }

    editando?.let { c -> ContactoDialog(vm, c, onCerrar = { editando = null }) }

    porBorrar?.let { c ->
        AlertDialog(
            onDismissRequest = { porBorrar = null },
            title = { Text("Quitar contacto") },
            text = { Text("¿Quitar a ${c.nombre}?") },
            confirmButton = { TextButton(onClick = { vm.borrar(c); porBorrar = null }) { Text("Quitar") } },
            dismissButton = { TextButton(onClick = { porBorrar = null }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun TarjetaContacto(
    c: Contacto,
    soloLectura: Boolean,
    onLlamar: (String) -> Unit,
    onEditar: () -> Unit,
    onBorrar: () -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(c.nombre, style = MaterialTheme.typography.titleMedium)
                val etiquetas = listOfNotNull(
                    c.parentesco,
                    c.prioridad?.let { "Prioridad $it" },
                    if (c.esEmergencia) "Emergencias" else null,
                    if (c.esResponsableLegal) "Responsable legal" else null,
                ).joinToString(" · ")
                if (etiquetas.isNotEmpty()) Text(etiquetas, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                listOfNotNull(c.telefono, c.telefonoAlterno, c.email).forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
                c.notas?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
            c.telefono?.let { tel ->
                IconButton(onClick = { onLlamar(tel) }) { Icon(Icons.Filled.Call, contentDescription = "Llamar a ${c.nombre}") }
            }
            if (!soloLectura) {
                IconButton(onClick = onEditar) { Icon(Icons.Filled.Edit, contentDescription = "Editar") }
                IconButton(onClick = onBorrar) { Icon(Icons.Filled.Delete, contentDescription = "Quitar") }
            }
        }
    }
}

@Composable
private fun ContactoDialog(vm: ContactosViewModel, c: Contacto, onCerrar: () -> Unit) {
    var nombre by remember { mutableStateOf(c.nombre) }
    var parentesco by remember { mutableStateOf(c.parentesco ?: "") }
    var telefono by remember { mutableStateOf(c.telefono ?: "") }
    var telefono2 by remember { mutableStateOf(c.telefonoAlterno ?: "") }
    var email by remember { mutableStateOf(c.email ?: "") }
    var emergencia by remember { mutableStateOf(c.esEmergencia) }
    var legal by remember { mutableStateOf(c.esResponsableLegal) }
    var prioridad by remember { mutableStateOf(c.prioridad?.toString() ?: "") }
    var notas by remember { mutableStateOf(c.notas ?: "") }

    AlertDialog(
        onDismissRequest = { if (!vm.guardando) onCerrar() },
        title = { Text(if (c.id > 0) "Editar contacto" else "Nuevo contacto") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CampoTexto(nombre, { nombre = it }, "Nombre")
                CampoTexto(parentesco, { parentesco = it }, "Parentesco o rol (hija, médico…)")
                CampoTexto(telefono, { telefono = it }, "Teléfono", numerico = true)
                CampoTexto(telefono2, { telefono2 = it }, "Teléfono alterno", numerico = true)
                CampoTexto(email, { email = it }, "Correo")
                CampoTexto(prioridad, { prioridad = it }, "Prioridad (1 = llamar primero)", numerico = true)
                CampoSiNo("Contacto de emergencia", emergencia) { emergencia = it }
                CampoSiNo("Responsable legal", legal) { legal = it }
                CampoTexto(notas, { notas = it }, "Notas")
                MensajeError(vm.errorGuardar)
            }
        },
        confirmButton = {
            TextButton(
                enabled = !vm.guardando,
                onClick = {
                    vm.guardar(
                        c.copy(
                            nombre = nombre.trim(),
                            parentesco = parentesco.oNull(),
                            telefono = telefono.oNull(),
                            telefonoAlterno = telefono2.oNull(),
                            email = email.oNull(),
                            esEmergencia = emergencia,
                            esResponsableLegal = legal,
                            prioridad = prioridad.aInt(),
                            notas = notas.oNull(),
                        ),
                        onCerrar,
                    )
                },
            ) { Text(if (vm.guardando) "Guardando…" else "Guardar") }
        },
        dismissButton = { TextButton(onClick = onCerrar, enabled = !vm.guardando) { Text("Cancelar") } },
    )
}
