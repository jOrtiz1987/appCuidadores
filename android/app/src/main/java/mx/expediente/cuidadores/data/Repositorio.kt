package mx.expediente.cuidadores.data

import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException

class Repositorio(private val api: ApiService, val sesion: SesionStore) {

    suspend fun login(email: String, password: String): Result<Unit> = seguro {
        val auth = api.login(LoginRequest(email.trim(), password))
        sesion.guardarLogin(auth)
    }

    suspend fun registrarCuidador(nombre: String, email: String, password: String): Result<Unit> = seguro {
        val auth = api.registro(RegistroRequest(nombre.trim(), email.trim(), password))
        sesion.guardarLogin(auth)
    }

    suspend fun misPacientes(): Result<List<MiPaciente>> = seguro { api.misPacientes() }

    suspend fun dejarDeCuidar(idPaciente: String): Result<Unit> = seguro {
        api.dejarDeCuidar(idPaciente)
        sesion.quitarPacienteSi(idPaciente)
    }

    suspend fun seleccionarPaciente(p: MiPaciente) = sesion.seleccionarPaciente(p.id, p.nombreCompleto)

    suspend fun cerrarSesion() = sesion.cerrarSesion()

    // --- Bitácora ---
    suspend fun dia(p: String, fecha: String) = seguro { api.dia(p, fecha) }
    suspend fun registrarToma(p: String, r: TomaRequest) = seguro { api.registrarToma(p, r); Unit }
    suspend fun corregirToma(p: String, id: Long, r: TomaRequest) = seguro { api.corregirToma(p, id, r); Unit }
    suspend fun registrarSignos(p: String, r: SignosRequest) = seguro { api.registrarSignos(p, r) }
    suspend fun registrar(p: String, r: RegistroBitacoraRequest) = seguro { api.registrar(p, r); Unit }
    suspend fun borrarRegistro(p: String, id: Long) = seguro { api.borrarRegistro(p, id); Unit }
    suspend fun reportarIncidente(p: String, r: IncidenteRequest) = seguro { api.reportarIncidente(p, r); Unit }
    suspend fun actualizarIncidente(p: String, id: Long, estado: String) =
        seguro { api.actualizarIncidente(p, id, EstadoRequest(estado)); Unit }
    suspend fun atenderAlerta(p: String, id: Long, estado: String) =
        seguro { api.atenderAlerta(p, id, EstadoRequest(estado)); Unit }
    suspend fun iniciarTurno(p: String, inicio: String) = seguro { api.iniciarTurno(p, HoraRequest(inicio = inicio)).turno }
    suspend fun terminarTurno(p: String, id: Int, fin: String) = seguro { api.terminarTurno(p, id, HoraRequest(fin = fin)); Unit }
    suspend fun cuidadores(p: String) = seguro { api.cuidadores(p) }
    suspend fun relevos(p: String) = seguro { api.relevos(p) }
    suspend fun resumenRelevo(p: String, hasta: String) = seguro { api.resumenRelevo(p, hasta) }
    suspend fun entregarRelevo(p: String, r: RelevoRequest) = seguro { api.entregarRelevo(p, r); Unit }
    suspend fun confirmarRelevo(p: String, id: Long) = seguro { api.confirmarRelevo(p, id); Unit }
    suspend fun contactos(p: String) = seguro { api.contactos(p) }
    suspend fun guardarContacto(p: String, c: Contacto) = seguro {
        if (c.id > 0) api.editarContacto(p, c.id, c) else api.agregarContacto(p, c)
        Unit
    }
    suspend fun borrarContacto(p: String, id: Long) = seguro { api.borrarContacto(p, id); Unit }
    suspend fun plan(p: String) = seguro { api.plan(p).plan }
    suspend fun guardarPlan(p: String, plan: PlanCuidados) = seguro { api.guardarPlan(p, plan); Unit }

    /** Convierte errores de red y HTTP en mensajes claros para la pantalla. */
    private suspend fun <T> seguro(bloque: suspend () -> T): Result<T> =
        try {
            Result.success(bloque())
        } catch (e: HttpException) {
            val tokenEnviado = sesion.tokenActual != null
            if (e.code() == 401 && tokenEnviado) sesion.cerrarSesion()
            Result.failure(ErrorApi(mensajeDe(e)))
        } catch (e: IOException) {
            Result.failure(ErrorApi("No se pudo conectar con el servidor. Revisa tu conexión."))
        } catch (e: SerializationException) {
            Result.failure(ErrorApi("El servidor respondió algo inesperado."))
        }

    private fun mensajeDe(e: HttpException): String {
        val cuerpo = runCatching { e.response()?.errorBody()?.string() }.getOrNull()
        val msg = cuerpo?.let { runCatching { ApiClient.json.decodeFromString(ErrorResponse.serializer(), it).error }.getOrNull() }
        return msg ?: "Error del servidor (${e.code()})"
    }
}

class ErrorApi(message: String) : Exception(message)
