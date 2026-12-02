package mx.expediente.cuidadores.ui.bitacora

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import mx.expediente.cuidadores.data.AlertaNueva
import mx.expediente.cuidadores.data.IncidenteRequest
import mx.expediente.cuidadores.data.RegistroBitacoraRequest
import mx.expediente.cuidadores.data.SignosRequest
import mx.expediente.cuidadores.ui.screens.MensajeError
import kotlin.math.roundToInt

/** Estructura común de los formularios: barra, contenido con scroll y botón Guardar. */
@Composable
private fun Formulario(
    titulo: String,
    vm: BitacoraViewModel,
    onVolver: () -> Unit,
    errorLocal: String?,
    onGuardar: () -> Unit,
    contenido: @Composable () -> Unit,
) {
    LaunchedEffect(Unit) { vm.limpiarErrorGuardar() }
    Scaffold(topBar = { BarraFormulario(titulo, onVolver) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(Fechas.dia(vm.fecha), style = MaterialTheme.typography.labelLarge)
            contenido()
            MensajeError(errorLocal ?: vm.errorGuardar)
            Button(onClick = onGuardar, enabled = !vm.guardando, modifier = Modifier.fillMaxWidth()) {
                Text(if (vm.guardando) "Guardando…" else "Guardar")
            }
        }
    }
}

// =====================================================================
// SIGNOS VITALES
// =====================================================================

