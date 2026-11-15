# Práctica 14 – GPS y Mapas · Running Tracker

App nativa de **running** para Android 14 (Kotlin + Jetpack Compose). Registra entrenamientos con GPS,
dibuja el recorrido en un mapa, y calcula **distancia**, **tiempo** y **PACE** (min/km).

> **Mapa:** se usa **osmdroid** con teselas de **CARTO Voyager** (datos de OpenStreetMap). El servidor
> `tile.openstreetmap.org` se reserva para uso humano y devuelve **403** a las apps, por eso no se usa.
> CARTO sí pide una **API key gratuita**, que se guarda en `local.properties` (ver abajo) y **no** se sube al repo.

## Funciones

| Función | Detalle |
|---|---|
| Permisos en tiempo de ejecución | `ACCESS_FINE/COARSE_LOCATION` (+ `POST_NOTIFICATIONS` en Android 13+). Maneja aprobación, denegación, denegación permanente (botón a Ajustes) y solo ubicación aproximada |
| GPS | `FusedLocationProviderClient`: lectura puntual (`getCurrentLocation`) y actualizaciones continuas durante el entrenamiento |
| Mapa | OSMdroid en Compose (`AndroidView`), ciclo de vida respetado (`onResume/onPause/onDetach`) |
| Recorrido | `Polyline` que se dibuja en tiempo real |
| Métricas | Distancia (filtrando ruido del GPS), tiempo (con pausa) y **PACE = tiempo / distancia** |
| Segundo plano | Servicio en primer plano `foregroundServiceType="location"` (obligatorio en Android 14) |
| Historial | Entrenamientos guardados en Room; al tocar uno se ve su ruta |
| **Reto Fase 1** | Vector Asset **rojo** (`ic_person_red`, `ic_arrow_red`) → Bitmap → `setPersonIcon()` / `setDirectionArrow()` |
| **Reto Fase 2** | `MarcadorEntity`, `MarcadorDao` (`suspend` + `Flow`), `AppDatabase` Singleton, **long press** en el mapa guarda un marcador |

## Cómo abrirlo

1. Android Studio (Koala / Ladybug o superior) → **File > Open** → carpeta `RunningTracker`.
2. Agrega tu key de CARTO en `local.properties` (junto a `sdk.dir`), sin comillas:
   `carto.apiKey=TU_KEY`. Se genera gratis en [carto.com/basemaps/apikey](https://carto.com/basemaps/apikey).
3. Espera el *Gradle Sync* (usa JDK 17, el que incluye Android Studio).
   Si Android Studio ofrece actualizar AGP/Gradle, puedes aceptar.
4. Ejecuta en un emulador **Android 14 (API 34) con Google Play** o en un teléfono físico.

## Cómo probar en el emulador

1. `…` (Extended controls) → **Location**.
2. Pestaña **Routes**: importa un GPX/KML o dibuja una ruta, elige velocidad y pulsa **Play route**.
3. En la app: **Iniciar** → verás el recorrido, distancia, tiempo y pace en vivo.

## Estructura

```
app/src/main/java/com/example/practica14/
├── MainActivity.kt        # Config OSMdroid + navegación inferior
├── MainViewModel.kt       # Room + ubicación actual (Fused)
├── data/                  # Entities, DAOs, AppDatabase (Singleton)
├── tracking/              # RunTracker (estado/pace) + TrackingService (GPS)
├── util/                  # Formatos, cálculo de pace, permisos, vector→bitmap
└── ui/                    # RunScreen, HistoryScreen, MarkersScreen, mapas
```

## Entrega (Moodle)

- [ ] Subir este proyecto a un repositorio **público** de GitHub (`git init`, commits, `git push`).
- [ ] Video corto: solicitud de permisos → mapa → entrenamiento con ruta/pace → long press (marcador) → ícono rojo.
- [ ] Enlace del repo + video en Moodle.
