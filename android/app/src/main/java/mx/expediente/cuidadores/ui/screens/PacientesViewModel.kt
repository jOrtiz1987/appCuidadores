package mx.expediente.cuidadores.ui.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import mx.expediente.cuidadores.data.MiPaciente
import mx.expediente.cuidadores.data.Repositorio

class PacientesViewModel(private val repo: Repositorio) : ViewModel() {

    // --- Mis pacientes ---
    var misPacientes by mutableStateOf<List<MiPaciente>>(emptyList())
        private set
    var cargando by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    fun cargarMisPacientes() {
        cargando = true
        error = null
        viewModelScope.launch {
            repo.misPacientes()
                .onSuccess { misPacientes = it }
                .onFailure { error = it.message }
            cargando = false
        }
    }

    fun seleccionar(p: MiPaciente, onOk: () -> Unit) {
        viewModelScope.launch {
            repo.seleccionarPaciente(p)
            onOk()
        }
    }

    fun dejarDeCuidar(p: MiPaciente) {
        viewModelScope.launch {
            repo.dejarDeCuidar(p.id)
                .onSuccess { misPacientes = misPacientes.filterNot { it.id == p.id } }
                .onFailure { error = it.message }
        }
    }
}
