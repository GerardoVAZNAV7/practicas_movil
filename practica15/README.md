# Práctica 15 – Notificaciones Locales y Push Notifications (FCM)

App Android en **Kotlin + Jetpack Compose** que:

- **Parte A:** registra 4 **NotificationChannel** con distinta importancia, lanza notificaciones locales con **NotificationManager** y usa un **PendingIntent** que, al tocar la notificación, abre una pantalla concreta de la app.
- **Parte B:** se conecta a **Firebase Cloud Messaging**, pide el permiso **POST_NOTIFICATIONS** (Android 13+), obtiene el **FCM Token** y lo muestra en pantalla. Recibe pushes con la app abierta o en segundo plano, lee el **Data Payload** y navega con un **Deep Link** a la pantalla que indica el mensaje.

| Dato | Valor |
|---|---|
| Package / applicationId | `com.example.practica15` |
| compileSdk / targetSdk | 34 (Android 14) |
| minSdk | 26 |
| AGP / Kotlin / Gradle | 8.5.2 / 2.0.21 / 8.7 |
| Firebase BoM | 35.2.0 (`firebase-messaging`) |
| Google Services plugin | 4.6.0 |
| JDK | 17 |

## Estructura

```
practica15/
├── build.gradle.kts              # plugins (incluye com.google.gms.google-services)
├── settings.gradle.kts
├── gradle.properties
├── gradle/libs.versions.toml     # catálogo de versiones
└── app/
    ├── google-services.json      # configuración del proyecto Firebase
    ├── build.gradle.kts
    └── src/main/
        ├── AndroidManifest.xml   # permisos, intent-filter del deep link, servicio FCM
        └── java/com/example/practica15/
            ├── Practica15App.kt                 # registra los canales al iniciar
            ├── MainActivity.kt                  # convierte los extras del push en deep link
            ├── notifications/NotificationHelper.kt  # canales, PendingIntent, notify()
            ├── fcm/MyFirebaseMessagingService.kt    # onNewToken / onMessageReceived
            ├── data/PushRepository.kt           # token y mensajes recibidos (StateFlow)
            ├── navigation/DeepLinks.kt          # rutas y payload → Uri
            ├── navigation/AppNavHost.kt         # NavHost con navDeepLink
            └── ui/screens/                      # Inicio, Detalle, Oferta, Mensajes
```

## Parte A – Notificaciones locales

| Canal | Importancia | Botón | Destino |
|---|---|---|---|
| `canal_general` | DEFAULT | General → Detalle #101 | `practica15://detalle/101` |
| `canal_urgente` | HIGH (banner) | Urgente → Oferta PROMO50 | `practica15://oferta/PROMO50?descuento=50` |
| `canal_silencioso` | LOW (sin sonido) | Silenciosa → Mensajes | `practica15://mensajes` |
| `canal_urgente` | HIGH | En 5 s → Detalle #202 | `practica15://detalle/202` |
| `canal_push` | HIGH | (lo usan los mensajes de FCM) | según el payload |

El `PendingIntent` lleva un `Intent(ACTION_VIEW, deepLink)` hacia `MainActivity` (`singleTop`, `FLAG_IMMUTABLE`). El `NavHost` tiene declarado cada `navDeepLink`, así que resuelve la URI y abre la pantalla. Esto funciona igual si la app estaba cerrada (arranque en frío) o abierta (`onNewIntent`).

El botón **"En 5 s"** sirve para la demostración: lo pulsas, sales de la app y la notificación aparece estando fuera.

## Parte B – Configuración de Firebase

1. En [Firebase Console](https://console.firebase.google.com) crea el proyecto y agrega una app **Android** con el paquete `com.example.practica15`.
2. Descarga `google-services.json` y colócalo en `app/google-services.json` (ya incluido en este repo).
3. Gradle: el plugin `com.google.gms.google-services` va en el `build.gradle.kts` raíz (`apply false`) y en `app/build.gradle.kts`. La dependencia es `platform(firebase-bom)` + `firebase-messaging`.
4. Revisa que **Firebase Cloud Messaging API (V1)** esté habilitada en *Configuración del proyecto → Cloud Messaging*.
5. Usa un emulador con imagen **Google Play** o un dispositivo físico. Sin Google Play Services no hay token.

> Nota: la versión 35.x del BoM trae `firebase-analytics` compilado con Kotlin 2.4, y Kotlin 2.0.21 no puede leerlo. Por eso el proyecto solo usa `firebase-messaging`, que es lo que pide la práctica.

### Permiso y token
- Al abrir la app, en Android 13+ se pide `POST_NOTIFICATIONS` con `rememberLauncherForActivityResult(RequestPermission())`. En la tarjeta superior se ve el estado del permiso y hay botones para **Solicitar** o abrir **Ajustes**.
- El token se obtiene con `FirebaseMessaging.getInstance().token`. Se muestra en pantalla (puedes seleccionarlo o usar el botón **Copiar**) y se imprime en Logcat con el tag `FCM_TOKEN`.

## Enviar un push desde Firebase Console

1. *Firebase Console → Messaging → Nueva campaña → Notificaciones*.
2. Escribe el **título** y el **texto**.
3. **Enviar mensaje de prueba**, pega el token que aparece en la app y pulsa **Probar**.
4. Para el Deep Link, en *Opciones adicionales → Datos personalizados* agrega pares clave/valor:

| Ejemplo | Claves del Data Payload | Pantalla que abre |
|---|---|---|
| Detalle | `screen` = `detalle`, `id` = `42` | Pedido #42 |
| Oferta | `screen` = `oferta`, `codigo` = `VERANO25`, `descuento` = `25` | 25% OFF – VERANO25 |
| Mensajes | `screen` = `mensajes` | Bandeja de mensajes |
| URI directa | `deeplink` = `practica15://detalle/7` | Pedido #7 |

> El mensaje de prueba solo se envía a dispositivos donde la app ya se abrió al menos una vez. Si no llega, revisa que el permiso esté concedido.

### Cómo se procesa cada caso

| Estado de la app | Tipo de mensaje | Qué ocurre |
|---|---|---|
| **Primer plano** | notification + data (Console) | Se llama a `onMessageReceived`. La app guarda el payload, crea su propia notificación en `canal_push` y le asigna un PendingIntent con el deep link. |
| **Segundo plano / cerrada** | notification + data (Console) | El sistema muestra la notificación. Al tocarla, `MainActivity` recibe los datos como *extras*; `resolveDeepLink()` los convierte en `practica15://...` y el NavHost navega solo. |
| Cualquiera | solo data (API HTTP v1) | Siempre se llama a `onMessageReceived` y se procesa igual que en primer plano. |

Todos los mensajes quedan en la pantalla **Mensajes**, con su origen y el Data Payload completo.

## Probar los deep links por adb (opcional)

```powershell
adb shell am start -a android.intent.action.VIEW -d "practica15://detalle/55"
```
```powershell
adb shell am start -a android.intent.action.VIEW -d "'practica15://oferta/TEST30?descuento=30'"
```

## Ejecutar

1. Abre la carpeta `practica15` en Android Studio y espera a que termine el *Gradle Sync*.
2. Ejecuta la app en un dispositivo o emulador con Android 14 y Google Play.
3. Acepta el permiso de notificaciones.

## Evidencia (video/GIF)

El video o GIF debe mostrar:
1. Una notificación local y que al tocarla se abre la pantalla Detalle/Oferta.
2. Un push enviado desde Firebase Console usando el token.
3. Con la app en segundo plano, un push con `screen=oferta` que al tocarse abre directamente la pantalla Oferta.
