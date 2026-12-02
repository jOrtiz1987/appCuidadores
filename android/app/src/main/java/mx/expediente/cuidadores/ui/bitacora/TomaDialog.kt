package mx.expediente.cuidadores.ui.bitacora

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import mx.expediente.cuidadores.data.EstadoToma
import mx.expediente.cuidadores.data.Medicamento
import mx.expediente.cuidadores.data.Toma
import mx.expediente.cuidadores.data.TomaRequest
import mx.expediente.cuidadores.ui.screens.MensajeError

/** Qué toma se está registrando: un horario sugerido, una toma ya capturada o una toma extra. */
data class TomaEnEdicion(val med: Medicamento, val horario: String?, val existente: Toma?)

@Composable
fun TomaDialog(
    vm: BitacoraViewModel,
    edicion: TomaEnEdicion,
    onCerrar: () -> Unit,
) {
    val med = edicion.med
    val existente = edicion.existente
    val horaInicial = existente?.administradaEn?.let { Fechas.horaDe(Fechas.hora(it)) }
        ?: Fechas.horaPropuesta(vm.fecha)

    var estado by remember {
        mutableStateOf(existente?.estado?.let { EstadoToma.de(it) }?.takeIf { it != EstadoToma.PENDIENTE } ?: EstadoToma.ADMINISTRADA)
    }
    var hora by remember { mutableStateOf(horaInicial) }
    var dosis by remember { mutableStateOf(existente?.dosisAdministrada ?: "") }
    var motivo by remember { mutableStateOf(existente?.motivo ?: "") }
    var notas by remember { mutableStateOf(existente?.notas ?: "") }

    val programada = edicion.horario?.let { Fechas.api(vm.fecha, Fechas.horaDe(it)) } ?: existente?.programadaPara
    val pideHora = estado == EstadoToma.ADMINISTRADA || estado == EstadoToma.VOMITADA
    val pideMotivo = estado == EstadoToma.OMITIDA || estado == EstadoToma.RECHAZADA || estado == EstadoToma.SIN_EXISTENCIA

    AlertDialog(
        onDismissRequest = { if (!vm.guardando) onCerrar() },
        title = {
            Column {
                Text(med.medicamento)
                Text(
                    listOfNotNull(med.dosis, med.via, programada?.let { "Horario ${Fechas.hora(it)}" }).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OpcionesChips(
                    opciones = EstadoToma.entries.filter { it != EstadoToma.PENDIENTE }.map { it to it.etiqueta },
                    seleccion = estado,
                    onSeleccion = { if (it != null) estado = it },
                    permitirNinguna = false,
                )
                if (pideHora) CampoHora("Hora", hora, { hora = it })
                if (estado == EstadoToma.ADMINISTRADA) {
                    CampoTexto(dosis, { dosis = it }, "Dosis dada", ayuda = "Solo si fue distinta a la indicada")
                }
                if (pideMotivo) CampoTexto(motivo, { motivo = it }, "Motivo")
                CampoTexto(notas, { notas = it }, "Notas (opcional)", lineas = 2)
                MensajeError(vm.errorGuardar)
            }
        },
        confirmButton = {
            TextButton(
                enabled = !vm.guardando,
                onClick = {
                    val req = TomaRequest(
                        idDetalleReceta = med.id,
                        estado = estado.valor,
                        programadaPara = programada,
                        administradaEn = if (pideHora) Fechas.api(vm.fecha, hora) else null,
                        dosisAdministrada = dosis.oNull(),
                        motivo = motivo.oNull(),
                        notas = notas.oNull(),
                    )
                    vm.registrarToma(req, existente?.id, onCerrar)
                },
            ) { Text(if (vm.guardando) "Guardando…" else "Guardar") }
        },
        dismissButton = { TextButton(onClick = onCerrar, enabled = !vm.guardando) { Text("Cancelar") } },
    )
}
