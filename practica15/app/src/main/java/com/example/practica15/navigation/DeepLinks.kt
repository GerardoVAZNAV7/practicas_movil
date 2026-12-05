package com.example.practica15.navigation

import android.net.Uri

/**
 * Rutas de navegacion y sus Deep Links (esquema practica15://).
 *
 *  practica15://detalle/{id}
 *  practica15://oferta/{codigo}?descuento={descuento}
 *  practica15://mensajes
 */
object DeepLinks {
    const val SCHEME = "practica15"

    // Rutas internas de Navigation Compose
    const val ROUTE_INICIO = "inicio"
    const val ROUTE_DETALLE = "detalle/{id}"
    const val ROUTE_OFERTA = "oferta/{codigo}?descuento={descuento}"
    const val ROUTE_MENSAJES = "mensajes"

    // Patrones de Deep Link registrados en el NavHost
    const val URI_DETALLE = "$SCHEME://detalle/{id}"
    const val URI_OFERTA = "$SCHEME://oferta/{codigo}?descuento={descuento}"
    const val URI_MENSAJES = "$SCHEME://mensajes"

    fun detalle(id: String): Uri = Uri.parse("$SCHEME://detalle/${Uri.encode(id)}")

    fun oferta(codigo: String, descuento: String = "10"): Uri =
        Uri.parse("$SCHEME://oferta/${Uri.encode(codigo)}?descuento=${Uri.encode(descuento)}")

    fun mensajes(): Uri = Uri.parse(URI_MENSAJES)

    /**
     * Convierte el Data Payload de un push en un Deep Link.
     *
     * Claves soportadas:
     *  - deeplink  : URI completa, p. ej. practica15://detalle/42 (tiene prioridad)
     *  - screen    : detalle | oferta | mensajes
     *  - id        : para screen=detalle
     *  - codigo    : para screen=oferta
     *  - descuento : para screen=oferta (opcional)
     *
     * Devuelve null si el payload no indica destino.
     */
    fun fromData(data: Map<String, String?>): Uri? {
        data["deeplink"]?.takeIf { it.startsWith("$SCHEME://") }?.let { return Uri.parse(it) }

        return when (data["screen"]?.trim()?.lowercase()) {
            "detalle" -> detalle(data["id"]?.takeIf { it.isNotBlank() } ?: "1")
            "oferta" -> oferta(
                codigo = data["codigo"]?.takeIf { it.isNotBlank() } ?: "PROMO",
                descuento = data["descuento"]?.takeIf { it.isNotBlank() } ?: "10"
            )
            "mensajes" -> mensajes()
            else -> null
        }
    }
}
