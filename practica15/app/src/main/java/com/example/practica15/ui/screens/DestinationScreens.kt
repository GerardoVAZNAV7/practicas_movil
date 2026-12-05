package com.example.practica15.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.practica15.data.PushRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Destino: practica15://detalle/{id} */
@Composable
fun DetalleScreen(id: String, onBack: () -> Unit) {
    Scaffold(topBar = { AppTopBar("Detalle del pedido", onBack) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                Icons.Filled.ShoppingBag, contentDescription = null,
                modifier = Modifier.size(96.dp), tint = MaterialTheme.colorScheme.primary
            )
            Text("Pedido #$id", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("Estado: En camino", style = MaterialTheme.typography.titleMedium)
            Text(
                "Llegaste aqui desde una notificacion (PendingIntent / Deep Link).",
                textAlign = TextAlign.Center
            )
            DeepLinkInfo("practica15://detalle/$id")
        }
    }
}

/** Destino: practica15://oferta/{codigo}?descuento={descuento} */
@Composable
fun OfertaScreen(codigo: String, descuento: String, onBack: () -> Unit) {
    Scaffold(topBar = { AppTopBar("Oferta especial", onBack) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                Icons.Filled.LocalOffer, contentDescription = null,
                modifier = Modifier.size(96.dp), tint = MaterialTheme.colorScheme.secondary
            )
            Text("$descuento% OFF", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Black)
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Text(
                    codigo,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                    style = MaterialTheme.typography.headlineSmall,
                    fontFamily = FontFamily.Monospace
                )
            }
            Text("Codigo y descuento recibidos en el Data Payload.", textAlign = TextAlign.Center)
            DeepLinkInfo("practica15://oferta/$codigo?descuento=$descuento")
        }
    }
}

/** Destino: practica15://mensajes */
@Composable
fun MensajesScreen(onBack: () -> Unit) {
    val messages by PushRepository.messages.collectAsStateWithLifecycle()
    val formato = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    Scaffold(topBar = { AppTopBar("Mensajes push", onBack) }) { padding ->
        if (messages.isEmpty()) {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Filled.Inbox, contentDescription = null, modifier = Modifier.size(72.dp))
                Spacer(Modifier.height(8.dp))
                Text("Aun no llegan mensajes. Envia uno desde Firebase Console.", textAlign = TextAlign.Center)
            }
        } else {
            LazyColumn(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    OutlinedButton(onClick = { PushRepository.clearMessages() }) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = null)
                        Text("  Limpiar")
                    }
                }
                items(messages) { msg ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text(msg.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            if (msg.body.isNotBlank()) Text(msg.body)
                            Text(
                                "${formato.format(Date(msg.timestamp))} - ${msg.origen}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (msg.data.isNotEmpty()) {
                                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                                Text("Data Payload:", style = MaterialTheme.typography.labelMedium)
                                msg.data.forEach { (k, v) ->
                                    Text("$k = $v", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeepLinkInfo(uri: String) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(Modifier.padding(12.dp)) {
            Text("Deep Link", style = MaterialTheme.typography.labelMedium)
            Text(uri, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
        }
    }
}
