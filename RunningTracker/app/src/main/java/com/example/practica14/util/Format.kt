package com.example.practica14.util

import org.osmdroid.util.GeoPoint
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/** Formatos y calculo del PACE (ritmo = minutos por kilometro). */
object Fmt {

    fun duration(ms: Long): String {
        val total = (ms / 1000).coerceAtLeast(0)
        val h = total / 3600
        val m = (total % 3600) / 60
        val s = total % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
    }

    fun distanceKm(meters: Double): String = "%.2f".format(meters / 1000.0)

    /**
     * PACE = tiempo / distancia, expresado en min/km.
     * Ejemplo: 5 km en 30:00 -> 6:00 min/km.
     * Con menos de 20 m recorridos el valor no es confiable, se muestra "--:--".
     */
    fun pace(distanceMeters: Double, elapsedMs: Long): String {
        if (distanceMeters < 20.0 || elapsedMs <= 0) return "--:--"
        val secondsPerKm = (elapsedMs / 1000.0) / (distanceMeters / 1000.0)
        if (secondsPerKm > 5999) return "--:--"
        val total = secondsPerKm.roundToInt()
        return "%d:%02d".format(total / 60, total % 60)
    }

    fun speedKmh(distanceMeters: Double, elapsedMs: Long): String {
        if (elapsedMs <= 0) return "0.0"
        return "%.1f".format((distanceMeters / 1000.0) / (elapsedMs / 3_600_000.0))
    }

    fun date(epochMs: Long): String =
        SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.getDefault()).format(Date(epochMs))

    fun coords(lat: Double, lon: Double): String =
        "%.5f, %.5f".format(Locale.US, lat, lon)
}

/** Codifica/decodifica la ruta para guardarla como texto en Room. */
object RouteCodec {
    fun encode(points: List<GeoPoint>): String =
        points.joinToString(";") { "%.6f,%.6f".format(Locale.US, it.latitude, it.longitude) }

    fun decode(text: String): List<GeoPoint> {
        if (text.isBlank()) return emptyList()
        return text.split(";").mapNotNull { pair ->
            val parts = pair.split(",")
            val lat = parts.getOrNull(0)?.toDoubleOrNull()
            val lon = parts.getOrNull(1)?.toDoubleOrNull()
            if (lat != null && lon != null) GeoPoint(lat, lon) else null
        }
    }
}
