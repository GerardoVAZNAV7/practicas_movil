package com.example.practica15

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.example.practica15.data.PushMessage
import com.example.practica15.data.PushRepository
import com.example.practica15.navigation.AppNavHost
import com.example.practica15.navigation.DeepLinks
import com.example.practica15.ui.theme.Practica15Theme

class MainActivity : ComponentActivity() {

    private var navController: NavHostController? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Si la app se abrio desde un push en segundo plano, convierte los extras en Deep Link.
        // Con intent.data puesto, el NavHost lo resuelve solo en el arranque en frio.
        if (savedInstanceState == null) resolveDeepLink(intent)

        setContent {
            Practica15Theme {
                val nav = rememberNavController()
                navController = nav
                AppNavHost(navController = nav)
            }
        }
    }

    /** La actividad ya estaba abierta (singleTop): navegar al destino del Deep Link. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        resolveDeepLink(intent)
        setIntent(intent)
        intent.data?.let { uri ->
            Log.d(TAG, "Deep Link (onNewIntent): $uri")
            navController?.navigate(uri)
        }
    }

    /**
     * Cuando FCM trae "notification" y la app esta en segundo plano, el sistema muestra la
     * notificacion y al tocarla abre la actividad LAUNCHER con el Data Payload en los extras.
     * Aqui se leen esos extras y se transforman en un Deep Link practica15://...
     */
    private fun resolveDeepLink(intent: Intent) {
        if (intent.data != null) return
        val extras = intent.extras ?: return

        val esPush = extras.containsKey("google.message_id")
        val data = extras.keySet()
            .filterNot { it.startsWith("google.") || it.startsWith("gcm.") || it == "from" || it == "collapse_key" }
            .associateWith { extras.getString(it) }

        val deepLink = DeepLinks.fromData(data) ?: if (esPush) DeepLinks.mensajes() else null

        if (esPush) {
            PushRepository.addMessage(
                PushMessage(
                    title = extras.getString("gcm.notification.title") ?: "Push abierto desde la bandeja",
                    body = extras.getString("gcm.notification.body") ?: "",
                    data = data.mapValues { it.value.orEmpty() },
                    origen = "Segundo plano (notificacion del sistema tocada)"
                )
            )
        }

        if (deepLink != null) {
            Log.d(TAG, "Deep Link desde Data Payload: $deepLink")
            intent.action = Intent.ACTION_VIEW
            intent.data = deepLink
        }
    }

    companion object {
        private const val TAG = "DEEP_LINK"
    }
}
