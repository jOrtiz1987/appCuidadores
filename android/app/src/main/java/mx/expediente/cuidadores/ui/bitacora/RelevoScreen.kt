package mx.expediente.cuidadores.ui.bitacora

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import mx.expediente.cuidadores.data.Cuidador
import mx.expediente.cuidadores.data.Relevo
import mx.expediente.cuidadores.data.RelevoRequest
import mx.expediente.cuidadores.data.Repositorio
import mx.expediente.cuidadores.data.ResumenRelevo
import mx.expediente.cuidadores.data.EstadoToma
import mx.expediente.cuidadores.ui.screens.MensajeError
import mx.expediente.cuidadores.ui.screens.TarjetaRelevo

class RelevoViewModel(private val repo: Repositorio, private val pacienteId: String) : ViewModel() {
    var cuidadores by mutableStateOf<List<Cuidador>>(emptyList())
        private set
    var resumen by mutableStateOf<ResumenRelevo?>(null)
        private set
    var historial by mutableStateOf<List<Relevo>>(emptyList())
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var guardando by mutableStateOf(false)
        private set

    fun cargar() {
        error = null
        viewModelScope.launch {
            repo.cuidadores(pacienteId).onSuccess { cuidadores = it.filterNot { c -> c.soyYo } }.onFailure { error = it.message }
            repo.resumenRelevo(pacienteId, Fechas.ahora()).onSuccess { resumen = it }.onFailure { error = it.message }
            repo.relevos(pacienteId).onSuccess { historial = it }.onFailure { error = it.message }
        }
    }

    fun entregar(r: RelevoRequest, onOk: () -> Unit) {
        if (guardando) return
        guardando = true
        error = null
        viewModelScope.launch {
            repo.entregarRelevo(pacienteId, r).onSuccess { onOk() }.onFailure { error = it.message }
            guardando = false
        }
    }
}

/** Entregar el relevo (SBAR) y ver los relevos anteriores. */
@Composable
fun RelevoScreen(vm: RelevoViewModel, hayTurno: Boolean, onListo: () -> Unit) {
    LaunchedEffect(Unit) { vm.cargar() }
    var recibe by remember { mutableStateOf<String?>(null) }
    var s by remember { mutableStateOf("") }
    var b by remember { mutableStateOf("") }
    var a by remember { mutableStateOf("") }
    var r by remember { mutableStateOf("") }
    var terminarTurno by remember { mutableStateOf(true) }
    var errorLocal by remember { mutableStateOf<String?>(null) }

    Scaffold(topBar = { BarraFormulario("Relevo", onListo) }) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { vm.resumen?.let { TarjetaResumen(it) } }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TituloSeccion("Entregar relevo")
                    OpcionesChips(
                        opciones = vm.cuidadores.map { it.id to it.name },
                        seleccion = recibe,
                        onSeleccion = { recibe = it },
                        titulo = if (vm.cuidadores.isEmpty()) "No hay otros cuidadores; cualquiera que se agregue podrá recibirlo"
                        else "¿Quién lo recibe? (si no eliges, cualquier cuidador puede confirmarlo)",
                    )
                    CampoTexto(s, { s = it }, "S · ¿Cómo está ahora?", lineas = 2, ayuda = "Obligatorio")
                    CampoTexto(b, { b = it }, "B · ¿Qué pasó en el turno?", lineas = 3)
                    CampoTexto(a, { a = it }, "A · ¿Qué te preocupa?", lineas = 2)
                    CampoTexto(r, { r = it }, "R · Pendientes y qué vigilar", lineas = 2)
                    if (hayTurno) CampoSiNo("Terminar mi turno al entregar", terminarTurno) { terminarTurno = it }
                    MensajeError(errorLocal ?: vm.error)
                    Button(
                        onClick = {
                            errorLocal = if (s.isBlank()) "Escribe cómo está el paciente ahora" else null
                            if (errorLocal == null) {
                                vm.entregar(
                                    RelevoRequest(
                                        recibe = recibe,
                                        situacion = s.trim(),
                                        antecedentes = b.oNull(),
                                        evaluacion = a.oNull(),
                                        recomendaciones = r.oNull(),
                                        fechaHora = Fechas.ahora(),
                                        terminarTurno = terminarTurno,
                                    ),
                                    onListo,
                                )
                            }
                        },
                        enabled = !vm.guardando,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(if (vm.guardando) "Guardando…" else "Entregar relevo") }
                }
            }
            if (vm.historial.isNotEmpty()) {
                item { TituloSeccion("Relevos anteriores") }
                items(vm.historial, key = { it.id }) { TarjetaRelevo(it, onConfirmar = null) }
            }
        }
    }
}

/** Lo capturado desde el último relevo, para tenerlo a la vista al llenar el SBAR. */
@Composable
private fun TarjetaResumen(res: ResumenRelevo) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Desde ${Fechas.corta(res.desde)} se registró:", style = MaterialTheme.typography.titleSmall)
            if (res.tomas.isEmpty()) {
                Text("• Sin tomas de medicamento")
            } else {
                res.tomas.forEach { t ->
                    val estado = EstadoToma.de(t.estado).etiqueta.lowercase()
                    Text("• ${Fechas.hora(t.hora)} ${t.medicamento ?: "Medicamento"}: $estado" + (t.motivo?.let { " ($it)" } ?: ""))
                }
            }
            res.registros.forEach { c ->
                val extra = if (c.tipo == "hidratacion" && c.ml != null) " (${c.ml.limpio()} ml)" else ""
                Text("• ${TipoRegistro.de(c.tipo).etiqueta}: ${c.veces}$extra")
            }
            if (res.signosCapturados > 0) {
                Text("• Signos: ${res.signosCapturados}" + if (res.signosFueraDeRango > 0) ", ${res.signosFueraDeRango} fuera de rango" else "")
            }
            res.incidentes.forEach { i -> Text("• ${etiquetaIncidente(i.tipo)} a las ${Fechas.hora(i.fechaHora)} (${etiquetaEstadoIncidente(i.estado)})") }
            if (res.alertasPendientes > 0) Text("• Alertas sin atender: ${res.alertasPendientes}")
        }
    }
}
