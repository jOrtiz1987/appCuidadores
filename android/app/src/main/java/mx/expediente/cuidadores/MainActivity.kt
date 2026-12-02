package mx.expediente.cuidadores

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import mx.expediente.cuidadores.ui.AppNav
import mx.expediente.cuidadores.ui.theme.CuidadoresTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as CuidadoresApp
        setContent {
            CuidadoresTheme {
                AppNav(app)
            }
        }
    }
}
