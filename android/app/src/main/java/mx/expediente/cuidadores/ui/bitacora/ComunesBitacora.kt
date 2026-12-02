package mx.expediente.cuidadores.ui.bitacora

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

// ---------------------------------------------------------------------
// Fechas: la API recibe y devuelve "yyyy-MM-dd HH:mm:ss" en hora local.
// ---------------------------------------------------------------------

object Fechas {
    private val ES = Locale("es", "MX")
    private val FMT_API = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
    private val FMT_DIA = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", ES)
    private val FMT_HORA = DateTimeFormatter.ofPattern("HH:mm")

    fun api(fecha: LocalDate, hora: LocalTime): String = LocalDateTime.of(fecha, hora.withSecond(0).withNano(0)).format(FMT_API)
    fun ahora(): String = LocalDateTime.now().withNano(0).format(FMT_API)
    fun dia(fecha: LocalDate): String = fecha.format(FMT_DIA).replaceFirstChar { it.uppercase() }
    fun hora(t: LocalTime): String = t.format(FMT_HORA)

    /** "2026-12-01 08:05:00" -> "08:05" */
    fun hora(texto: String?): String = texto?.let { if (it.length >= 16) it.substring(11, 16) else it } ?: "—"

    /** "2026-12-01 08:05:00" -> "01/12 08:05" */
    fun corta(texto: String?): String {
        if (texto == null || texto.length < 16) return texto ?: "—"
        return "${texto.substring(8, 10)}/${texto.substring(5, 7)} ${texto.substring(11, 16)}"
    }

    fun horaDe(texto: String): LocalTime = runCatching { LocalTime.parse(texto.take(5)) }.getOrDefault(LocalTime.of(8, 0))

    /** Hora a proponer en un formulario: la actual si es hoy, mediodía si es otro día. */
    fun horaPropuesta(fecha: LocalDate): LocalTime =
        if (fecha == LocalDate.now()) LocalTime.now().withSecond(0).withNano(0) else LocalTime.NOON
}

// ---------------------------------------------------------------------
// Componentes de formulario
// ---------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarraFormulario(titulo: String, onVolver: () -> Unit) {
    TopAppBar(
        title = { Text(titulo) },
        navigationIcon = {
            IconButton(onClick = onVolver) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
            }
        },
    )
}

/** Botón que muestra la hora y abre un reloj para cambiarla. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampoHora(etiqueta: String, hora: LocalTime, onCambio: (LocalTime) -> Unit, modifier: Modifier = Modifier) {
    var abierto by remember { mutableStateOf(false) }
    OutlinedButton(onClick = { abierto = true }, modifier = modifier) {
        Text("$etiqueta: ${Fechas.hora(hora)}")
    }
    if (abierto) {
        val estado = rememberTimePickerState(initialHour = hora.hour, initialMinute = hora.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { abierto = false },
            title = { Text(etiqueta) },
            text = { TimePicker(state = estado) },
            confirmButton = {
                TextButton(onClick = {
                    onCambio(LocalTime.of(estado.hour, estado.minute))
                    abierto = false
                }) { Text("Aceptar") }
            },
            dismissButton = { TextButton(onClick = { abierto = false }) { Text("Cancelar") } },
        )
    }
}

/** Fila de chips para elegir una sola opción (o ninguna si se vuelve a tocar). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> OpcionesChips(
    opciones: List<Pair<T, String>>,
    seleccion: T?,
    onSeleccion: (T?) -> Unit,
    titulo: String? = null,
    permitirNinguna: Boolean = true,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (titulo != null) Text(titulo, style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            opciones.forEach { (valor, texto) ->
                FilterChip(
                    selected = seleccion == valor,
                    onClick = { onSeleccion(if (seleccion == valor && permitirNinguna) null else valor) },
                    label = { Text(texto) },
                )
            }
        }
    }
}

@Composable
fun CampoTexto(
    valor: String,
    onCambio: (String) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier,
    lineas: Int = 1,
    ayuda: String? = null,
    numerico: Boolean = false,
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        supportingText = ayuda?.let { { Text(it) } },
        singleLine = lineas == 1,
        minLines = lineas,
        keyboardOptions = KeyboardOptions(keyboardType = if (numerico) KeyboardType.Decimal else KeyboardType.Text),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
fun CampoSiNo(texto: String, valor: Boolean, onCambio: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(texto, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = valor, onCheckedChange = onCambio)
    }
}

@Composable
fun TituloSeccion(texto: String, modifier: Modifier = Modifier, accion: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(texto, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        accion?.invoke()
    }
}

/** Convierte texto capturado ("36,5") a número, o null si está vacío o no es número. */
fun String.aDouble(): Double? = trim().replace(',', '.').takeIf { it.isNotEmpty() }?.toDoubleOrNull()
fun String.aInt(): Int? = trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
fun String.oNull(): String? = trim().ifBlank { null }

