package mx.expediente.cuidadores.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import mx.expediente.cuidadores.data.Alerta
import mx.expediente.cuidadores.data.Dia
import mx.expediente.cuidadores.data.EstadoToma
import mx.expediente.cuidadores.data.Incidente
import mx.expediente.cuidadores.data.Lectura
import mx.expediente.cuidadores.data.Medicamento
import mx.expediente.cuidadores.data.Registro
import mx.expediente.cuidadores.data.Toma
import mx.expediente.cuidadores.ui.bitacora.BitacoraViewModel
import mx.expediente.cuidadores.ui.bitacora.Fechas
import mx.expediente.cuidadores.ui.bitacora.TipoRegistro
import mx.expediente.cuidadores.ui.bitacora.TituloSeccion
import mx.expediente.cuidadores.ui.bitacora.TomaEnEdicion
import mx.expediente.cuidadores.ui.bitacora.etiquetaIncidente
import mx.expediente.cuidadores.ui.bitacora.limpio
import java.time.LocalTime

/** Una toma del día: horario sugerido (con o sin captura) o toma extra ya registrada. */
internal data class TomaDelDia(val med: Medicamento, val horario: String?, val toma: Toma?) {
    val pendiente: Boolean get() = EstadoToma.de(toma?.estado) == EstadoToma.PENDIENTE
    val hora: String get() = horario ?: Fechas.hora(toma?.administradaEn ?: toma?.programadaPara)
    fun edicion() = TomaEnEdicion(med, horario, toma)
}

internal fun tomasDelDia(dia: Dia): List<TomaDelDia> = dia.medicamentos.flatMap { m ->
    val porHorario = m.horarios.map { h -> TomaDelDia(m, h, m.tomas.firstOrNull { Fechas.hora(it.programadaPara) == h }) }
    val usadas = porHorario.mapNotNull { it.toma?.id }.toSet()
    porHorario + m.tomas.filter { it.id !in usadas }.map { TomaDelDia(m, null, it) }
}.sortedBy { it.hora }

private fun TipoRegistro.corta() = etiqueta.substringBefore(" (")

private fun Modifier.alTocar(activo: Boolean, accion: () -> Unit) = if (activo) clickable(onClick = accion) else this

private val ANCHO_HORA = 56.dp

@Composable
private fun Tarjeta(onClick: (() -> Unit)? = null, contenido: @Composable ColumnScope.() -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            Modifier.fillMaxWidth().alTocar(onClick != null) { onClick?.invoke() }.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = contenido,
        )
    }
}

