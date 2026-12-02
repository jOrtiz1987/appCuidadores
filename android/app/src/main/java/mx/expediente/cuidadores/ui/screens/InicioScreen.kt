package mx.expediente.cuidadores.ui.screens

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import mx.expediente.cuidadores.data.Dia
import mx.expediente.cuidadores.data.EstadoToma
import mx.expediente.cuidadores.data.Incidente
import mx.expediente.cuidadores.data.Registro
import mx.expediente.cuidadores.data.Relevo
import mx.expediente.cuidadores.ui.bitacora.BitacoraViewModel
import mx.expediente.cuidadores.ui.bitacora.Fechas
import mx.expediente.cuidadores.ui.bitacora.TipoRegistro
import mx.expediente.cuidadores.ui.bitacora.TomaDialog
import mx.expediente.cuidadores.ui.bitacora.TomaEnEdicion
import mx.expediente.cuidadores.ui.bitacora.etiquetaEstadoIncidente
import mx.expediente.cuidadores.ui.bitacora.etiquetaIncidente
import mx.expediente.cuidadores.ui.bitacora.etiquetaSubtipo
import mx.expediente.cuidadores.ui.bitacora.limpio

/** Pantalla principal: la bitácora del día del paciente seleccionado. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InicioScreen(
    vm: BitacoraViewModel,
    nombreUsuario: String?,
    pacienteNombre: String?,
    onSignos: () -> Unit,
    onRegistro: (TipoRegistro) -> Unit,
    onIncidente: () -> Unit,
    onRelevo: () -> Unit,
    onPlan: () -> Unit,
    onContactos: () -> Unit,
    onCambiarPaciente: () -> Unit,
    onCerrarSesion: () -> Unit,
) {
    // Se recarga cada vez que se vuelve a esta pantalla (p. ej. después de guardar un formulario).
    LaunchedEffect(Unit) { vm.cargar() }

    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(vm.aviso) {
        vm.aviso?.let {
            vm.aviso = null
            snackbar.showSnackbar(it)
        }
    }

    var menu by remember { mutableStateOf(false) }
    var toma by remember { mutableStateOf<TomaEnEdicion?>(null) }
    var registroPorBorrar by remember { mutableStateOf<Registro?>(null) }

    var pestana by rememberSaveable { mutableStateOf(Pestana.RESUMEN) }
    var filtro by rememberSaveable { mutableStateOf<String?>(null) }
    var registrar by rememberSaveable { mutableStateOf(false) }
    val estados = rememberSaveableStateHolder()
    val dia = vm.dia
    val abrirToma: (TomaEnEdicion) -> Unit = { vm.limpiarErrorGuardar(); toma = it }

    Scaffold(
        bottomBar = {
            NavigationBar {
                Pestana.entries.forEach { p ->
                    val avisos = when {
                        dia == null -> 0
                        p == Pestana.RESUMEN -> dia.alertas.size + dia.relevosPorConfirmar.size
                        p == Pestana.MEDICINAS -> tomasDelDia(dia).count { it.pendiente }
                        else -> 0
                    }
                    NavigationBarItem(
                        selected = pestana == p,
                        onClick = { pestana = p },
                        icon = {
                            BadgedBox(badge = { if (avisos > 0) Badge { Text("$avisos") } }) {
                                Icon(p.icono, contentDescription = null)
                            }
                        },
                        label = { Text(p.titulo, maxLines = 1) },
                    )
                }
            }
        },
        floatingActionButton = {
            if (dia != null && !dia.soloLectura) {
                ExtendedFloatingActionButton(
                    onClick = { registrar = true },
                    // El texto del botón no llega al lector de pantalla; lo anuncia el icono.
                    icon = { Icon(Icons.Filled.Add, contentDescription = "Registrar") },
                    text = { Text("Registrar") },
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(pacienteNombre ?: "Bitácora", maxLines = 1)
                        nombreUsuario?.let {
                            Text("Cuidador: ${it.substringBefore(' ')}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { vm.cargar() }) { Icon(Icons.Filled.Refresh, contentDescription = "Actualizar") }
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, contentDescription = "Más opciones") }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(text = { Text("Plan de cuidados") }, onClick = { menu = false; onPlan() })
                            DropdownMenuItem(text = { Text("Contactos") }, onClick = { menu = false; onContactos() })
                            DropdownMenuItem(text = { Text("Relevos") }, onClick = { menu = false; onRelevo() })
                            HorizontalDivider()
                            DropdownMenuItem(text = { Text("Cambiar de paciente") }, onClick = { menu = false; onCambiarPaciente() })
                            DropdownMenuItem(text = { Text("Cerrar sesión") }, onClick = { menu = false; onCerrarSesion() })
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            SelectorDia(vm)
            // Cada pestaña conserva su propia posición de desplazamiento.
            estados.SaveableStateProvider(pestana.name) {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    when {
                        dia == null && vm.cargando -> item {
                            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                        }
                        dia == null -> item {
                            EstadoVacio("No se pudo cargar la bitácora", vm.error ?: "") {
                                Button(onClick = { vm.cargar() }) { Text("Reintentar") }
                            }
                        }
                        else -> {
                            if (dia.soloLectura) {
                                item { Text("Tu acceso a este paciente es solo de lectura.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            }
                            when (pestana) {
                                Pestana.RESUMEN -> tabResumen(
                                    vm, dia, onSignos,
                                    onLiquidos = { onRegistro(TipoRegistro.HIDRATACION) },
                                    onRelevo = onRelevo,
                                    onToma = abrirToma,
                                    onMedicinas = { pestana = Pestana.MEDICINAS },
                                    onSalud = { pestana = Pestana.SALUD },
                                )
                                Pestana.MEDICINAS -> tabMedicinas(vm, dia, abrirToma)
                                Pestana.REGISTROS -> tabRegistros(dia, filtro, { filtro = it }, { registroPorBorrar = it })
                                Pestana.SALUD -> tabSalud(vm, dia, onSignos, onIncidente)
                            }
                        }
                    }
                }
            }
        }
    }

    if (registrar) {
        HojaRegistrar(
            onCerrar = { registrar = false },
            onSignos = { registrar = false; onSignos() },
            onRegistro = { registrar = false; onRegistro(it) },
            onIncidente = { registrar = false; onIncidente() },
        )
    }

    toma?.let { TomaDialog(vm, it, onCerrar = { toma = null }) }

    registroPorBorrar?.let { r ->
        AlertDialog(
            onDismissRequest = { registroPorBorrar = null },
            title = { Text("Borrar registro") },
            text = { Text("¿Borrar \"${TipoRegistro.de(r.tipo).etiqueta}\" de las ${Fechas.hora(r.fechaHora)}?") },
            confirmButton = { TextButton(onClick = { vm.borrarRegistro(r.id); registroPorBorrar = null }) { Text("Borrar") } },
            dismissButton = { TextButton(onClick = { registroPorBorrar = null }) { Text("Cancelar") } },
        )
    }
}

/** Pestañas de la barra inferior. */
private enum class Pestana(val titulo: String, val icono: ImageVector) {
    RESUMEN("Resumen", Icons.Filled.Home),
    MEDICINAS("Medicinas", Icons.Filled.CheckCircle),
    REGISTROS("Registros", Icons.AutoMirrored.Filled.List),
    SALUD("Salud", Icons.Filled.Favorite),
}

