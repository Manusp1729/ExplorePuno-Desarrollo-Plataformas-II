# Guía para explicar la arquitectura en la sustentación

Explicada paso a paso, con los nombres reales de los archivos. Rutas relativas a `app/app/src/main/java/pe/edu/unap/explorepuno/`.

## 1. ¿Cómo empieza la app?

1. Android crea `ExplorePunoApp` (marcada con `@HiltAndroidApp`). Con eso Hilt queda listo para fabricar los objetos que piden las pantallas.
2. Se abre `MainActivity`. Solo hace dos cosas:
   - aplica el tema `ExplorePunoTheme`, con el modo oscuro que lee `AppThemeViewModel`;
   - llama a `AppNav(sesion)`, con la sesión guardada que lee `AppSessionViewModel`.
3. No dibuja pantallas ni llama al servidor.

## 2. Navegación: Rutas, NavController y NavHost (`core/navegacion/`)

| Pieza | Archivo | Qué hace |
|---|---|---|
| Rutas | `Rutas.kt` | La lista de destinos. `@Serializable data object Explorar` es una pantalla sin datos. `@Serializable data class DetalleLugar(val lugarId: Int)` lleva el ID del lugar. |
| NavController | `AppNav.kt` (`rememberNavController()`) | Cambia de pantalla: `navController.navigate(DetalleLugar(lugarId))`, `popBackStack()`. |
| NavHost | `AppNav.kt` | Muestra la pantalla de la ruta actual. Cada `composable<DetalleLugar> { PlaceDetailRoute(...) }` dice qué dibujar. |
| Barras | `BarraNavegacion.kt` | La barra inferior con 5 pestañas y la barra superior con el título y el botón "‹". |

¿Por qué `@Serializable`? Navigation convierte la ruta en texto para guardarla, y el compilador revisa los tipos. Si alguien escribe `DetalleLugar("abc")`, no compila.

**Cómo llega el ID a la ficha:**
1. En Explorar se toca una tarjeta y `CatalogRoute(onOpenPlace = { lugarId -> navController.navigate(DetalleLugar(lugarId)) })` navega con el ID.
2. Navigation guarda `lugarId` en el `SavedStateHandle` de esa pantalla.
3. `PlaceDetailViewModel` lo lee con `savedStateHandle.get<Int>(PLACE_ID_ARG)` (`PLACE_ID_ARG = "lugarId"`) y pide la ficha al servidor.

Se pasa solo el número, no el objeto completo.

**Visitante:** el inicio es `Explorar`. Si al abrir no hay sesión, `AppNav` muestra Iniciar sesión encima con "Seguir como visitante". Las acciones que necesitan cuenta (guardar, reseñar, itinerarios) llevan a `IniciarSesion`.

## 3. Pantallas y ViewModel (estilo del curso)

Cada pantalla tiene dos funciones `@Composable`:
- `CatalogRoute`: conecta. Pide el ViewModel con `hiltViewModel()`, lee `uiState` con `collectAsStateWithLifecycle()` y pasa las acciones (`viewModel::onQueryChange`…).
- `CatalogScreen`: solo dibuja. Recibe el estado y las acciones, y llama a funciones más pequeñas: `TypeChips` para los filtros, `CatalogPlaceCard` para cada tarjeta y `LoadMoreFooter` para "cargar más".

El ViewModel guarda el estado en un `StateFlow` y nunca toca la vista. Por ejemplo, `CatalogViewModel` tiene `onQueryChange`, `onTypeSelected`, `onCategorySelected`, `clearFilters`, `retry` y `loadMore`. El estado de cada lista es un `UiState`: `Loading`, `Empty`, `Error` o `Success`. `UiStateContent` dibuja el que corresponda.

## 4. Repositorio, Hilt y Retrofit

- **Repositorio:**
  - La interfaz está en `domain/repository/CatalogRepository.kt`: `searchPlaces`, `getPlace`, `allPlaces`, `getMyBusinesses` y `sendChangeRequest`.
  - La implementación está en `data/repository/CatalogRepositoryImpl.kt`. El ViewModel solo conoce la interfaz, así en las pruebas se usa un repositorio falso (`core/testing/CatalogFakes.kt`).
- **Hilt:**
  - `di/RepositoryModule.kt` dice "cuando alguien pida `CatalogRepository`, entrega `CatalogRepositoryImpl`".
  - `di/NetworkModule.kt` crea un solo `Retrofit` con OkHttp y el `AuthInterceptor`, que agrega el token. Con ese Retrofit fabrica cada interfaz (`CatalogApi`, `ItinerariesApi`, `CommunityApi`, `AdminApi`…).
