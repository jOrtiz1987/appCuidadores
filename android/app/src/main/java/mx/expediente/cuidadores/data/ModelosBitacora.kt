package mx.expediente.cuidadores.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

// ---------------------------------------------------------------------
// Día completo (GET pacientes/{id}/dia)
// ---------------------------------------------------------------------

@Serializable
data class Dia(
    val fecha: String,
    @SerialName("nivel_acceso") val nivelAcceso: String? = null,
    val turno: Turno? = null,
    val medicamentos: List<Medicamento> = emptyList(),
    val signos: List<Lectura> = emptyList(),
    val registros: List<Registro> = emptyList(),
    val incidentes: List<Incidente> = emptyList(),
    val alertas: List<Alerta> = emptyList(),
    @SerialName("relevos_por_confirmar") val relevosPorConfirmar: List<Relevo> = emptyList(),
    @SerialName("liquidos_ml") val liquidosMl: Double = 0.0,
    @SerialName("meta_liquidos_ml") val metaLiquidosMl: Int? = null,
) {
    val soloLectura: Boolean get() = nivelAcceso == "lectura"
}

@Serializable
data class IdResponse(val id: Long = 0)

// ---------------------------------------------------------------------
// Medicamentos (de recetas / detalle_receta) y tomas
// ---------------------------------------------------------------------

@Serializable
data class Medicamento(
    val id: Int,
    val medicamento: String,
    val dosis: String? = null,
    val frecuencia: String? = null,
    @SerialName("via_administracion") val via: String? = null,
    @SerialName("duracion_dias") val duracionDias: Int? = null,
    val instrucciones: String? = null,
    @SerialName("folio_unico") val folio: String? = null,
    @SerialName("vigente_hasta") val vigenteHasta: String? = null,
    /** Horas sugeridas ("08:00") según la frecuencia de la receta. */
    val horarios: List<String> = emptyList(),
    val tomas: List<Toma> = emptyList(),
)

@Serializable
data class Toma(
    val id: Long,
    @SerialName("id_detalle_receta") val idDetalleReceta: Int? = null,
    @SerialName("programada_para") val programadaPara: String? = null,
    @SerialName("administrada_en") val administradaEn: String? = null,
    val estado: String? = null,
    @SerialName("dosis_administrada") val dosisAdministrada: String? = null,
    val motivo: String? = null,
    val notas: String? = null,
    val cuidador: String? = null,
)

@Serializable
data class TomaRequest(
    @SerialName("id_detalle_receta") val idDetalleReceta: Int,
    val estado: String,
    @SerialName("programada_para") val programadaPara: String? = null,
    @SerialName("administrada_en") val administradaEn: String? = null,
    @SerialName("dosis_administrada") val dosisAdministrada: String? = null,
    val motivo: String? = null,
    val notas: String? = null,
)

enum class EstadoToma(val valor: String, val etiqueta: String) {
    ADMINISTRADA("administrada", "Se le dio"),
    OMITIDA("omitida", "No se le dio"),
    RECHAZADA("rechazada", "La rechazó"),
    VOMITADA("vomitada", "La vomitó"),
    SIN_EXISTENCIA("sin_existencia", "No hay medicamento"),
    PENDIENTE("pendiente", "Pendiente");

    companion object {
        fun de(valor: String?) = entries.firstOrNull { it.valor == valor } ?: PENDIENTE
    }
}

// ---------------------------------------------------------------------
// Signos vitales (lecturas_salud)
// ---------------------------------------------------------------------

@Serializable
data class Lectura(
    val id: Long,
    @SerialName("fecha_registro") val fechaRegistro: String? = null,
    val origen: String? = null,
    @SerialName("presion_sistolica") val presionSistolica: Double? = null,
    @SerialName("presion_diastolica") val presionDiastolica: Double? = null,
    @SerialName("frecuencia_cardiaca") val frecuenciaCardiaca: Int? = null,
    @SerialName("oxigeno_sangre") val oxigeno: Double? = null,
    @SerialName("temperatura_corporal") val temperatura: Double? = null,
    val glucosa: Int? = null,
    @SerialName("frecuencia_respiratoria") val frecuenciaRespiratoria: Int? = null,
    val peso: Double? = null,
    val notas: String? = null,
    @SerialName("es_anomalia") val esAnomalia: Boolean = false,
    @SerialName("registrado_por") val registradoPor: String? = null,
)

