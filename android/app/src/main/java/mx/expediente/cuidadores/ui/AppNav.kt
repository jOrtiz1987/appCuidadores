package mx.expediente.cuidadores.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch
import mx.expediente.cuidadores.CuidadoresApp
import mx.expediente.cuidadores.data.Sesion
import mx.expediente.cuidadores.ui.bitacora.BitacoraViewModel
import mx.expediente.cuidadores.ui.bitacora.ContactosScreen
import mx.expediente.cuidadores.ui.bitacora.ContactosViewModel
import mx.expediente.cuidadores.ui.bitacora.IncidenteScreen
import mx.expediente.cuidadores.ui.bitacora.NuevoRegistroScreen
import mx.expediente.cuidadores.ui.bitacora.PlanScreen
import mx.expediente.cuidadores.ui.bitacora.PlanViewModel
import mx.expediente.cuidadores.ui.bitacora.RelevoScreen
import mx.expediente.cuidadores.ui.bitacora.RelevoViewModel
import mx.expediente.cuidadores.ui.bitacora.SignosScreen
import mx.expediente.cuidadores.ui.bitacora.TipoRegistro
import mx.expediente.cuidadores.ui.screens.AuthViewModel
import mx.expediente.cuidadores.ui.screens.InicioScreen
import mx.expediente.cuidadores.ui.screens.LoginScreen
import mx.expediente.cuidadores.ui.screens.MisPacientesScreen
import mx.expediente.cuidadores.ui.screens.PacientesViewModel
import mx.expediente.cuidadores.ui.screens.RegistroScreen

private object Rutas {
    const val LOGIN = "login"
    const val REGISTRO = "registro"
    const val MIS_PACIENTES = "mis_pacientes"
    const val INICIO = "inicio"
    const val SIGNOS = "signos"
    const val REGISTRO_BITACORA = "registro_bitacora/{tipo}"
    const val INCIDENTE = "incidente"
    const val RELEVO = "relevo"
    const val PLAN = "plan"
    const val CONTACTOS = "contactos"

    fun registro(tipo: TipoRegistro) = "registro_bitacora/${tipo.valor}"
}