@Composable
private fun SelectorDia(vm: BitacoraViewModel) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { vm.cambiarDia(-1) }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Día anterior")
        }
        Text(
            (if (vm.esHoy) "Hoy · " else "") + Fechas.dia(vm.fecha),
            Modifier.weight(1f),
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
        )
        if (!vm.esHoy) TextButton(onClick = { vm.irAHoy() }) { Text("Ir a hoy") }
        IconButton(onClick = { vm.cambiarDia(1) }, enabled = !vm.esHoy) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Día siguiente")
        }
    }
}

@Composable
internal fun TarjetaTurno(vm: BitacoraViewModel, dia: Dia, onRelevo: () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                val t = dia.turno
                if (t == null) {
                    Text("Sin turno iniciado", style = MaterialTheme.typography.titleSmall)
                    Text("Opcional: útil si se rotan varios cuidadores.", style = MaterialTheme.typography.bodySmall)
                } else {
                    Text("En turno desde las ${Fechas.hora(t.inicioReal)}", style = MaterialTheme.typography.titleSmall)
                    TextButton(onClick = onRelevo, contentPadding = PaddingValues(0.dp)) { Text("Entregar relevo") }
                }
            }
            val t = dia.turno
            if (t == null) {
                OutlinedButton(onClick = { vm.iniciarTurno() }, enabled = !vm.guardando) { Text("Iniciar turno") }
            } else {
                OutlinedButton(onClick = { vm.terminarTurno(t.id) }, enabled = !vm.guardando) { Text("Terminar") }
            }
        }
    }
}