@Composable
fun SignosScreen(vm: BitacoraViewModel, onListo: () -> Unit) {
    var hora by remember { mutableStateOf(Fechas.horaPropuesta(vm.fecha)) }
    var sis by remember { mutableStateOf("") }
    var dia by remember { mutableStateOf("") }
    var pulso by remember { mutableStateOf("") }
    var oxi by remember { mutableStateOf("") }
    var temp by remember { mutableStateOf("") }
    var glu by remember { mutableStateOf("") }
    var fr by remember { mutableStateOf("") }
    var peso by remember { mutableStateOf("") }
    var notas by remember { mutableStateOf("") }
    var errorLocal by remember { mutableStateOf<String?>(null) }
    var alertas by remember { mutableStateOf<List<AlertaNueva>?>(null) }

    Formulario("Signos vitales", vm, onListo, errorLocal, onGuardar = {
        val campos = listOf(sis, dia, pulso, oxi, temp, glu, fr, peso)
        errorLocal = when {
            campos.all { it.isBlank() } -> "Captura al menos un signo"
            campos.any { it.isNotBlank() && it.aDouble() == null } -> "Revisa los números capturados"
            sis.isBlank() != dia.isBlank() -> "Captura la presión completa (alta y baja)"
            else -> null
        }
        if (errorLocal == null) {
            vm.registrarSignos(
                SignosRequest(
                    presionSistolica = sis.aDouble(),
                    presionDiastolica = dia.aDouble(),
                    frecuenciaCardiaca = pulso.aDouble()?.roundToInt(),
                    oxigeno = oxi.aDouble(),
                    temperatura = temp.aDouble(),
                    glucosa = glu.aDouble()?.roundToInt(),
                    frecuenciaRespiratoria = fr.aDouble()?.roundToInt(),
                    peso = peso.aDouble(),
                    notas = notas.oNull(),
                    fechaRegistro = Fechas.api(vm.fecha, hora),
                ),
            ) { nuevas -> if (nuevas.isEmpty()) onListo() else alertas = nuevas }
        }
    }) {
        CampoHora("Hora de la toma", hora, { hora = it })
        Text("Presión arterial (mmHg)", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CampoTexto(sis, { sis = it }, "Alta (sistólica)", Modifier.weight(1f), numerico = true)
            CampoTexto(dia, { dia = it }, "Baja (diastólica)", Modifier.weight(1f), numerico = true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CampoTexto(pulso, { pulso = it }, "Pulso (lpm)", Modifier.weight(1f), numerico = true)
            CampoTexto(oxi, { oxi = it }, "Oxigenación (%)", Modifier.weight(1f), numerico = true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CampoTexto(temp, { temp = it }, "Temperatura (°C)", Modifier.weight(1f), numerico = true)
            CampoTexto(glu, { glu = it }, "Glucosa (mg/dL)", Modifier.weight(1f), numerico = true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CampoTexto(fr, { fr = it }, "Respiraciones/min", Modifier.weight(1f), numerico = true)
            CampoTexto(peso, { peso = it }, "Peso (kg)", Modifier.weight(1f), numerico = true)
        }
        CampoTexto(notas, { notas = it }, "Notas (opcional)", lineas = 2)
    }

    alertas?.let { lista ->
        AlertDialog(
            onDismissRequest = { alertas = null; onListo() },
            title = { Text("Signos fuera de rango") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Se guardaron y se creó una alerta para el equipo:")
                    lista.forEach { Text("• ${it.descripcion}") }
                    Text(
                        "Si la persona se ve mal o tienes dudas, comunícate con su médico o al 911.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            },
            confirmButton = { TextButton(onClick = { alertas = null; onListo() }) { Text("Entendido") } },
        )
    }
}

// =====================================================================
// REGISTRO DE LA BITÁCORA (comida, líquidos, eliminación, sueño, ánimo...)
// =====================================================================

@Composable
fun NuevoRegistroScreen(vm: BitacoraViewModel, tipo: TipoRegistro, onListo: () -> Unit) {
    var hora by remember { mutableStateOf(Fechas.horaPropuesta(vm.fecha)) }
    var subtipo by remember { mutableStateOf<String?>(null) }
    var cantidad by remember { mutableStateOf("") }
    var escala by remember { mutableStateOf<Int?>(null) }
    var dolor by remember { mutableFloatStateOf(0f) }
    var nota by remember { mutableStateOf("") }
    // Campos extra que van en "datos"
    var bristol by remember { mutableStateOf<Int?>(null) }
    var color by remember { mutableStateOf("") }
    var despertares by remember { mutableStateOf("") }
    var enrojecimiento by remember { mutableStateOf(false) }
    var herida by remember { mutableStateOf(false) }
    var zona by remember { mutableStateOf("") }
    var errorLocal by remember { mutableStateOf<String?>(null) }

    Formulario(tipo.etiqueta, vm, onListo, errorLocal, onGuardar = {
        val datos = mutableMapOf<String, JsonPrimitive>()
        var unidad: String? = null
        var sub = subtipo
        var esc = escala
        when (tipo) {
            TipoRegistro.COMIDA -> unidad = if (cantidad.isNotBlank()) "%" else null
            TipoRegistro.HIDRATACION -> unidad = "ml"
            TipoRegistro.ELIMINACION -> {
                bristol?.let { datos["bristol"] = JsonPrimitive(it) }
                color.oNull()?.let { datos["color"] = JsonPrimitive(it) }
            }
            TipoRegistro.SUENO -> {
                unidad = if (cantidad.isNotBlank()) "h" else null
                despertares.aInt()?.let { datos["despertares"] = JsonPrimitive(it) }
            }
            TipoRegistro.DOLOR -> {
                esc = dolor.roundToInt()
                sub = zona.oNull()
            }
            TipoRegistro.ACTIVIDAD -> unidad = if (cantidad.isNotBlank()) "min" else null
            TipoRegistro.PIEL -> {
                sub = zona.oNull()
                if (enrojecimiento) datos["enrojecimiento"] = JsonPrimitive(true)
                if (herida) datos["herida"] = JsonPrimitive(true)
            }
            else -> Unit
        }
        errorLocal = when {
            cantidad.isNotBlank() && cantidad.aDouble() == null -> "Revisa la cantidad"
            tipo == TipoRegistro.HIDRATACION && cantidad.aDouble() == null -> "Indica cuántos ml tomó"
            tipo == TipoRegistro.NOTA && nota.isBlank() -> "Escribe la nota"
            tipo == TipoRegistro.PIEL && zona.isBlank() -> "Indica la zona de la piel"
            else -> null
        }
        if (errorLocal == null) {
            vm.registrar(
                RegistroBitacoraRequest(
                    tipo = tipo.valor,
                    subtipo = sub,
                    cantidad = cantidad.aDouble(),
                    unidad = unidad,
                    escala = esc,
                    nota = nota.oNull(),
                    datos = if (datos.isEmpty()) null else JsonObject(datos),
                    fechaHora = Fechas.api(vm.fecha, hora),
                ),
                onListo,
            )
        }
    }) {
        CampoHora("Hora", hora, { hora = it })
        when (tipo) {
            TipoRegistro.COMIDA -> {
                OpcionesChips(SUBTIPOS.getValue(tipo), subtipo, { subtipo = it }, "Comida")
                OpcionesChips(
                    listOf("0", "25", "50", "75", "100").map { it to "$it%" },
                    cantidad.ifBlank { null },
                    { cantidad = it ?: "" },
                    "¿Cuánto comió?",
                )
            }
            TipoRegistro.HIDRATACION -> {
                OpcionesChips(SUBTIPOS.getValue(tipo), subtipo, { subtipo = it }, "Bebida")
                OpcionesChips(
                    listOf("100", "150", "200", "250", "500").map { it to "$it ml" },
                    cantidad.ifBlank { null },
                    { cantidad = it ?: "" },
                    "Cantidad",
                )
                CampoTexto(cantidad, { cantidad = it }, "Mililitros", numerico = true)
            }
            TipoRegistro.ELIMINACION -> {
                OpcionesChips(SUBTIPOS.getValue(tipo), subtipo, { subtipo = it }, "Tipo")
                if (subtipo == "evacuacion" || subtipo == "incontinencia") {
                    OpcionesChips(
                        (1..7).map { it to "$it" },
                        bristol,
                        { bristol = it },
                        "Escala de Bristol (1 = muy dura, 7 = líquida)",
                    )
                }
                CampoTexto(color, { color = it }, "Color / aspecto (opcional)")
            }
            TipoRegistro.SUENO -> {
                CampoTexto(cantidad, { cantidad = it }, "Horas dormidas", numerico = true)
                OpcionesChips((1..5).map { it to "$it" }, escala, { escala = it }, "Calidad (1 = muy mala, 5 = muy buena)")
                CampoTexto(despertares, { despertares = it }, "Veces que despertó", numerico = true)
            }
            TipoRegistro.ANIMO -> {
                OpcionesChips(SUBTIPOS.getValue(tipo), subtipo, { subtipo = it }, "¿Cómo está?")
                OpcionesChips((1..5).map { it to "$it" }, escala, { escala = it }, "Intensidad (1 = leve, 5 = muy fuerte)")
            }
            TipoRegistro.DOLOR -> {
                Text("Intensidad: ${dolor.roundToInt()} de 10", style = MaterialTheme.typography.titleMedium)
                Slider(value = dolor, onValueChange = { dolor = it }, valueRange = 0f..10f, steps = 9)
                Text("0 = sin dolor · 10 = el peor dolor imaginable", style = MaterialTheme.typography.bodySmall)
                CampoTexto(zona, { zona = it }, "¿Dónde le duele?")
            }
            TipoRegistro.HIGIENE -> OpcionesChips(SUBTIPOS.getValue(tipo), subtipo, { subtipo = it }, "Tipo")
            TipoRegistro.ACTIVIDAD -> {
                OpcionesChips(SUBTIPOS.getValue(tipo), subtipo, { subtipo = it }, "Actividad")
                CampoTexto(cantidad, { cantidad = it }, "Minutos", numerico = true)
            }
            TipoRegistro.PIEL -> {
                CampoTexto(zona, { zona = it }, "Zona (p. ej. talón derecho, sacro)")
                CampoSiNo("Enrojecimiento", enrojecimiento) { enrojecimiento = it }
                CampoSiNo("Herida o úlcera", herida) { herida = it }
            }
            TipoRegistro.NOTA -> Unit
        }
        CampoTexto(nota, { nota = it }, if (tipo == TipoRegistro.NOTA) "Nota" else "Nota (opcional)", lineas = 3)
    }
}

// =====================================================================
// INCIDENTE
// =====================================================================

@Composable
fun IncidenteScreen(vm: BitacoraViewModel, onListo: () -> Unit) {
    var tipo by remember { mutableStateOf<String?>(null) }
    var hora by remember { mutableStateOf(Fechas.horaPropuesta(vm.fecha)) }
    var lugar by remember { mutableStateOf("") }
    var descripcion by remember { mutableStateOf("") }
    var huboLesion by remember { mutableStateOf(false) }
    var lesion by remember { mutableStateOf("") }
    var severidad by remember { mutableStateOf<String?>(null) }
    var perdioConocimiento by remember { mutableStateOf(false) }
    var acciones by remember { mutableStateOf("") }
    var atencionMedica by remember { mutableStateOf(false) }
    var aviso by remember { mutableStateOf("") }
    var errorLocal by remember { mutableStateOf<String?>(null) }

    Formulario("Reportar incidente", vm, onListo, errorLocal, onGuardar = {
        errorLocal = when {
            tipo == null -> "Elige el tipo de incidente"
            descripcion.isBlank() -> "Describe qué pasó"
            else -> null
        }
        val t = tipo
        if (errorLocal == null && t != null) {
            vm.reportarIncidente(
                IncidenteRequest(
                    tipo = t,
                    fechaHora = Fechas.api(vm.fecha, hora),
                    lugar = lugar.oNull(),
                    descripcion = descripcion.trim(),
                    huboLesion = huboLesion,
                    descripcionLesion = if (huboLesion) lesion.oNull() else null,
                    severidad = severidad,
                    perdioConocimiento = perdioConocimiento,
                    accionesTomadas = acciones.oNull(),
                    requirioAtencionMedica = atencionMedica,
                    seAvisoA = aviso.oNull(),
                ),
                onListo,
            )
        }
    }) {
        Text(
            "Si hay una emergencia, primero llama al 911. Después registra aquí lo que pasó.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
        OpcionesChips(TIPOS_INCIDENTE, tipo, { tipo = it }, "¿Qué pasó?")
        CampoHora("Hora", hora, { hora = it })
        CampoTexto(lugar, { lugar = it }, "Lugar (baño, recámara, calle…)")
        CampoTexto(descripcion, { descripcion = it }, "Descripción", lineas = 3)
        CampoSiNo("¿Hubo lesión?", huboLesion) { huboLesion = it }
        if (huboLesion) CampoTexto(lesion, { lesion = it }, "Describe la lesión")
        CampoSiNo("¿Perdió el conocimiento?", perdioConocimiento) { perdioConocimiento = it }
        OpcionesChips(
            listOf("leve" to "Leve", "moderada" to "Moderada", "grave" to "Grave"),
            severidad,
            { severidad = it },
            "Gravedad",
        )
        CampoTexto(acciones, { acciones = it }, "¿Qué se hizo?", lineas = 2)
        CampoSiNo("¿Requirió atención médica?", atencionMedica) { atencionMedica = it }
        CampoTexto(aviso, { aviso = it }, "Se avisó a (familia, médico, 911…)")
    }
}
