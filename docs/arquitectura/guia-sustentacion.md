# Guía de estudio: la arquitectura de ExplorePuno

Explicada paso a paso, con los nombres reales de los archivos. Rutas relativas a `app/app/src/main/java/pe/edu/unap/explorepuno/`. El árbol completo, la tabla de pantallas y los diagramas están en `estructura-final.md`.

**La idea en una frase:** cada pantalla (`feature/`) tiene un ViewModel que pide datos a un repositorio (`domain/repository/`); su implementación (`data/repository/`) llama a una interfaz Retrofit (`data/remote/api/`), que habla con el backend Node.js, y este con PostgreSQL. Hilt (`di/`) arma todas esas piezas.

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
- `CatalogScreen`: solo dibuja. Recibe el estado y las acciones, y llama a funciones más pequeñas: `TypeChips` para los filtros, `CatalogPlaceCard` para cada tarjeta (en `core/designsystem/component/PlaceCard.kt`, porque también la usa Favoritos) y `LoadMoreFooter` para "cargar más".

El ViewModel guarda el estado en un `StateFlow` y nunca toca la vista. Por ejemplo, `CatalogViewModel` tiene `onQueryChange`, `onTypeSelected`, `onCategorySelected`, `clearFilters`, `retry` y `loadMore`. El estado de cada lista es un `UiState`: `Loading`, `Empty`, `Error` o `Success`. `UiStateContent` dibuja el que corresponda.

## 4. Repositorio, Hilt y Retrofit

- **Repositorio:**
  - La interfaz está en `domain/repository/CatalogRepository.kt`: `searchPlaces`, `getPlace`, `allPlaces`, `getMyBusinesses` y `sendChangeRequest`.
  - La implementación está en `data/repository/CatalogRepositoryImpl.kt`. El ViewModel solo conoce la interfaz, así en las pruebas se usa un repositorio falso (`core/testing/CatalogFakes.kt`).
- **Hilt:**
  - `di/RepositoryModule.kt` dice "cuando alguien pida `CatalogRepository`, entrega `CatalogRepositoryImpl`".
  - `di/NetworkModule.kt` crea un solo `Retrofit` con OkHttp y el `AuthInterceptor`, que agrega el token. Con ese Retrofit fabrica cada interfaz (`AuthApi`, `CategoryApi`, `CatalogApi`, `ItinerariesApi`, `CommunityApi`, `AdminApi`).
- **Retrofit:** `data/remote/api/CatalogApi.kt` declara `@GET("lugares") suspend fun getPlaces(...)`. Retrofit arma la URL `http://10.0.2.2:3000/api/v1/lugares?q=…`, la envía y convierte el JSON en `PlaceDto` (`data/remote/dto/CatalogDtos.kt`) con Gson. `apiCall { }` (`core/network/ApiError.kt`) convierte cualquier fallo en un mensaje en español; la app nunca se cierra por un error de red.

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
| 5 | `data/remote/api/CatalogApi.kt` | Retrofit hace `GET /api/v1/lugares?q=amantani&pagina=1&tamano=…` |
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
- **Alain (I4):**
  - Favoritos (`feature/favoritos`) y recomendaciones (`feature/recomendaciones`) devuelven `CatalogPlace`, y la tarjeta es la misma `CatalogPlaceCard` del catálogo.
  - La pestaña Favoritos muestra los dos: `FavoritesViewModel` y `RecommendationsViewModel`. Al quitar un favorito, la pantalla le avisa al segundo para que actualice la lista.
- **Datos guardados en el teléfono** (`data/local/`): solo la caché de categorías (Room) y el modo oscuro (DataStore). Todo lo demás vive en el servidor, por eso los favoritos siguen ahí tras reinstalar (CA-05).

## 9. Mi módulo I2 (Manuel) en detalle

Módulo 2 (atractivos) y módulo 3 (negocios), más la parte del catálogo en la administración.

**App:**