@Composable
fun AppNav(app: CuidadoresApp) {
    // Se lee la sesión a través del State para que el grafo de navegación no se reconstruya
    // cada vez que cambia (p. ej. al seleccionar otro paciente).
    val sesionState = app.sesion.sesion.collectAsStateWithLifecycle(initialValue = null)
    val s: Sesion = sesionState.value ?: run {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }

    val nav = rememberNavController()
    val scope = rememberCoroutineScope()
    val inicio = remember {
        when {
            s.token == null -> Rutas.LOGIN
            s.pacienteId != null -> Rutas.INICIO
            else -> Rutas.MIS_PACIENTES
        }
    }

    // Si la sesión se cierra (o el servidor la rechaza), regresa al login.
    LaunchedEffect(s.token) {
        val ruta = nav.currentDestination?.route
        if (s.token == null && ruta != null && ruta != Rutas.LOGIN && ruta != Rutas.REGISTRO) {
            nav.irAlInicio(Rutas.LOGIN)
        }
    }

    val cerrarSesion = remember<() -> Unit> { { scope.launch { app.repo.cerrarSesion() } } }

    NavHost(navController = nav, startDestination = inicio) {
        composable(Rutas.LOGIN) {
            val vm: AuthViewModel = viewModel { AuthViewModel(app.repo) }
            LoginScreen(
                vm = vm,
                onEntrar = { nav.irAlInicio(Rutas.MIS_PACIENTES) },
                onCrearCuenta = { nav.navigate(Rutas.REGISTRO) },
            )
        }
        composable(Rutas.REGISTRO) {
            val vm: AuthViewModel = viewModel { AuthViewModel(app.repo) }
            RegistroScreen(
                vm = vm,
                onRegistrado = { nav.irAlInicio(Rutas.MIS_PACIENTES) },
                onVolver = { nav.popBackStack() },
            )
        }
        composable(Rutas.MIS_PACIENTES) {
            val vm: PacientesViewModel = viewModel { PacientesViewModel(app.repo) }
            MisPacientesScreen(
                vm = vm,
                nombreUsuario = sesionState.value?.nombreUsuario,
                pacienteSeleccionadoId = sesionState.value?.pacienteId,
                onSeleccionado = { nav.irAlInicio(Rutas.INICIO) },
                onCerrarSesion = cerrarSesion,
            )
        }
        composable(Rutas.INICIO) { entry ->
            val pacienteId = sesionState.value?.pacienteId
            if (pacienteId == null) {
                LaunchedEffect(Unit) { nav.irAlInicio(Rutas.MIS_PACIENTES) }
                return@composable
            }
            InicioScreen(
                vm = bitacoraVm(nav, app, pacienteId, entry),
                nombreUsuario = sesionState.value?.nombreUsuario,
                pacienteNombre = sesionState.value?.pacienteNombre,
                onSignos = { nav.navigate(Rutas.SIGNOS) },
                onRegistro = { nav.navigate(Rutas.registro(it)) },
                onIncidente = { nav.navigate(Rutas.INCIDENTE) },
                onRelevo = { nav.navigate(Rutas.RELEVO) },
                onPlan = { nav.navigate(Rutas.PLAN) },
                onContactos = { nav.navigate(Rutas.CONTACTOS) },
                onCambiarPaciente = { nav.navigate(Rutas.MIS_PACIENTES) },
                onCerrarSesion = cerrarSesion,
            )
        }
        composable(Rutas.SIGNOS) { entry ->
            val id = sesionState.value?.pacienteId ?: return@composable
            SignosScreen(bitacoraVm(nav, app, id, entry), onListo = { nav.popBackStack() })
        }
        composable(Rutas.REGISTRO_BITACORA) { entry ->
            val id = sesionState.value?.pacienteId ?: return@composable
            val tipo = TipoRegistro.de(entry.arguments?.getString("tipo"))
            NuevoRegistroScreen(bitacoraVm(nav, app, id, entry), tipo, onListo = { nav.popBackStack() })
        }
        composable(Rutas.INCIDENTE) { entry ->
            val id = sesionState.value?.pacienteId ?: return@composable
            IncidenteScreen(bitacoraVm(nav, app, id, entry), onListo = { nav.popBackStack() })
        }
        composable(Rutas.RELEVO) { entry ->
            val id = sesionState.value?.pacienteId ?: return@composable
            val bitacora = bitacoraVm(nav, app, id, entry)
            val vm: RelevoViewModel = viewModel { RelevoViewModel(app.repo, id) }
            RelevoScreen(vm, hayTurno = bitacora.dia?.turno != null, onListo = { nav.popBackStack() })
        }
        composable(Rutas.PLAN) { entry ->
            val id = sesionState.value?.pacienteId ?: return@composable
            val bitacora = bitacoraVm(nav, app, id, entry)
            val vm: PlanViewModel = viewModel { PlanViewModel(app.repo, id) }
            PlanScreen(vm, soloLectura = bitacora.soloLectura, onVolver = { nav.popBackStack() })
        }
        composable(Rutas.CONTACTOS) { entry ->
            val id = sesionState.value?.pacienteId ?: return@composable
            val bitacora = bitacoraVm(nav, app, id, entry)
            val vm: ContactosViewModel = viewModel { ContactosViewModel(app.repo, id) }
            ContactosScreen(vm, soloLectura = bitacora.soloLectura, onVolver = { nav.popBackStack() })
        }
    }
}

/**
 * La bitácora del día se comparte entre Inicio y sus formularios: el ViewModel vive en la
 * entrada de Inicio, así al guardar un formulario y regresar ya está actualizado.
 */
@Composable
private fun bitacoraVm(
    nav: NavHostController,
    app: CuidadoresApp,
    pacienteId: String,
    entry: NavBackStackEntry,
): BitacoraViewModel {
    val dueno = remember(entry) {
        runCatching { nav.getBackStackEntry(Rutas.INICIO) }.getOrDefault(entry)
    }
    return viewModel(viewModelStoreOwner = dueno, key = "bitacora-$pacienteId") {
        BitacoraViewModel(app.repo, pacienteId)
    }
}

/** Navega a [ruta] y limpia la pila para que "atrás" no regrese a pantallas viejas. */
private fun NavHostController.irAlInicio(ruta: String) {
    navigate(ruta) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}
