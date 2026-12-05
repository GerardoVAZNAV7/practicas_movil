package com.example.practica15.data

import android.util.Log
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Un mensaje push recibido, con su Data Payload. */
data class PushMessage(
    val title: String,
    val body: String,
    val data: Map<String, String>,
    val origen: String,
    val timestamp: Long = System.currentTimeMillis()
)

/** Estado del token FCM para la UI. */
sealed interface TokenState {
    data object Cargando : TokenState
    data class Listo(val token: String) : TokenState
    data class Error(val mensaje: String) : TokenState
}

/**
 * Repositorio en memoria compartido entre el servicio de FCM y la UI de Compose.
 */
object PushRepository {
    const val TAG = "FCM_TOKEN"

    private val _token = MutableStateFlow<TokenState>(TokenState.Cargando)
    val token: StateFlow<TokenState> = _token.asStateFlow()

    private val _messages = MutableStateFlow<List<PushMessage>>(emptyList())
    val messages: StateFlow<List<PushMessage>> = _messages.asStateFlow()

    /** Pide el token de registro del dispositivo a Firebase. */
    fun fetchToken() {
        _token.value = TokenState.Cargando
        FirebaseMessaging.getInstance().token
            .addOnSuccessListener { token ->
                Log.d(TAG, "Token FCM: $token")
                _token.value = TokenState.Listo(token)
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "No se pudo obtener el token", e)
                _token.value = TokenState.Error(e.message ?: "Error desconocido")
            }
    }

    /** Llamado desde onNewToken cuando Firebase rota el token. */
    fun onNewToken(token: String) {
        Log.d(TAG, "Nuevo token FCM: $token")
        _token.value = TokenState.Listo(token)
    }

    fun addMessage(message: PushMessage) {
        _messages.update { listOf(message) + it }
    }

    fun clearMessages() {
        _messages.value = emptyList()
    }
}
