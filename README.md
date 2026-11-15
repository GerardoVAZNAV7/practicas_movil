# Prácticas de Desarrollo Móvil Nativo

Repositorio para las prácticas y proyectos de la materia de Desarrollo Móvil Nativo, enfocado en el ecosistema de Android utilizando Android Studio (Kotlin + Jetpack Compose).

## Requisitos del Entorno

Para ejecutar y probar las prácticas de este repositorio, asegúrate de contar con lo siguiente:

* IDE: [Android Studio](https://developer.android.com/studio) (Koala o superior recomendado).
* SDK Target / Versión de Android: Android 14 (API nivel 34).
* Lenguaje: Kotlin (Jetpack Compose).
* JDK 17 (incluido en Android Studio).
* Dispositivo: Emulador con Android 14 o dispositivo físico con depuración USB habilitada.

## Estructura del Repositorio

Cada práctica tiene su propio directorio y su propio README con instrucciones específicas.

| Carpeta | Practica | Qué cubre |
|---------|----------|-----------|
| HolaMundo_Interactivo/ | Practica 01 – Hola Mundo interactivo | Dos pantallas, navegación y paso de parámetros con Compose. |
| CalculadoraBasica/ | Practica 02 – Calculadora Básica | UI con controles básicos y lógica de cálculo. |
| practica03/ | Practica 03 – Intents y Navegación | Intents explícitos e implícitos, paso de datos entre pantallas. |
| practica04/ | Practica 04 – Controles Avanzados | Switch, RadioButton, Checkbox, Spinner y DatePicker personalizados. |
| practica05/ | Practica 05 – SharedPreferences | Persistencia simple clave-valor (nombre, notificaciones, tema oscuro). |
| practica06/ | Practica 06 – Listas con RecyclerView | Listas con LazyColumn/RecyclerView y acciones por ítem. |
| practica07/ | Practica 07 – Menú, Toolbars y Material Design | Scaffold, TopAppBar, DropdownMenu y FloatingActionButton. |
| practica08/ | Practica 08 – SQLite / Room | Base de datos local con Room (insertar, listar reactivo, eliminar). |
| practica09/ | Practica 09 – Galería de Imágenes | LazyVerticalGrid, carga asíncrona con Coil y diálogo de ampliación. |
| practica10/ | Practica 10 – Uso de Cámara | Cámara con ActivityResultContracts, permiso en tiempo de ejecución. |
| Practica11/ | Practica 11 – Archivos y SDCard | File I/O, Storage Access Framework y reproductor MP3 con MediaPlayer. |
| Practica12/ | Practica 12 – API REST (Fórmula 1) | Retrofit, Gson, Navigation Compose, Corrutinas y MVVM. |
| practica13/ | Practica 13 – Sensores (Acelerómetro) | SensorManager, detección de sacudida y DisposableEffect. |
| RunningTracker/ | Practica 14 – GPS y Mapas | FusedLocation, OSMdroid, Room, servicio en primer plano y pace. |
| RegistroEstudiantes/ | Mini Proyecto Integrador | Formulario, navegación y SharedPreferences (prácticas 1 a 5). |
| miniproyecto02/ | Mini Proyecto 02 – Tareas | Room, ViewModel, filtrado y ordenado de tareas. |

## Cómo Empezar

1. Clona este repositorio en tu máquina local:
   ```bash
   git clone https://github.com/GerardoVAZNAV7/practicas_movil.git
   ```
2. Abre Android Studio.
3. Selecciona Open (Abrir) y busca la carpeta de la práctica que deseas ejecutar.
4. Espera a que Gradle sincronice las dependencias y ejecuta en emulador o dispositivo.

## Cómo copiar una práctica individual

Si quieres llevar una práctica a otro proyecto o usarla como base para tu propio trabajo, cópiala como una carpeta normal.

### Desde la terminal (Linux / macOS / Git Bash)
```bash
cd practicas_movil
cp -r practica13 ../mi_proyecto
```

### Desde PowerShell (Windows)
```powershell
Copy-Item -Recurse practica13 ../mi_proyecto
```

### Desde el Explorador de Windows
1. Entra al repositorio clonado.
2. Copia la carpeta de la práctica (por ejemplo practica13).
3. Péguela donde quieras crear tu proyecto.
4. Abra esa carpeta con Android Studio (File > Open).

> Advertencia: Algunas prácticas necesitan ajustes al copiarlas. Revisa el README de cada una:
> * RunningTracker requiere una API key de CARTO en local.properties.
> * Practica11 puede requerir configurar la tarjeta SD del emulador.
> * Las que usan cámara, ubicación o archivos necesitan permisos en el emulador/dispositivo.

## Lista de verificación por práctica

Cada carpeta incluye su propio README con:
* Qué hace y qué tecnologías usa.
* Requisitos específicos.
* Cómo abrirla y ejecutarla.
* Estructura del proyecto.

---

Proyecto académico de Gerardo — Ingeniería en Software, FIM/UAS.
Puedes usar, modificar y replicar libremente el contenido como base para tus propias prácticas.