@Serializable
data class SignosRequest(
    @SerialName("presion_sistolica") val presionSistolica: Double? = null,
    @SerialName("presion_diastolica") val presionDiastolica: Double? = null,
    @SerialName("frecuencia_cardiaca") val frecuenciaCardiaca: Int? = null,
    @SerialName("oxigeno_sangre") val oxigeno: Double? = null,
    @SerialName("temperatura_corporal") val temperatura: Double? = null,
    val glucosa: Int? = null,
    @SerialName("frecuencia_respiratoria") val frecuenciaRespiratoria: Int? = null,
    val peso: Double? = null,
    val notas: String? = null,
    @SerialName("fecha_registro") val fechaRegistro: String? = null,
)

@Serializable
data class AlertaNueva(val tipo: String, val descripcion: String, val severidad: String? = null)

@Serializable
data class SignosResponse(val id: Long = 0, val alertas: List<AlertaNueva> = emptyList())

// ---------------------------------------------------------------------
// Registros de la bitácora
// ---------------------------------------------------------------------

@Serializable
data class Registro(
    val id: Long,
    @SerialName("fecha_hora") val fechaHora: String? = null,
    val tipo: String,
    val subtipo: String? = null,
    val cantidad: Double? = null,
    val unidad: String? = null,
    val escala: Int? = null,
    val nota: String? = null,
    val datos: JsonObject? = null,
    val cuidador: String? = null,
    val mio: Boolean = false,
)

@Serializable
data class RegistroBitacoraRequest(
    val tipo: String,
    val subtipo: String? = null,
    val cantidad: Double? = null,
    val unidad: String? = null,
    val escala: Int? = null,
    val nota: String? = null,
    val datos: JsonObject? = null,
    @SerialName("fecha_hora") val fechaHora: String? = null,
)

// ---------------------------------------------------------------------
// Incidentes y alertas
// ---------------------------------------------------------------------

@Serializable
data class Incidente(
    val id: Long,
    @SerialName("fecha_hora") val fechaHora: String? = null,
    val tipo: String? = null,
    val lugar: String? = null,
    val descripcion: String? = null,
    @SerialName("hubo_lesion") val huboLesion: Boolean? = null,
    @SerialName("descripcion_lesion") val descripcionLesion: String? = null,
    val severidad: String? = null,
    @SerialName("perdio_conocimiento") val perdioConocimiento: Boolean? = null,
    @SerialName("acciones_tomadas") val accionesTomadas: String? = null,
    @SerialName("requirio_atencion_medica") val requirioAtencionMedica: Boolean? = null,
    @SerialName("se_aviso_a") val seAvisoA: String? = null,
    val estado: String? = null,
    val cuidador: String? = null,
)

@Serializable
data class IncidenteRequest(
    val tipo: String,
    @SerialName("fecha_hora") val fechaHora: String? = null,
    val lugar: String? = null,
    val descripcion: String,
    @SerialName("hubo_lesion") val huboLesion: Boolean? = null,
    @SerialName("descripcion_lesion") val descripcionLesion: String? = null,
    val severidad: String? = null,
    @SerialName("perdio_conocimiento") val perdioConocimiento: Boolean? = null,
    @SerialName("acciones_tomadas") val accionesTomadas: String? = null,
    @SerialName("requirio_atencion_medica") val requirioAtencionMedica: Boolean? = null,
    @SerialName("se_aviso_a") val seAvisoA: String? = null,
)

@Serializable
data class EstadoRequest(
    val estado: String,
    val notas: String? = null,
    @SerialName("acciones_tomadas") val accionesTomadas: String? = null,
)

@Serializable
data class Alerta(
    val id: Long,
    val tipo: String? = null,
    val descripcion: String? = null,
    val estado: String? = null,
    val origen: String? = null,
    val severidad: String? = null,
    @SerialName("fecha_creacion") val fechaCreacion: String? = null,
)

// ---------------------------------------------------------------------
// Turnos, cuidadores y relevos SBAR
// ---------------------------------------------------------------------

@Serializable
data class Turno(
    val id: Int,
    @SerialName("inicio_real") val inicioReal: String? = null,
    @SerialName("fin_programado") val finProgramado: String? = null,
    val estado: String? = null,
)

