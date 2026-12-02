package mx.expediente.cuidadores

import android.app.Application
import mx.expediente.cuidadores.data.ApiClient
import mx.expediente.cuidadores.data.Repositorio
import mx.expediente.cuidadores.data.SesionStore

/** Contenedor sencillo de dependencias para toda la app. */
class CuidadoresApp : Application() {
    lateinit var sesion: SesionStore
        private set
    lateinit var repo: Repositorio
        private set

    override fun onCreate() {
        super.onCreate()
        sesion = SesionStore(this)
        repo = Repositorio(ApiClient.crear(BuildConfig.API_URL, sesion), sesion)
    }
}
