package com.example.practica15.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.practica15.data.PushRepository
import com.example.practica15.data.TokenState
import com.example.practica15.navigation.DeepLinks
import com.example.practica15.notifications.NotificationHelper

@Composable
fun HomeScreen(onOpenMensajes: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val tokenState by PushRepository.token.collectAsStateWithLifecycle()
    val messages by PushRepository.messages.collectAsStateWithLifecycle()

    // ---------- Permiso POST_NOTIFICATIONS (Android 13+) ----------
    var permisoConcedido by remember { mutableStateOf(NotificationHelper.canPostNotifications(context)) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        permisoConcedido = granted
        if (!granted) toast(context, "Sin permiso no se mostraran notificaciones")
    }

    // Se vuelve a revisar al regresar de Ajustes
    LifecycleResumeEffect(Unit) {
        permisoConcedido = NotificationHelper.canPostNotifications(context)
        onPauseOrDispose { }
    }

    LaunchedEffect(Unit) {
        if (!permisoConcedido && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        PushRepository.fetchToken()
    }

    // Lanza una notificacion local y avisa si falta el permiso
    fun notificar(channel: String, title: String, body: String, deepLink: android.net.Uri) {
        val ok = NotificationHelper.show(context, channel, title, body, deepLink)
        if (!ok) toast(context, "Concede el permiso de notificaciones primero")
    }

    Scaffold(topBar = { AppTopBar("Practica 15 - Notificaciones") }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // ---------- Estado del permiso ----------
            SectionCard("Permiso de notificaciones") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (permisoConcedido) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                        contentDescription = null,
                        tint = if (permisoConcedido) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(if (permisoConcedido) "POST_NOTIFICATIONS concedido" else "POST_NOTIFICATIONS denegado")
                }
                if (!permisoConcedido) {
                    Spacer(Modifier.size(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }) { Text("Solicitar") }
                        OutlinedButton(onClick = { openNotificationSettings(context) }) { Text("Ajustes") }
                    }
                }
            }

            // ---------- Parte A: notificaciones locales ----------
            SectionCard("Parte A - Notificaciones locales") {
                Text(
                    "Cada boton usa un canal con distinta importancia. Al tocar la notificacion, " +
                        "su PendingIntent abre la pantalla indicada.",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.size(8.dp))

                ActionButton(Icons.Filled.ShoppingBag, "General -> Detalle #101") {
                    notificar(
                        NotificationHelper.CHANNEL_GENERAL,
                        "Tu pedido #101 fue enviado",
                        "Toca para ver el detalle del pedido.",
                        DeepLinks.detalle("101")
                    )
                }
                ActionButton(Icons.Filled.LocalOffer, "Urgente -> Oferta PROMO50") {
                    notificar(
                        NotificationHelper.CHANNEL_URGENTE,
                        "50% de descuento solo hoy",
                        "Usa el codigo PROMO50 antes de medianoche.",
                        DeepLinks.oferta("PROMO50", "50")
                    )
                }
                ActionButton(Icons.Filled.Inbox, "Silenciosa -> Mensajes") {
                    notificar(
                        NotificationHelper.CHANNEL_SILENCIOSO,
                        "Recordatorio",
                        "Revisa tu bandeja de mensajes push.",
                        DeepLinks.mensajes()
                    )
                }
                ActionButton(Icons.Filled.Schedule, "En 5 s -> Detalle #202 (sal de la app)") {
                    if (!permisoConcedido) {
                        toast(context, "Concede el permiso de notificaciones primero")
                    } else {
                        val appContext = context.applicationContext
                        Handler(Looper.getMainLooper()).postDelayed({
                            NotificationHelper.show(
                                appContext,
                                NotificationHelper.CHANNEL_URGENTE,
                                "Notificacion programada",
                                "Llego 5 segundos despues. Toca para ver el pedido #202.",
                                DeepLinks.detalle("202")
                            )
                        }, 5_000)
                        toast(context, "Se mostrara en 5 segundos")
                    }
                }
                OutlinedButton(
                    onClick = { openNotificationSettings(context) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Settings, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Ver canales en Ajustes")
                }
            }

            // ---------- Parte B: Firebase Cloud Messaging ----------
            SectionCard("Parte B - Token FCM del dispositivo") {
                when (val state = tokenState) {
                    TokenState.Cargando -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Obteniendo token...")
                    }
                    is TokenState.Error -> Text(
                        "Error: ${state.mensaje}\n(El emulador necesita Google Play Services e Internet)",
                        color = MaterialTheme.colorScheme.error
                    )
                    is TokenState.Listo -> SelectionContainer {
                        Text(
                            state.token,
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                Spacer(Modifier.size(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        enabled = tokenState is TokenState.Listo,
                        onClick = {
                            (tokenState as? TokenState.Listo)?.let {
                                clipboard.setText(AnnotatedString(it.token))
                                toast(context, "Token copiado (tambien esta en Logcat: FCM_TOKEN)")
                            }
                        }
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Copiar")
                    }
                    OutlinedButton(onClick = { PushRepository.fetchToken() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Refrescar")
                    }
                }
            }

            SectionCard("Mensajes push recibidos") {
                Text("Recibidos en esta sesion: ${messages.size}")
                Spacer(Modifier.size(8.dp))
                ActionButton(Icons.Filled.Inbox, "Abrir bandeja de mensajes", onClick = onOpenMensajes)
                Spacer(Modifier.size(8.dp))
                Text(
                    "Data Payload soportado (Firebase Console > Opciones adicionales > Datos personalizados):\n" +
                        "  screen = detalle | oferta | mensajes\n" +
                        "  id = 42            (detalle)\n" +
                        "  codigo = VERANO25  (oferta)\n" +
                        "  descuento = 25     (oferta)\n" +
                        "  deeplink = practica15://detalle/42  (opcional)",
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun ActionButton(icon: ImageVector, text: String, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Icon(icon, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(text)
    }
}

private fun toast(context: Context, msg: String) =
    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()

private fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}