/** Muestra 75.0 como "75" y 36.5 como "36.5". */
fun Double.limpio(): String = if (this % 1.0 == 0.0) toLong().toString() else toString()

// ---------------------------------------------------------------------
// Etiquetas en español para los valores de la base
// ---------------------------------------------------------------------

enum class TipoRegistro(val valor: String, val etiqueta: String) {
    COMIDA("comida", "Comida"),
    HIDRATACION("hidratacion", "Líquidos"),
    ELIMINACION("eliminacion", "Baño (orina/evacuación)"),
    SUENO("sueno", "Sueño"),
    ANIMO("animo", "Ánimo"),
    DOLOR("dolor", "Dolor"),
    HIGIENE("higiene", "Higiene"),
    ACTIVIDAD("actividad", "Actividad"),
    PIEL("piel", "Piel"),
    NOTA("nota", "Nota");

    companion object {
        fun de(valor: String?) = entries.firstOrNull { it.valor == valor } ?: NOTA
    }
}

val SUBTIPOS: Map<TipoRegistro, List<Pair<String, String>>> = mapOf(
    TipoRegistro.COMIDA to listOf("desayuno" to "Desayuno", "comida" to "Comida", "cena" to "Cena", "colacion" to "Colación"),
    TipoRegistro.HIDRATACION to listOf("agua" to "Agua", "jugo" to "Jugo", "leche" to "Leche", "te" to "Té", "caldo" to "Caldo", "otro" to "Otro"),
    TipoRegistro.ELIMINACION to listOf("orina" to "Orina", "evacuacion" to "Evacuación", "incontinencia" to "Incontinencia"),
    TipoRegistro.ANIMO to listOf(
        "tranquilo" to "Tranquilo", "contento" to "Contento", "triste" to "Triste",
        "ansioso" to "Ansioso", "agitado" to "Agitado", "confuso" to "Confuso",
    ),
    TipoRegistro.HIGIENE to listOf("bano" to "Baño", "cambio_panal" to "Cambio de pañal", "cuidado_bucal" to "Cuidado bucal"),
    TipoRegistro.ACTIVIDAD to listOf(
        "caminata" to "Caminata", "ejercicio_ortesis" to "Ejercicio con órtesis", "cambio_posicion" to "Cambio de posición",
    ),
)

fun etiquetaSubtipo(tipo: String?, subtipo: String?): String? {
    if (subtipo == null) return null
    return SUBTIPOS[TipoRegistro.de(tipo)]?.firstOrNull { it.first == subtipo }?.second ?: subtipo
}

val TIPOS_INCIDENTE = listOf(
    "caida" to "Caída", "casi_caida" to "Casi caída", "lesion" to "Lesión", "error_medicacion" to "Error de medicación",
    "atragantamiento" to "Atragantamiento", "confusion_aguda" to "Confusión aguda", "agresion" to "Agresión",
    "extravio" to "Extravío", "otro" to "Otro",
)

fun etiquetaIncidente(tipo: String?) = TIPOS_INCIDENTE.firstOrNull { it.first == tipo }?.second ?: "Incidente"

fun etiquetaEstadoIncidente(estado: String?) = when (estado) {
    "abierto" -> "Abierto"
    "en_seguimiento" -> "En seguimiento"
    "cerrado" -> "Cerrado"
    else -> estado ?: ""
}
