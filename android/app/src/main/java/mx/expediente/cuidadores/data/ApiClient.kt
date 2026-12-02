package mx.expediente.cuidadores.data

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import mx.expediente.cuidadores.BuildConfig
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface ApiService {
    @POST("auth/registro")
    suspend fun registro(@Body body: RegistroRequest): AuthResponse

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): AuthResponse

    @GET("mis-pacientes")
    suspend fun misPacientes(): List<MiPaciente>

    @DELETE("mis-pacientes/{id}")
    suspend fun dejarDeCuidar(@Path("id") idPaciente: String): OkResponse

    // --- Bitácora (todo cuelga del paciente) ---
    @GET("pacientes/{p}/dia")
    suspend fun dia(@Path("p") p: String, @Query("fecha") fecha: String): Dia

    @POST("pacientes/{p}/tomas")
    suspend fun registrarToma(@Path("p") p: String, @Body body: TomaRequest): IdResponse

    @PATCH("pacientes/{p}/tomas/{id}")
    suspend fun corregirToma(@Path("p") p: String, @Path("id") id: Long, @Body body: TomaRequest): OkResponse

    @POST("pacientes/{p}/signos")
    suspend fun registrarSignos(@Path("p") p: String, @Body body: SignosRequest): SignosResponse

    @POST("pacientes/{p}/registros")
    suspend fun registrar(@Path("p") p: String, @Body body: RegistroBitacoraRequest): IdResponse

    @DELETE("pacientes/{p}/registros/{id}")
    suspend fun borrarRegistro(@Path("p") p: String, @Path("id") id: Long): OkResponse

    @POST("pacientes/{p}/incidentes")
    suspend fun reportarIncidente(@Path("p") p: String, @Body body: IncidenteRequest): IdResponse

    @PATCH("pacientes/{p}/incidentes/{id}")
    suspend fun actualizarIncidente(@Path("p") p: String, @Path("id") id: Long, @Body body: EstadoRequest): OkResponse

    @PATCH("pacientes/{p}/alertas/{id}")
    suspend fun atenderAlerta(@Path("p") p: String, @Path("id") id: Long, @Body body: EstadoRequest): OkResponse

    @POST("pacientes/{p}/turnos/iniciar")
    suspend fun iniciarTurno(@Path("p") p: String, @Body body: HoraRequest): TurnoResponse

    @POST("pacientes/{p}/turnos/{id}/terminar")
    suspend fun terminarTurno(@Path("p") p: String, @Path("id") id: Int, @Body body: HoraRequest): OkResponse

    @GET("pacientes/{p}/cuidadores")
    suspend fun cuidadores(@Path("p") p: String): List<Cuidador>

    @GET("pacientes/{p}/relevos")
    suspend fun relevos(@Path("p") p: String): List<Relevo>

    @GET("pacientes/{p}/relevos/resumen")
    suspend fun resumenRelevo(@Path("p") p: String, @Query("hasta") hasta: String): ResumenRelevo

    @POST("pacientes/{p}/relevos")
    suspend fun entregarRelevo(@Path("p") p: String, @Body body: RelevoRequest): IdResponse

    @POST("pacientes/{p}/relevos/{id}/confirmar")
    suspend fun confirmarRelevo(@Path("p") p: String, @Path("id") id: Long): OkResponse

    @GET("pacientes/{p}/contactos")
    suspend fun contactos(@Path("p") p: String): List<Contacto>

    @POST("pacientes/{p}/contactos")
    suspend fun agregarContacto(@Path("p") p: String, @Body body: Contacto): IdResponse

    @PUT("pacientes/{p}/contactos/{id}")
    suspend fun editarContacto(@Path("p") p: String, @Path("id") id: Long, @Body body: Contacto): OkResponse

    @DELETE("pacientes/{p}/contactos/{id}")
    suspend fun borrarContacto(@Path("p") p: String, @Path("id") id: Long): OkResponse

    @GET("pacientes/{p}/plan")
    suspend fun plan(@Path("p") p: String): PlanResponse

    @PUT("pacientes/{p}/plan")
    suspend fun guardarPlan(@Path("p") p: String, @Body body: PlanCuidados): OkResponse
}

object ApiClient {
    val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

    fun crear(baseUrl: String, sesion: SesionStore): ApiService {
        val http = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val token = sesion.tokenActual
                val req = if (token != null) {
                    chain.request().newBuilder().header("Authorization", "Bearer $token").build()
                } else {
                    chain.request()
                }
                chain.proceed(req)
            }
            .apply {
                if (BuildConfig.DEBUG) {
                    addInterceptor(HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BASIC))
                }
            }
            .build()

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(http)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(ApiService::class.java)
    }
}