@Composable
private fun Tenue(texto: String) {
    Text(texto, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** Reparte los elementos en filas de tres columnas del mismo ancho. */
@Composable
private fun <T> TresColumnas(elementos: List<T>, celda: @Composable (T, Modifier) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        elementos.chunked(3).forEach { fila ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                fila.forEach { celda(it, Modifier.weight(1f)) }
                repeat(3 - fila.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

// ---------------------------------------------------------------------
// Resumen
// ---------------------------------------------------------------------

internal fun LazyListScope.tabResumen(
    vm: BitacoraViewModel,
    dia: Dia,
    onSignos: () -> Unit,
    onLiquidos: () -> Unit,
    onRelevo: () -> Unit,
    onToma: (TomaEnEdicion) -> Unit,
    onMedicinas: () -> Unit,
    onSalud: () -> Unit,
) {
    val escribe = !dia.soloLectura
    if (dia.relevosPorConfirmar.isNotEmpty()) {
        item { TituloSeccion("Relevo por recibir") }
        items(dia.relevosPorConfirmar, key = { "rel${it.id}" }) { r ->
            TarjetaRelevo(r, onConfirmar = if (escribe) ({ vm.confirmarRelevo(r.id) }) else null)
        }
    }
    if (dia.alertas.isNotEmpty()) item(key = "alertas") { TarjetaAlertas(dia.alertas, vm, escribe) }
    item(key = "medicinas") { ResumenMedicinas(vm, dia, escribe, onToma, onMedicinas) }
    item(key = "liquidos") { ResumenLiquidos(dia, if (escribe) onLiquidos else null) }
    item(key = "signos") {
        val ultima = dia.signos.maxByOrNull { it.fechaRegistro ?: "" }
        if (ultima != null) {
            TarjetaSignos(ultima, titulo = "Últimos signos", onClick = onSalud)
        } else {
            Tarjeta {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Signos vitales", style = MaterialTheme.typography.titleMedium)
                        Tenue("Sin mediciones este día")
                    }
                    if (escribe) TextButton(onClick = onSignos) { Text("Medir") }
                }
            }
        }
    }
    val abiertos = dia.incidentes.filter { it.estado != "cerrado" }
    if (abiertos.isNotEmpty()) {
        item(key = "incidentes") {
            Tarjeta(onClick = onSalud) {
                Text(
                    if (abiertos.size == 1) "1 incidente sin cerrar" else "${abiertos.size} incidentes sin cerrar",
                    style = MaterialTheme.typography.titleMedium,
                )
                abiertos.forEach { i -> Tenue(tituloIncidente(i)) }
            }
        }
    }
    if (vm.esHoy && escribe) item(key = "turno") { TarjetaTurno(vm, dia, onRelevo) }
}

@Composable
private fun ResumenMedicinas(
    vm: BitacoraViewModel,
    dia: Dia,
    escribe: Boolean,
    onToma: (TomaEnEdicion) -> Unit,
    onVerTodas: () -> Unit,
) {
    val conHorario = tomasDelDia(dia).filter { it.horario != null }
    val pendientes = conHorario.filter { it.pendiente }
    Tarjeta {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Medicinas", style = MaterialTheme.typography.titleMedium)
                if (conHorario.isNotEmpty()) {
                    Tenue("${conHorario.size - pendientes.size} de ${conHorario.size} tomas registradas")
                } else {
                    Tenue(if (dia.medicamentos.isEmpty()) "Sin medicamentos vigentes" else "Sin tomas con horario")
                }
            }
            TextButton(onClick = onVerTodas) { Text("Ver todas") }
        }
        pendientes.take(3).forEach { FilaToma(it, vm.esHoy, escribe, onToma) }
        if (pendientes.size > 3) Tenue("Y ${pendientes.size - 3} pendientes más")
    }
}

@Composable
private fun ResumenLiquidos(dia: Dia, onAgregar: (() -> Unit)?) {
    Tarjeta {
        val meta = dia.metaLiquidosMl?.takeIf { it > 0 }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Líquidos", style = MaterialTheme.typography.titleMedium)
                Tenue(if (meta != null) "${dia.liquidosMl.limpio()} de $meta ml" else "${dia.liquidosMl.limpio()} ml")
            }
            if (onAgregar != null) TextButton(onClick = onAgregar) { Text("Agregar") }
        }
        if (meta != null) {
            LinearProgressIndicator(
                progress = { (dia.liquidosMl / meta).toFloat().coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Todas las alertas en una sola tarjeta, la más grave primero. No se oculta ninguna. */
@Composable
private fun TarjetaAlertas(alertas: List<Alerta>, vm: BitacoraViewModel, escribe: Boolean) {
    val orden = listOf("alta", "media", "baja")
    val ordenadas = alertas.sortedBy { a -> orden.indexOf(a.severidad).let { if (it < 0) orden.size else it } }
    Tarjeta {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            Spacer(Modifier.width(8.dp))
            Text(
                if (alertas.size == 1) "1 alerta pendiente" else "${alertas.size} alertas pendientes",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
        ordenadas.forEachIndexed { n, a ->
            if (n > 0) HorizontalDivider()
            Column {
                Text(a.descripcion ?: a.tipo ?: "Alerta", style = MaterialTheme.typography.bodyMedium)
                Text(
                    listOfNotNull(
                        a.severidad?.let { "Prioridad $it" },
                        when (a.origen) { "sensor" -> "Sensor"; "bitacora" -> "Bitácora"; "manual" -> "Manual"; else -> null },
                        Fechas.corta(a.fechaCreacion),
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = colorSeveridad(a.severidad),
                )
                if (escribe) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { vm.atenderAlerta(a.id, "revisada") }, enabled = !vm.guardando) { Text("Revisada") }
                        TextButton(onClick = { vm.atenderAlerta(a.id, "resuelta") }, enabled = !vm.guardando) { Text("Resuelta") }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------
// Medicinas
// ---------------------------------------------------------------------

internal fun LazyListScope.tabMedicinas(vm: BitacoraViewModel, dia: Dia, onToma: (TomaEnEdicion) -> Unit) {
    val escribe = !dia.soloLectura
    if (dia.medicamentos.isEmpty()) {
        item { Tenue("No hay medicamentos vigentes en las recetas activas de este paciente.") }
        return
    }
    val tomas = tomasDelDia(dia)
    val pendientes = tomas.filter { it.pendiente }
    val hechas = tomas.filterNot { it.pendiente }
    val sinHorario = dia.medicamentos.filter { it.horarios.isEmpty() }

    item { TituloSeccion(if (pendientes.isEmpty()) "Sin tomas pendientes" else "Pendientes (${pendientes.size})") }
    if (pendientes.isNotEmpty()) item { GrupoTomas(pendientes, vm.esHoy, escribe, onToma) }

    if (sinHorario.isNotEmpty()) {
        item { TituloSeccion("Sin horario fijo") }
        items(sinHorario, key = { "sh${it.id}" }) { m ->
            Tarjeta {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(m.medicamento, style = MaterialTheme.typography.titleSmall)
                        Tenue(listOfNotNull(m.dosis, m.frecuencia, m.instrucciones).filter { it.isNotBlank() }.joinToString(" · "))
                    }
                    if (escribe) TextButton(onClick = { onToma(TomaEnEdicion(m, null, null)) }) { Text("Registrar") }
                }
            }
        }
    }
    if (hechas.isNotEmpty()) {
        item { TituloSeccion("Registradas (${hechas.size})") }
        item { GrupoTomas(hechas, vm.esHoy, escribe, onToma) }
    }
    item(key = "receta") { RecetaPlegable(dia.medicamentos, escribe, onToma) }
}

@Composable
private fun GrupoTomas(tomas: List<TomaDelDia>, esHoy: Boolean, escribe: Boolean, onToma: (TomaEnEdicion) -> Unit) {
    Tarjeta {
        tomas.forEachIndexed { n, t ->
            if (n > 0) HorizontalDivider()
            FilaToma(t, esHoy, escribe, onToma)
        }
    }
}

@Composable
private fun FilaToma(t: TomaDelDia, esHoy: Boolean, escribe: Boolean, onToma: (TomaEnEdicion) -> Unit) {
    val atrasada = t.pendiente && (!esHoy || Fechas.horaDe(t.hora).isBefore(LocalTime.now()))
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).alTocar(escribe) { onToma(t.edicion()) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(t.hora, Modifier.width(ANCHO_HORA), style = MaterialTheme.typography.titleSmall)
        Column(Modifier.weight(1f)) {
            Text(t.med.medicamento, style = MaterialTheme.typography.bodyLarge)
            t.med.dosis?.takeIf { it.isNotBlank() }?.let { Tenue(it) }
            if (t.pendiente) {
                t.med.instrucciones?.takeIf { it.isNotBlank() }?.let { Tenue(it) }
            } else {
                t.toma?.dosisAdministrada?.takeIf { it.isNotBlank() }?.let { Tenue("Dosis dada: $it") }
                t.toma?.motivo?.takeIf { it.isNotBlank() }?.let { Tenue(it) }
            }
            val estado = when {
                atrasada -> if (esHoy) "Atrasada" else "Sin registrar"
                t.pendiente -> null
                else -> textoToma(t.toma?.estado, t.toma?.administradaEn)
            }
            if (estado != null) {
                val bien = EstadoToma.de(t.toma?.estado) == EstadoToma.ADMINISTRADA
                Text(
                    estado,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (bien) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                )
            }
        }
        if (escribe && t.pendiente) {
            FilledTonalButton(onClick = { onToma(t.edicion()) }) { Text("Registrar") }
        }
    }
}

@Composable
private fun RecetaPlegable(meds: List<Medicamento>, escribe: Boolean, onToma: (TomaEnEdicion) -> Unit) {
    var abierta by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = { abierta = !abierta }) {
            Text(if (abierta) "Ocultar receta completa" else "Ver receta y registrar fuera de horario")
        }
        if (abierta) {
            meds.forEach { m ->
                Tarjeta {
                    Text(m.medicamento, style = MaterialTheme.typography.titleSmall)
                    Text(listOfNotNull(m.dosis, m.frecuencia, m.via).joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
                    m.instrucciones?.takeIf { it.isNotBlank() }?.let { Tenue(it) }
                    m.vigenteHasta?.let { Tenue("Vigente hasta $it") }
                    if (escribe) {
                        TextButton(onClick = { onToma(TomaEnEdicion(m, null, null)) }) {
                            Text(if (m.horarios.isEmpty()) "Registrar toma" else "Registrar toma fuera de horario")
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------
// Registros
// ---------------------------------------------------------------------

internal fun LazyListScope.tabRegistros(dia: Dia, filtro: String?, onFiltro: (String?) -> Unit, onBorrar: (Registro) -> Unit) {
    if (dia.registros.isEmpty()) {
        item { Tenue("Aún no hay registros este día.") }
        return
    }
    val presentes = TipoRegistro.entries.filter { t -> dia.registros.any { TipoRegistro.de(it.tipo) == t } }
    val activo = presentes.firstOrNull { it.valor == filtro }
    item(key = "filtros") {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(activo == null, { onFiltro(null) }, label = { Text("Todos (${dia.registros.size})") })
            presentes.forEach { t ->
                val n = dia.registros.count { TipoRegistro.de(it.tipo) == t }
                FilterChip(activo == t, { onFiltro(if (activo == t) null else t.valor) }, label = { Text("${t.corta()} ($n)") })
            }
        }
    }
    val visibles = dia.registros.filter { activo == null || TipoRegistro.de(it.tipo) == activo }
    items(visibles, key = { "reg${it.id}" }) { r ->
        FilaRegistro(r, if (!dia.soloLectura && r.mio) ({ onBorrar(r) }) else null)
    }
}

@Composable
private fun FilaRegistro(r: Registro, onBorrar: (() -> Unit)?) {
    Column {
        Row(Modifier.heightIn(min = 56.dp).padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(Fechas.hora(r.fechaHora), Modifier.width(ANCHO_HORA), style = MaterialTheme.typography.titleSmall)
            Column(Modifier.weight(1f)) {
                Text(
                    // distinct evita repetir "Comida · Comida" cuando tipo y subtipo se llaman igual.
                    (listOf(TipoRegistro.de(r.tipo).corta()) + detalleRegistro(r).split(" · "))
                        .filter { it.isNotEmpty() }.distinct().joinToString(" · "),
                    style = MaterialTheme.typography.bodyLarge,
                )
                r.nota?.let { Tenue(it) }
                // El nombre solo hace falta cuando lo registró otra persona.
                if (!r.mio) {
                    r.cuidador?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (onBorrar != null) {
                IconButton(onClick = onBorrar) {
                    Icon(Icons.Filled.Delete, contentDescription = "Borrar registro", tint = MaterialTheme.colorScheme.outline)
                }
            }
        }
        HorizontalDivider()
    }
}

// ---------------------------------------------------------------------
// Salud: signos e incidentes
// ---------------------------------------------------------------------

internal fun LazyListScope.tabSalud(vm: BitacoraViewModel, dia: Dia, onSignos: () -> Unit, onIncidente: () -> Unit) {
    val escribe = !dia.soloLectura
    item { TituloSeccion("Signos vitales") { if (escribe) TextButton(onClick = onSignos) { Text("Agregar") } } }
    if (dia.signos.isEmpty()) item { Tenue("Sin signos registrados este día.") }
    items(dia.signos, key = { "sig${it.id}" }) { TarjetaSignos(it) }
    item { TituloSeccion("Incidentes") { if (escribe) TextButton(onClick = onIncidente) { Text("Reportar") } } }
    if (dia.incidentes.isEmpty()) item { Tenue("Sin incidentes.") }
    items(dia.incidentes, key = { "inc${it.id}" }) { TarjetaIncidente(it, vm, escribe) }
}

private fun tituloIncidente(i: Incidente) = "${etiquetaIncidente(i.tipo)} · ${Fechas.corta(i.fechaHora)}"

@Composable
private fun TarjetaSignos(l: Lectura, titulo: String? = null, onClick: (() -> Unit)? = null) {
    val datos = buildList {
        val s = l.presionSistolica
        val d = l.presionDiastolica
        if (s != null || d != null) add("Presión" to "${s?.limpio() ?: "—"}/${d?.limpio() ?: "—"}")
        l.frecuenciaCardiaca?.let { add("Pulso" to "$it") }
        l.oxigeno?.let { add("Oxígeno" to "${it.limpio()}%") }
        l.temperatura?.let { add("Temperatura" to "${it.limpio()} °C") }
        l.glucosa?.let { add("Glucosa" to "$it") }
        l.frecuenciaRespiratoria?.let { add("Respiración" to "$it") }
        l.peso?.let { add("Peso" to "${it.limpio()} kg") }
    }
    Tarjeta(onClick) {
        titulo?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
        Text(
            "${Fechas.hora(l.fechaRegistro)} · ${if (l.origen == "manual") l.registradoPor ?: "Manual" else "Sensor"}" +
                if (l.esAnomalia) " · fuera de rango" else "",
            style = MaterialTheme.typography.labelMedium,
            color = if (l.esAnomalia) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TresColumnas(datos) { (nombre, valor), modifier ->
            Column(modifier) {
                Text(valor, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(nombre, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        l.notas?.let { Tenue(it) }
    }
}

// ---------------------------------------------------------------------
// Hoja "Registrar"
// ---------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HojaRegistrar(
    onCerrar: () -> Unit,
    onSignos: () -> Unit,
    onRegistro: (TipoRegistro) -> Unit,
    onIncidente: () -> Unit,
) {
    // null = signos vitales
    val opciones: List<TipoRegistro?> = listOf<TipoRegistro?>(null) + TipoRegistro.entries
    ModalBottomSheet(onDismissRequest = onCerrar, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("¿Qué quieres registrar?", style = MaterialTheme.typography.titleLarge)
            TresColumnas(opciones) { tipo, modifier ->
                Surface(
                    onClick = { if (tipo == null) onSignos() else onRegistro(tipo) },
                    modifier = modifier,
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Column(
                        Modifier.heightIn(min = 64.dp).padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(tipo?.corta() ?: "Signos vitales", textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            OutlinedButton(onClick = onIncidente, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Warning, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Reportar incidente")
            }
        }
    }
}