@Serializable
data class TurnoResponse(val turno: Turno? = null)

@Serializable
data class HoraRequest(
    val inicio: String? = null,
    val fin: String? = null,
)

@Serializable
data class Cuidador(
    val id: String,
    val name: String,
    @SerialName("tipo_cuidador") val tipoCuidador: String? = null,
    val parentesco: String? = null,
    @SerialName("es_principal") val esPrincipal: Boolean = false,
    @SerialName("soy_yo") val soyYo: Boolean = false,
)

@Serializable
data class Relevo(
    val id: Long,
    val entrega: String? = null,
    @SerialName("entrega_nombre") val entregaNombre: String? = null,
    val recibe: String? = null,
    @SerialName("recibe_nombre") val recibeNombre: String? = null,
    @SerialName("fecha_hora") val fechaHora: String? = null,
    @SerialName("periodo_desde") val periodoDesde: String? = null,
    @SerialName("periodo_hasta") val periodoHasta: String? = null,
    val situacion: String? = null,
    val antecedentes: String? = null,
    val evaluacion: String? = null,
    val recomendaciones: String? = null,
    @SerialName("recibido_en") val recibidoEn: String? = null,
)

@Serializable
data class RelevoRequest(
    val recibe: String? = null,
    val situacion: String,
    val antecedentes: String? = null,
    val evaluacion: String? = null,
    val recomendaciones: String? = null,
    @SerialName("fecha_hora") val fechaHora: String? = null,
    @SerialName("terminar_turno") val terminarTurno: Boolean = true,
)

@Serializable
data class TomaResumen(
    val estado: String? = null,
    val medicamento: String? = null,
    val hora: String? = null,
    val motivo: String? = null,
)

@Serializable
data class ConteoRegistro(val tipo: String, val veces: Int = 0, val ml: Double? = null)

@Serializable
data class IncidenteResumen(
    val id: Long,
    val tipo: String? = null,
    @SerialName("fecha_hora") val fechaHora: String? = null,
    val severidad: String? = null,
    val estado: String? = null,
)

@Serializable
data class ResumenRelevo(
    val desde: String,
    val hasta: String,
    val tomas: List<TomaResumen> = emptyList(),
    val registros: List<ConteoRegistro> = emptyList(),
    val incidentes: List<IncidenteResumen> = emptyList(),
    @SerialName("signos_capturados") val signosCapturados: Int = 0,
    @SerialName("signos_fuera_de_rango") val signosFueraDeRango: Int = 0,
    @SerialName("alertas_pendientes") val alertasPendientes: Int = 0,
)

// ---------------------------------------------------------------------
// Contactos y plan de cuidados
// ---------------------------------------------------------------------

@Serializable
data class Contacto(
    val id: Long = 0,
    val nombre: String,
    val parentesco: String? = null,
    val telefono: String? = null,
    @SerialName("telefono_alterno") val telefonoAlterno: String? = null,
    val email: String? = null,
    @SerialName("es_emergencia") val esEmergencia: Boolean = true,
    @SerialName("es_responsable_legal") val esResponsableLegal: Boolean = false,
    val prioridad: Int? = null,
    val notas: String? = null,
)

@Serializable
data class PlanCuidados(
    val dieta: String? = null,
    @SerialName("textura_alimentos") val texturaAlimentos: String? = null,
    @SerialName("meta_liquidos_ml") val metaLiquidosMl: Int? = null,
    val movilidad: String? = null,
    @SerialName("ayudas_tecnicas") val ayudasTecnicas: String? = null,
    @SerialName("riesgo_caidas") val riesgoCaidas: String? = null,
    @SerialName("cambios_posicion_horas") val cambiosPosicionHoras: Int? = null,
    @SerialName("rutina_sueno") val rutinaSueno: String? = null,
    val preferencias: String? = null,
    @SerialName("que_lo_calma") val queLoCalma: String? = null,
    @SerialName("directivas_anticipadas") val directivasAnticipadas: String? = null,
    val notas: String? = null,
    @SerialName("actualizado_por_nombre") val actualizadoPorNombre: String? = null,
    @SerialName("fecha_actualizacion") val fechaActualizacion: String? = null,
)

@Serializable
data class PlanResponse(val plan: PlanCuidados? = null)
