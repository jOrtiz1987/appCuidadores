package mx.expediente.cuidadores.ui.bitacora

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import mx.expediente.cuidadores.data.AlertaNueva
import mx.expediente.cuidadores.data.Dia
import mx.expediente.cuidadores.data.IncidenteRequest
import mx.expediente.cuidadores.data.RegistroBitacoraRequest
import mx.expediente.cuidadores.data.Repositorio
import mx.expediente.cuidadores.data.SignosRequest
import mx.expediente.cuidadores.data.TomaRequest
import java.time.LocalDate

/**
 * Estado de la bitácora del paciente seleccionado. Lo comparten la pantalla de Inicio
 * y los formularios (signos, registros, incidentes), que guardan y luego recargan el día.
 */
class BitacoraViewModel(private val repo: Repositorio, val pacienteId: String) : ViewModel() {

    var fecha by mutableStateOf(LocalDate.now())
        private set
    var dia by mutableStateOf<Dia?>(null)
        private set
    var cargando by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    /** Mensaje corto para mostrar en un Snackbar (p. ej. "Toma registrada"). */
    var aviso by mutableStateOf<String?>(null)
    var guardando by mutableStateOf(false)
        private set
    var errorGuardar by mutableStateOf<String?>(null)

    val esHoy: Boolean get() = fecha == LocalDate.now()
    val soloLectura: Boolean get() = dia?.soloLectura == true

    private var cargaJob: Job? = null

    fun cargar() {
        cargaJob?.cancel()
        cargando = true
        error = null
        val f = fecha
        cargaJob = viewModelScope.launch {
            repo.dia(pacienteId, f.toString())
                .onSuccess { if (f == fecha) dia = it }
                .onFailure { error = it.message }
            cargando = false
        }
    }

    fun cambiarDia(dias: Long) {
        val nueva = fecha.plusDays(dias)
        if (nueva.isAfter(LocalDate.now())) return
        fecha = nueva
        dia = null
        cargar()
    }

    fun irAHoy() {
        if (esHoy) return
        fecha = LocalDate.now()
        dia = null
        cargar()
    }

    fun limpiarErrorGuardar() {
        errorGuardar = null
    }

    /** Ejecuta una escritura, muestra el aviso y recarga el día. */
    private fun <T> guardar(mensaje: String?, accion: suspend () -> Result<T>, onOk: (T) -> Unit = {}) {
        if (guardando) return
        guardando = true
        errorGuardar = null
        viewModelScope.launch {
            accion()
                .onSuccess {
                    if (mensaje != null) aviso = mensaje
                    onOk(it)
                    cargar()
                }
                .onFailure { errorGuardar = it.message }
            guardando = false
        }
    }

    fun registrarToma(r: TomaRequest, idExistente: Long?, onOk: () -> Unit) = guardar(
        "Toma guardada",
        { if (idExistente != null) repo.corregirToma(pacienteId, idExistente, r) else repo.registrarToma(pacienteId, r) },
        { onOk() },
    )

    fun registrarSignos(r: SignosRequest, onOk: (List<AlertaNueva>) -> Unit) =
        guardar("Signos guardados", { repo.registrarSignos(pacienteId, r) }, { onOk(it.alertas) })

    fun registrar(r: RegistroBitacoraRequest, onOk: () -> Unit) =
        guardar("Registro guardado", { repo.registrar(pacienteId, r) }, { onOk() })

    fun borrarRegistro(id: Long) = guardar("Registro borrado", { repo.borrarRegistro(pacienteId, id) })

    fun reportarIncidente(r: IncidenteRequest, onOk: () -> Unit) =
        guardar("Incidente reportado", { repo.reportarIncidente(pacienteId, r) }, { onOk() })

    fun cambiarEstadoIncidente(id: Long, estado: String) =
        guardar("Incidente actualizado", { repo.actualizarIncidente(pacienteId, id, estado) })

    fun atenderAlerta(id: Long, estado: String) =
        guardar(if (estado == "resuelta") "Alerta resuelta" else "Alerta marcada como revisada", { repo.atenderAlerta(pacienteId, id, estado) })

    fun iniciarTurno() = guardar("Turno iniciado", { repo.iniciarTurno(pacienteId, Fechas.ahora()) })

    fun terminarTurno(id: Int) = guardar("Turno terminado", { repo.terminarTurno(pacienteId, id, Fechas.ahora()) })

    fun confirmarRelevo(id: Long) = guardar("Relevo recibido", { repo.confirmarRelevo(pacienteId, id) })
}
