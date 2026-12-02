# Práctica 16 – Tareas en Segundo Plano con WorkManager

App Android en **Kotlin + Jetpack Compose** que ejecuta en segundo plano una tarea garantizada: un **CoroutineWorker** que simula la sincronización de datos. La tarea está condicionada por **Constraints** de red y batería, y la interfaz muestra en tiempo real el estado del trabajo (**WorkInfo**) usando **StateFlow**.

| Dato | Valor |
|---|---|
| Package | `com.example.practica16` |
| compileSdk / targetSdk | 34 (Android 14) |
| minSdk | 26 |
| AGP / Kotlin / Gradle | 8.5.2 / 2.0.21 / 8.7 |
| WorkManager | `androidx.work:work-runtime-ktx:2.9.1` |
| JDK | 17 |

> Se usa WorkManager 2.9.1 porque la versión 2.10 exige compileSdk 35.

## Estructura

```
practica16/
├── build.gradle.kts / settings.gradle.kts / gradle.properties
├── gradle/libs.versions.toml
└── app/src/main/java/com/example/practica16/
    ├── MainActivity.kt
    ├── WorkViewModel.kt          # WorkInfo -> StateFlow, historial de estados
    ├── work/
    │   ├── SyncWorker.kt         # CoroutineWorker: setProgress, success/retry/failure
    │   ├── WorkScheduler.kt      # Constraints + OneTime/Periodic WorkRequest + enqueue
    │   └── DeviceStatus.kt       # red y batería reales del dispositivo (Flows)
    └── ui/WorkScreen.kt          # interfaz Compose
```

## Cómo funciona

### 1. Worker (`SyncWorker`)
- Extiende de `CoroutineWorker`. `doWork()` descarga 10 "paquetes", uno por segundo, y publica el porcentaje con `setProgress()`.
- Si termina bien devuelve `Result.success(outputData)` con el número de registros y la hora de fin.
- Si está activado **Simular fallo**, devuelve `Result.retry()` 2 veces (backoff lineal de 10 s) y después `Result.failure(outputData)` con un mensaje de error.
- Si una restricción deja de cumplirse mientras corre, WorkManager cancela la corrutina. El Worker lo registra en Logcat (tag `SyncWorker`) y el trabajo vuelve a **ENQUEUED**.

### 2. Constraints (`WorkScheduler.buildConstraints`)
```kotlin
Constraints.Builder()
    .setRequiredNetworkType(NetworkType.CONNECTED)   // o UNMETERED / NOT_REQUIRED
    .setRequiresBatteryNotLow(true)
    .setRequiresCharging(false)                       // opcional
    .build()
```
Las tres opciones se cambian desde la interfaz antes de encolar.

### 3. WorkRequest y encolado
- **OneTimeWorkRequest:** `OneTimeWorkRequestBuilder<SyncWorker>()` con constraints, inputData, backoff y tag, encolado con `WorkManager.getInstance(context).enqueue(request)`.
- **PeriodicWorkRequest:** `PeriodicWorkRequestBuilder<SyncWorker>(15, MINUTES)`, encolado con `enqueueUniquePeriodicWork(..., UPDATE, ...)` para no duplicarlo. 15 minutos es el intervalo mínimo que permite Android.

### 4. Monitoreo en Compose
- El ViewModel observa `getWorkInfoByIdFlow(id)` para la tarea única y `getWorkInfosForUniqueWorkFlow(name)` para la periódica, y los expone con `stateIn` como `StateFlow`.
- La pantalla los lee con `collectAsStateWithLifecycle()` y se recompone sola en cada cambio: **ENQUEUED → RUNNING (con barra de progreso) → SUCCEEDED / FAILED / CANCELLED**.
- Cuando el trabajo está en ENQUEUED se muestra el motivo. Para eso se usa `WorkInfo.stopReason`, por ejemplo "se perdió la red".
- La tarjeta **Estado del dispositivo** muestra la red y la batería reales y dice si las restricciones se cumplen.
- El **Historial** guarda cada transición de estado con su hora.

## Demostración de las restricciones (para el video)

### Red
1. Deja seleccionado **Cualquier red** y activa el modo avión. La tarjeta del dispositivo se pone en rojo.
2. Pulsa **Encolar tarea única**. El estado se queda en **ENQUEUED**.
3. Quita el modo avión. El trabajo pasa a **RUNNING**, avanza la barra y termina en **SUCCEEDED**.
4. Extra: enciende el modo avión con la tarea en **RUNNING**. Vuelve a **ENQUEUED** ("se perdió la red") y se reanuda al reconectar.

### Batería (simulada con adb, sin esperar a que se descargue)
```powershell
adb shell dumpsys battery unplug
```
```powershell
adb shell dumpsys battery set level 5
```
Con `setRequiresBatteryNotLow` activado, la tarea queda en **ENQUEUED**. Para que se ejecute, regresa el nivel a normal:
```powershell
adb shell dumpsys battery set level 80
```
Para restaurar la batería real al terminar:
```powershell
adb shell dumpsys battery reset
```
> En algunos dispositivos el aviso de batería baja tarda unos segundos en llegar a WorkManager.

### Fallo y reintentos
Activa **Simular fallo** y encola la tarea. Verás **RUNNING → ENQUEUED** (retry, intento 1) **→ RUNNING → ENQUEUED** (intento 2) **→ RUNNING → FAILED**.

### Ver la tarea desde el sistema (opcional)
```powershell
adb shell dumpsys jobscheduler | Select-String practica16
```

## Ejecutar
1. Abre la carpeta `practica16` en Android Studio y espera a que termine el *Gradle Sync*. Usa JDK 17: *Settings → Build Tools → Gradle → Gradle JDK*.
2. Ejecuta la app en un dispositivo o emulador con Android 14.
