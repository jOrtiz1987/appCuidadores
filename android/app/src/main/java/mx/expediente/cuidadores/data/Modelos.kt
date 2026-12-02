package mx.expediente.cuidadores.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Usuario(
    val id: String,
    val name: String,
    val email: String? = null,
    val role: String,
)

@Serializable
data class AuthResponse(val token: String, val user: Usuario)

@Serializable
data class LoginRequest(val email: String, val password: String)

@Serializable
data class RegistroRequest(val name: String, val email: String, val password: String)

/** Resultado de búsqueda: datos mínimos para reconocer al paciente. */
@Serializable
data class PacienteResumen(
    val id: String,
    val nombre: String? = null,
    val apellidos: String? = null,
    val edad: Int? = null,
    val genero: String? = null,
    val estado: String? = null,
    val asignado: Boolean = false,
) {
    val nombreCompleto: String get() = nombreDe(nombre, apellidos)
}

/** Paciente que el cuidador ya tiene asignado (fila activa de paciente_cuidadores). */
@Serializable
data class MiPaciente(
    val id: String,
    val nombre: String? = null,
    val apellidos: String? = null,
    val edad: Int? = null,
    val genero: String? = null,
    val estado: String? = null,
    @SerialName("tipo_cuidador") val tipoCuidador: String? = null,
    val parentesco: String? = null,
    @SerialName("es_principal") val esPrincipal: Boolean = false,
    @SerialName("nivel_acceso") val nivelAcceso: String? = null,
    @SerialName("fecha_inicio") val fechaInicio: String? = null,
) {
    val nombreCompleto: String get() = nombreDe(nombre, apellidos)
}

@Serializable
data class AsignarRequest(
    @SerialName("id_paciente") val idPaciente: String,
    @SerialName("tipo_cuidador") val tipoCuidador: String?,
    val parentesco: String?,
    @SerialName("es_principal") val esPrincipal: Boolean,
)

@Serializable
data class OkResponse(val ok: Boolean = true)

@Serializable
data class ErrorResponse(val error: String)

enum class TipoCuidador(val valor: String, val etiqueta: String) {
    FAMILIAR("familiar", "Familiar"),
    PROFESIONAL("profesional", "Profesional"),
    VOLUNTARIO("voluntario", "Voluntario"),
}

private fun nombreDe(nombre: String?, apellidos: String?): String =
    listOfNotNull(nombre, apellidos).joinToString(" ").ifBlank { "Paciente sin nombre" }