| Archivo | Qué tiene |
|---|---|
| `feature/catalogo/CatalogScreen.kt` | `CatalogRoute` (conecta el ViewModel) y `CatalogScreen` (buscador, `TypeChips` Todos/Atractivos/Negocios, categorías, contador de resultados y `LoadMoreFooter`) |
| `feature/catalogo/CatalogViewModel.kt` | `CatalogUiState`: `filter`, `categories`, `results`, `total`, `hasMore`, `isLoadingMore`, `loadMoreError`. Acciones: `onQueryChange`, `onTypeSelected`, `onCategorySelected`, `clearFilters`, `retry`, `loadMore` |
| `feature/detalle/PlaceDetailScreen.kt` + `PlaceDetailViewModel.kt` | Ficha. El ViewModel lee `lugarId` (`PLACE_ID_ARG`) del `SavedStateHandle` y llama a `load()` → `catalog.getPlace(id)` |
| `feature/negocios/MyBusinessesScreen.kt` + `MyBusinessesViewModel.kt` | El responsable ve sus negocios (`load()`), abre el formulario (`openForm`), lo valida en el teléfono y lo envía con `send()` como solicitud de cambio; no edita directo |
| `domain/model/Catalog.kt` | `CatalogPlace`, `CatalogPlaceDetail`, `CatalogFilter`, `CatalogPage`, `Business`, `ChangeRequest` |
| `domain/repository/CatalogRepository.kt` | `searchPlaces`, `getPlace`, `allPlaces`, `getMyBusinesses`, `sendChangeRequest` |
| `data/repository/CatalogRepositoryImpl.kt` | Implementación con `apiCall { }` y los mapeos de `data/mapper/CatalogMappers.kt` |
| `data/repository/CategoryRepositoryImpl.kt` | Categorías: las muestra desde Room al instante y las actualiza desde `CategoryApi` |
| `data/remote/api/CatalogApi.kt` · `data/remote/dto/CatalogDtos.kt` | Rutas `lugares` y `negocios` y la forma de su JSON |

**Backend:**

| Archivo | Rutas |
|---|---|
| `backend/src/routes/lugares.js` | `GET /lugares` (búsqueda sin tildes, filtros, paginación; solo publicados) y `GET /lugares/:id` |
| `backend/src/routes/negocios.js` | `GET /negocios/mios` y `POST /negocios/:id/solicitudes` (solo el responsable de ese negocio) |
| `backend/src/routes/admin-catalogo.js` | `/admin/lugares` (listar, crear, editar, publicar u ocultar), `/admin/lugares/:id/responsables` y `/admin/solicitudes` (aprobar o rechazar, con auditoría) |
| `backend/src/utils/lugares.js` · `utils/esquemas-catalogo.js` | Columnas y forma pública de un lugar; validación zod de sus campos |
| `backend/db/migrations/002_lugares_negocios.sql` | Tablas `lugares`, `imagenes_lugar`, `negocio_responsables`, `solicitudes_cambio` |
| `backend/db/seeds/002_lugares_negocios.js` | Datos demo: 10 atractivos reales de Puno y negocios ficticios (fuentes en `docs/datos-demo.md`) |

**Preguntas que pueden hacerte:**
- *¿Por qué el responsable no edita su negocio directamente?* Porque la guía pide moderación: envía una solicitud y el administrador la aprueba en Administración → Solicitudes. El servidor revisa en `negocio_responsables` que el negocio sea suyo.
- *¿Cómo evitas pedir al servidor en cada letra?* `CatalogViewModel.search` espera a que termines de escribir (*debounce*) y cancela la búsqueda anterior.
- *¿Qué pasa sin red?* `apiCall` devuelve un `Result` fallido con un mensaje en español; `results` pasa a `UiState.Error` y aparece "Reintentar" (`retry`).
- *¿Por qué el ViewModel no usa Retrofit?* Solo conoce la interfaz `CatalogRepository`. Así las pruebas (`CatalogViewModelTest`) usan `FakeCatalogRepository` sin servidor.
- *¿Dónde se decide que un visitante no ve borradores?* En el servidor: `filtroPublico` en `lugares.js` solo devuelve `estado = 'PUBLICADO'`.
- *¿De dónde salen las fotos de los atractivos?* De Wikimedia Commons, con licencia libre. La semilla guarda la URL, la descripción y el crédito en `imagenes_lugar`; la ficha muestra el crédito debajo de cada foto. Coil las descarga con un `User-Agent` propio (`ExplorePunoApp.kt`), porque Wikimedia rechaza con 403 el agente genérico de OkHttp. Si una foto no carga, se ve la ilustración de la categoría.
- *Una prueba que hiciste:* el responsable pidió cambiar el horario de "Restaurante La Totora (demo)"; quedó pendiente hasta que el administrador lo aprobó, y recién entonces `GET /lugares/11` devolvió el horario nuevo y la tabla `auditoria` registró `APROBAR_SOLICITUD` (ver `docs/06-pruebas/verificacion-final.md`).

## 10. Números para tener a mano (22/12/2026)

| Qué | Valor |
|---|---|
| Pruebas del backend | 56 de 56 (`npm test`) |
| Pruebas unitarias de la app | 90 de 90 (`gradlew :app:testDebugUnitTest`) |
| Pruebas instrumentadas | 3 de 3 en el emulador (`gradlew connectedDebugAndroidTest`) |
| Archivos `.kt` en `src/main` | 113 (198 antes de la reorganización) |
| Lugares demo | 15: 10 atractivos reales y 5 negocios ficticios (uno oculto para probar la moderación); 9 atractivos con foto |
| Android mínimo | 8.0 (`minSdk 26`); probado en Pixel 7 con Android 15 |
