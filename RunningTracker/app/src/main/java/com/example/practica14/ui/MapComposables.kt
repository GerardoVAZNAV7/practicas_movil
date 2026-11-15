package com.example.practica14.ui

import android.graphics.Paint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.practica14.BuildConfig
import com.example.practica14.R
import com.example.practica14.data.MarcadorEntity
import com.example.practica14.util.Fmt
import com.example.practica14.util.vectorToBitmap
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

private val DEFAULT_CENTER = GeoPoint(25.7905, -108.9875) // Los Mochis, Sinaloa
private const val ROUTE_COLOR = 0xFFE8590C.toInt()

private fun newRouteLine(): Polyline = Polyline().apply {
    outlinePaint.color = ROUTE_COLOR
    outlinePaint.strokeWidth = 14f
    outlinePaint.strokeCap = Paint.Cap.ROUND
    outlinePaint.strokeJoin = Paint.Join.ROUND
}

// tile.openstreetmap.org bloquea apps (403). CARTO sirve los mismos datos OSM y pide key (en local.properties).
// La key va en la URL, no en el nombre del archivo: se agrega en getTileURLString y no en el ending.
private object CARTO_VOYAGER : XYTileSource(
    "CartoVoyager", 0, 20, 256, ".png",
    arrayOf("https://basemaps.cartocdn.com/rastertiles/voyager/"),
    "© OpenStreetMap contributors © CARTO"
) {
    override fun getTileURLString(pMapTileIndex: Long): String =
        super.getTileURLString(pMapTileIndex) + "?key=" + BuildConfig.CARTO_API_KEY
}
private const val ATRIBUCION = "© OpenStreetMap contributors © CARTO"

private fun newMapView(context: android.content.Context): MapView = MapView(context).apply {
    setTileSource(CARTO_VOYAGER)
    overlays.add(CopyrightOverlay(context).apply { setCopyrightNotice(ATRIBUCION) })
    setMultiTouchControls(true)
    isTilesScaledToDpi = true
    zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
    controller.setZoom(17.0)
    controller.setCenter(DEFAULT_CENTER)
}

/**
 * Mapa principal: ubicacion en vivo (icono ROJO), ruta recorrida (Polyline),
 * marcadores guardados en Room y long-press para crear nuevos marcadores.
 */
@Composable
fun RunMap(
    modifier: Modifier,
    route: List<GeoPoint>,
    marcadores: List<MarcadorEntity>,
    locationEnabled: Boolean,
    initialCenter: GeoPoint?,
    recenterKey: Int,
    onLongPress: (GeoPoint) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val onLongPressState by rememberUpdatedState(onLongPress)

    val mapView = remember { newMapView(context) }
    val routeLine = remember { newRouteLine() }

    // RETO Fase 2 - Interaccion: toque prolongado sobre el mapa
    val eventsOverlay = remember {
        MapEventsOverlay(object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean = false
            override fun longPressHelper(p: GeoPoint?): Boolean {
                if (p != null) onLongPressState(p)
                return true
            }
        })
    }

    // RETO Fase 1 - Icono de ubicacion ROJO (Vector Asset -> Bitmap)
    val locationOverlay = remember {
        MyLocationNewOverlay(GpsMyLocationProvider(context), mapView).apply {
            val density = context.resources.displayMetrics.density
            val size = (36 * density).toInt()
            val person = vectorToBitmap(context, R.drawable.ic_person_red, size)
            val arrow = vectorToBitmap(context, R.drawable.ic_arrow_red, size)
            setPersonIcon(person)
            setPersonHotspot(person.width / 2f, person.height / 2f)
            setDirectionArrow(person, arrow)
        }
    }

    // Orden de capas: eventos (abajo) -> ruta -> ubicacion
    remember(mapView) {
        mapView.overlays.add(0, eventsOverlay)
        mapView.overlays.add(routeLine)
        mapView.overlays.add(locationOverlay)
        true
    }

    // Ciclo de vida: pausa/reanuda el mapa y el GPS del overlay
    DisposableEffect(lifecycleOwner, locationEnabled) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    mapView.onResume()
                    if (locationEnabled) {
                        locationOverlay.enableMyLocation()
                        locationOverlay.enableFollowLocation()
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    locationOverlay.disableMyLocation()
                    mapView.onPause()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            locationOverlay.disableMyLocation()
        }
    }
    DisposableEffect(mapView) {
        onDispose { mapView.onDetach() }
    }

    LaunchedEffect(initialCenter) {
        initialCenter?.let { mapView.controller.setCenter(it) }
    }
    LaunchedEffect(recenterKey) {
        if (recenterKey > 0 && locationEnabled) locationOverlay.enableFollowLocation()
    }

    AndroidView(
        modifier = modifier,
        factory = { mapView },
        update = { mv ->
            routeLine.setPoints(route)

            // Redibuja los marcadores guardados en Room
            mv.overlays.removeAll { it is Marker }
            marcadores.forEach { m ->
                mv.overlays.add(
                    Marker(mv).apply {
                        position = GeoPoint(m.latitud, m.longitud)
                        title = m.titulo
                        snippet = Fmt.coords(m.latitud, m.longitud)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    }
                )
            }
            mv.invalidate()
        }
    )
}

/** Mapa de solo lectura que muestra la ruta de un entrenamiento guardado. */
@Composable
fun StaticRouteMap(points: List<GeoPoint>, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mapView = remember { newMapView(context) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { mapView },
        update = { mv ->
            mv.overlays.removeAll { it is Marker || it is Polyline }
            if (points.isNotEmpty()) {
                mv.overlays.add(newRouteLine().apply { setPoints(points) })
                mv.overlays.add(Marker(mv).apply {
                    position = points.first()
                    title = "Inicio"
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                })
                mv.overlays.add(Marker(mv).apply {
                    position = points.last()
                    title = "Meta"
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                })
                if (points.size >= 2) {
                    val zoomToRoute = {
                        mv.zoomToBoundingBox(
                            BoundingBox.fromGeoPoints(points).increaseByScale(1.4f), false
                        )
                    }
                    if (mv.isLayoutOccurred) zoomToRoute()
                    else mv.addOnFirstLayoutListener { _, _, _, _, _ -> zoomToRoute() }
                } else {
                    mv.controller.setCenter(points.first())
                }
            }
            mv.invalidate()
        }
    )
}