@Composable
fun TarjetaRelevo(r: Relevo, onConfirmar: (() -> Unit)?) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (r.recibidoEn == null) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "${r.entregaNombre ?: "Alguien"} → ${r.recibeNombre ?: "cualquier cuidador"}",
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                "Entregado ${Fechas.corta(r.fechaHora)} · cubre desde ${Fechas.corta(r.periodoDesde)}",
                style = MaterialTheme.typography.bodySmall,
            )
            CampoSbar("S · Situación", r.situacion)
            CampoSbar("B · Qué pasó", r.antecedentes)
            CampoSbar("A · Qué me preocupa", r.evaluacion)
            CampoSbar("R · Pendientes", r.recomendaciones)
            if (r.recibidoEn != null) {
                Text("Recibido ${Fechas.corta(r.recibidoEn)}", style = MaterialTheme.typography.labelMedium)
            } else if (onConfirmar != null) {
                Button(onClick = onConfirmar) { Text("Confirmar que lo recibí") }
            }
        }
    }
}

@Composable
private fun CampoSbar(titulo: String, texto: String?) {
    if (texto.isNullOrBlank()) return
    Column {
        Text(titulo, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Text(texto, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
internal fun colorSeveridad(severidad: String?): Color = when (severidad) {
    "alta" -> MaterialTheme.colorScheme.error
    "media" -> if (isSystemInDarkTheme()) Color(0xFFFFB74D) else Color(0xFF8F5200)
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

internal fun textoToma(estado: String?, administradaEn: String?): String = when (EstadoToma.de(estado)) {
    EstadoToma.PENDIENTE -> "pendiente"
    EstadoToma.ADMINISTRADA -> "✓ ${Fechas.hora(administradaEn)}"
    EstadoToma.OMITIDA -> "no se dio"
    EstadoToma.RECHAZADA -> "rechazada"
    EstadoToma.VOMITADA -> "vomitada"
    EstadoToma.SIN_EXISTENCIA -> "sin medicamento"
}

internal fun detalleRegistro(r: Registro): String = buildList {
    etiquetaSubtipo(r.tipo, r.subtipo)?.let { add(it) }
    r.cantidad?.let { c ->
        add(
            when (r.unidad) {
                null -> c.limpio()
                "%" -> "${c.limpio()}%"
                "h" -> "${c.limpio()} h"
                else -> "${c.limpio()} ${r.unidad}"
            },
        )
    }
    r.escala?.let { add(if (r.tipo == "dolor") "Intensidad $it/10" else "Nivel $it/5") }
    r.datos?.forEach { (k, v) ->
        val p = v as? JsonPrimitive ?: return@forEach
        val b = p.booleanOrNull
        when {
            b == true -> add(k.replaceFirstChar { it.uppercase() })
            b == false -> Unit
            k == "bristol" -> add("Bristol ${p.content}")
            else -> add("${k.replaceFirstChar { it.uppercase() }}: ${p.content}")
        }
    }
}.joinToString(" · ")

@Composable
internal fun TarjetaIncidente(i: Incidente, vm: BitacoraViewModel, puedeEscribir: Boolean) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "${etiquetaIncidente(i.tipo)} · ${Fechas.corta(i.fechaHora)}",
                style = MaterialTheme.typography.titleSmall,
                color = colorSeveridad(
                    when (i.severidad) { "grave" -> "alta"; "moderada" -> "media"; else -> null },
                ),
            )
            Text(
                listOfNotNull(
                    i.severidad?.replaceFirstChar { it.uppercase() },
                    i.lugar,
                    etiquetaEstadoIncidente(i.estado),
                ).joinToString(" · "),
                style = MaterialTheme.typography.labelMedium,
            )
            i.descripcion?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            if (i.huboLesion == true) Text("Lesión: ${i.descripcionLesion ?: "sí"}", style = MaterialTheme.typography.bodySmall)
            i.accionesTomadas?.let { Text("Acciones: $it", style = MaterialTheme.typography.bodySmall) }
            i.seAvisoA?.let { Text("Se avisó a: $it", style = MaterialTheme.typography.bodySmall) }
            if (puedeEscribir && i.estado != "cerrado") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (i.estado != "en_seguimiento") {
                        OutlinedButton(onClick = { vm.cambiarEstadoIncidente(i.id, "en_seguimiento") }, enabled = !vm.guardando) {
                            Text("En seguimiento")
                        }
                    }
                    OutlinedButton(onClick = { vm.cambiarEstadoIncidente(i.id, "cerrado") }, enabled = !vm.guardando) {
                        Text("Cerrar incidente")
                    }
                }
            }
        }
    }
}
