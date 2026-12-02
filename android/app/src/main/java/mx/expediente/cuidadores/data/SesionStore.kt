package mx.expediente.cuidadores.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

private val Context.dataStore by preferencesDataStore(name = "sesion")

data class Sesion(
    val token: String?,
    val nombreUsuario: String?,
    val pacienteId: String?,
    val pacienteNombre: String?,
)

/** Guarda en el teléfono el token y el paciente seleccionado. */
class SesionStore(private val context: Context) {
    private object K {
        val TOKEN = stringPreferencesKey("token")
        val NOMBRE = stringPreferencesKey("nombre_usuario")
        val PACIENTE_ID = stringPreferencesKey("paciente_id")
        val PACIENTE_NOMBRE = stringPreferencesKey("paciente_nombre")
    }

    /** Copia en memoria para que el interceptor HTTP no tenga que leer disco. */
    @Volatile
    var tokenActual: String? = null
        private set

    val sesion: Flow<Sesion> = context.dataStore.data
        .map { p: Preferences ->
            Sesion(p[K.TOKEN], p[K.NOMBRE], p[K.PACIENTE_ID], p[K.PACIENTE_NOMBRE])
        }
        .onEach { tokenActual = it.token }

    suspend fun guardarLogin(auth: AuthResponse) {
        tokenActual = auth.token
        context.dataStore.edit {
            it.clear()
            it[K.TOKEN] = auth.token
            it[K.NOMBRE] = auth.user.name
        }
    }

    suspend fun seleccionarPaciente(id: String, nombre: String) {
        context.dataStore.edit {
            it[K.PACIENTE_ID] = id
            it[K.PACIENTE_NOMBRE] = nombre
        }
    }

    suspend fun quitarPacienteSi(id: String) {
        context.dataStore.edit {
            if (it[K.PACIENTE_ID] == id) {
                it.remove(K.PACIENTE_ID)
                it.remove(K.PACIENTE_NOMBRE)
            }
        }
    }

    suspend fun cerrarSesion() {
        tokenActual = null
        context.dataStore.edit { it.clear() }
    }
}
