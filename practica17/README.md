# Práctica 17 – Arquitectura MVVM y Manejo de Estados

App Android en **Kotlin + Jetpack Compose** que aplica el patrón **MVVM**. La pantalla carga un catálogo de libros desde un repositorio simulado. Su estado se modela con una **`sealed interface UiState`** de tres casos: **Loading**, **Success** y **Error**. El ViewModel expone ese estado con **`StateFlow`**, y la vista lo consume con **`collectAsStateWithLifecycle()`**.

| Dato | Valor |
|---|---|
| Package | `com.example.practica17` |
| compileSdk / targetSdk | 34 (Android 14) |
| minSdk | 26 |
| AGP / Kotlin / Gradle | 8.5.2 / 2.0.21 / 8.7 |
| Lifecycle (ViewModel, Compose) | 2.8.7 |
| Compose BOM | 2024.10.01 |
| JDK | 17 |

## Estructura (MVVM)

```
practica17/
├── build.gradle.kts / settings.gradle.kts / gradle.properties
├── gradle/libs.versions.toml
└── app/src/main/java/com/example/practica17/
    ├── MainActivity.kt
    ├── data/                         # MODEL
    │   ├── model/Libro.kt            # data class inmutable
    │   └── LibroRepository.kt        # API simulada con delay() y fallos
    └── ui/
        ├── LibrosUiState.kt          # sealed interface UiState + eventos
        ├── LibrosViewModel.kt        # VIEWMODEL: StateFlow + SharedFlow + corrutinas
        ├── LibrosScreen.kt           # VIEW: composables por estado + previews
        └── theme/Theme.kt
```

| Capa | Responsabilidad |
|---|---|
| **Model** (`data/`) | Obtener los datos. No conoce la UI: devuelve una lista o lanza una excepción. |
| **ViewModel** | Decide qué estado mostrar y contiene la lógica: cargar, reintentar, marcar favorito. Sobrevive a la rotación de pantalla. |
| **View** (`LibrosScreen`) | Dibuja el estado recibido y avisa al ViewModel de las acciones del usuario. No guarda lógica. |

## Cómo funciona

### 1. UiState con `sealed interface`
```kotlin
sealed interface LibrosUiState {
    data class Loading(val progreso: Float = 0f, val mensaje: String = "Iniciando...") : LibrosUiState
    data class Success(val libros: List<Libro>, val actualizadoEn: Long) : LibrosUiState
    data class Error(val mensaje: String) : LibrosUiState
}
```
La pantalla solo puede estar en un estado a la vez. Como la interfaz es sellada, el `when` de la UI obliga a dibujar los tres casos; si falta uno, no compila.

### 2. ViewModel con `StateFlow` encapsulado
```kotlin
private val _uiState = MutableStateFlow<LibrosUiState>(LibrosUiState.Loading())
val uiState: StateFlow<LibrosUiState> = _uiState.asStateFlow()   // solo lectura
```
- La versión mutable es **privada**. La vista recibe un `StateFlow` que no puede modificar.
- `cargarLibros()` usa `viewModelScope.launch` y actualiza el estado **paso a paso**: `Loading(0 %) → Loading(25 %) → … → Success` o `Error`.
- Si se pide una carga nueva mientras otra está en curso, la anterior se cancela (`cargaJob?.cancel()`). `CancellationException` se vuelve a lanzar para no confundirla con un error.
- `alternarFavorito()` modifica el `Success` actual con `update { it.copy(...) }` sin recargar nada.
- **SharedFlow** (`eventos`) envía mensajes de una sola vez para el Snackbar, como "Se cargaron 10 libros". No forman parte del estado, así que no se repiten al girar la pantalla.
- El ViewModel recibe su repositorio desde una `Factory` (`viewModelFactory { initializer { ... } }`).

### 3. Consumo reactivo en Compose
```kotlin
val uiState by vm.uiState.collectAsStateWithLifecycle()
```
- `collectAsStateWithLifecycle()` deja de recolectar cuando la app pasa a segundo plano y retoma al volver.
- Los eventos del `SharedFlow` se recolectan con `repeatOnLifecycle(Lifecycle.State.STARTED)`.
- `AnimatedContent` usa `contentKey = { it::class }` para hacer un fundido **solo al cambiar de tipo de estado**. Los avances de progreso dentro de `Loading` no reinician la animación, así que no hay parpadeos.
- Cada estado tiene su propia vista:
  - **Loading:** indicador circular, barra de progreso animada y el paso actual.
  - **Success:** `LazyColumn` con los libros y botón de favorito. Si la lista está vacía, muestra un aviso.
  - **Error:** icono, mensaje del error y botón **Reintentar**.
- La UI está separada en `LibrosScreen`, que tiene estado, y `LibrosContent`, que no lo tiene. Así hay `@Preview` de cada estado sin necesitar el ViewModel.

## Demostración (para el video)

Los chips de arriba eligen el resultado de la **próxima** carga:

| Escenario | Resultado |
|---|---|
| **Éxito** | Loading → Success con 10 libros |
| **Error** | Loading → Error con un mensaje y botón Reintentar |
| **Aleatorio** | 50 % éxito, 50 % error |
| **Lista vacía** | Loading → Success sin datos (aviso "No hay libros") |

Guion sugerido:
1. Abre la app: verás **Loading** con la barra avanzando y luego **Success** con la lista y un Snackbar.
2. Marca un par de libros como favoritos. El contador se actualiza sin recargar.
3. Elige **Error** y pulsa el botón ⟳ de la barra superior: **Loading → Error**.
4. Elige **Éxito** y pulsa **Reintentar**: **Loading → Success**.
5. Gira la pantalla: el estado se conserva porque vive en el ViewModel.
6. Prueba **Aleatorio** varias veces y **Lista vacía**.

La etiqueta `UiState: …` bajo los chips muestra en todo momento el estado actual.

## Ejecutar
1. Abre la carpeta `practica17` en Android Studio y espera a que termine el *Gradle Sync*. Usa JDK 17: *Settings → Build Tools → Gradle → Gradle JDK*.
2. Ejecuta la app en un dispositivo o emulador con Android 14.

Desde la terminal:
```powershell
.\gradlew.bat assembleDebug
```
