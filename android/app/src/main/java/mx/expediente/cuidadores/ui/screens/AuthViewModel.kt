package mx.expediente.cuidadores.ui.screens

import android.util.Patterns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import mx.expediente.cuidadores.data.Repositorio

class AuthViewModel(private val repo: Repositorio) : ViewModel() {
    var cargando by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    fun limpiarError() {
        error = null
    }

    fun login(email: String, password: String, onOk: () -> Unit) {
        if (email.isBlank() || password.isEmpty()) {
            error = "Escribe tu correo y contraseña"
            return
        }
        ejecutar(onOk) { repo.login(email, password) }
    }

    fun registrar(nombre: String, email: String, password: String, confirmar: String, onOk: () -> Unit) {
        error = when {
            nombre.trim().length < 3 -> "Escribe el nombre completo"
            !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() -> "Correo no válido"
            password.length < 8 -> "La contraseña debe tener al menos 8 caracteres"
            password != confirmar -> "Las contraseñas no coinciden"
            else -> null
        }
        if (error != null) return
        ejecutar(onOk) { repo.registrarCuidador(nombre, email, password) }
    }

    private fun ejecutar(onOk: () -> Unit, accion: suspend () -> Result<Unit>) {
        if (cargando) return
        cargando = true
        error = null
        viewModelScope.launch {
            accion()
                .onSuccess { onOk() }
                .onFailure { error = it.message }
            cargando = false
        }
    }
}