- **Retrofit:** `core/network/CatalogApi.kt` declara `@GET("lugares") suspend fun getPlaces(...)`. Retrofit arma la URL `http://10.0.2.2:3000/api/v1/lugares?q=…`, la envía y convierte el JSON en `PlaceDto` con Gson. `apiCall { }` (`core/network/ApiError.kt`) convierte cualquier fallo en un mensaje en español; la app nunca se cierra por un error de red.

## 5. Node.js y PostgreSQL

- `backend/src/app.js` monta cada módulo, por ejemplo `api.use('/lugares', crearRutaLugares(dependencias))`.
- `backend/src/routes/lugares.js` atiende `router.get('/')`:
  1. valida los filtros con zod (`validar(esquemaBusqueda, 'query')`);
  2. arma el `WHERE` público (solo lugares publicados) con `filtroPublico`;
  3. consulta `SELECT … FROM lugares l JOIN categorias c …` con `db.query`;
  4. responde `{ datos, pagina, tamano, total }`.
- `backend/src/config/db.js` crea el `Pool` de `pg` que se conecta a PostgreSQL.
- Las tablas se crean con `backend/db/migrations/` y los datos demo con `backend/db/seeds/`.

## 6. ¿Quién decide los permisos?

**El servidor.**
- `backend/src/middleware/sesion.js` revisa el token (`autenticar`) y el rol (`exigirRol('ADMIN')`) en cada ruta protegida. Sin token responde 401; con el rol equivocado, 403.
- La app solo oculta botones; por ejemplo, "Administración" aparece en Perfil solo con rol ADMIN.
- Aunque alguien llame a la API sin la app, el servidor lo bloquea. Así se prueba en CA-07 y CA-08.

## 7. Recorrido completo del módulo I2 (Manuel)

Buscar "amantani" en Explorar:

| Paso | Archivo | Qué pasa |
|---|---|---|
| 1 | `feature/catalogo/CatalogScreen.kt` | El buscador llama a `onQueryChange("amantani")` |
| 2 | `feature/catalogo/CatalogViewModel.kt` | `onQueryChange` guarda el texto y llama a `search(...)`, que espera a que termines de escribir (*debounce*) y pone `results = UiState.Loading` |
| 3 | `domain/repository/CatalogRepository.kt` | El ViewModel llama a `catalog.searchPlaces(filter, page = 1)` |
| 4 | `data/repository/CatalogRepositoryImpl.kt` | `searchPlaces` llama a `api.getPlaces(query, type, category, page, size)` dentro de `apiCall { }` y convierte la respuesta con `toDomain()` (`data/mapper/CatalogMappers.kt`) |
| 5 | `core/network/CatalogApi.kt` | Retrofit hace `GET /api/v1/lugares?q=amantani&pagina=1&tamano=…` |
| 6 | `backend/src/routes/lugares.js` | Valida, arma el filtro público y consulta PostgreSQL |
| 7 | PostgreSQL | Tablas `lugares` y `categorias` |
| 8 | De vuelta en `CatalogViewModel` | `results = UiState.Success(page.places)`, o `Empty` / `Error` |
| 9 | `CatalogScreen.kt` | Se redibuja y muestra la tarjeta de "Isla Amantaní" |
| 10 | `core/navegacion/AppNav.kt` | Al tocarla, `navigate(DetalleLugar(lugarId))` abre `feature/detalle/` |

## 8. Cómo se conectan los módulos de los cuatro

- **Gabriel (I1):**
  - La sesión: `AuthRepository`, `SessionManager` y `AuthInterceptor`.
  - Los demás módulos la usan para saber si hay usuario (`AuthRepository.session`) y para enviar el token.
- **Manuel (I2):**
  - `CatalogPlace` es el modelo que comparten el mapa, los favoritos y los itinerarios.
  - La ficha (`feature/detalle`) es el punto de encuentro:
    - muestra las reseñas de Alain (`ReviewsSection`);
    - el botón de favorito (`FavoriteToggleViewModel`);
    - "Agregar a itinerario" de Jonathan (`AddToTripViewModel`).
- **Jonathan (I3):**
  - El mapa usa `CatalogRepository.allPlaces()` y `LocationProvider`.
  - Los itinerarios guardan IDs de lugares del catálogo.
- **Alain (I4):** los favoritos y las recomendaciones devuelven `CatalogPlace`, y la tarjeta es la misma `CatalogPlaceCard` del catálogo.
