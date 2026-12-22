# Diagnóstico de la estructura de la app (antes de reorganizar)

Fecha: 22/12/2026. Revisado sobre la rama `feat/admin-app` (main + panel de administración). Es la foto **antes** de la reorganización; el resultado está en `estructura-final.md`.

## A. Estado real de la arquitectura

- La app ya sigue **MVVM con Hilt**: cada pantalla (`@Composable`) lee un `StateFlow` de su ViewModel; el ViewModel usa una interfaz de `domain/repository`; la implementación en `data/repository` llama a Retrofit (`core/network/*Api.kt`); el servidor Node/Express consulta PostgreSQL.
- En `src/main` hay 197 archivos `.kt`. **Cerca de la mitad son de la plantilla RoamReady** (una app de viajes por ciudades) con la que empezó el proyecto: ciudades, lugares locales, itinerarios guardados en Room, sincronización y ajustes de caché.
- Las funciones reales de ExplorePuno (8 módulos) usan solo 6 repositorios: `AuthRepository`, `CatalogRepository`, `CategoryRepository`, `TripRepository`, `CommunityRepository` y `AdminRepository`. Room solo guarda en caché las categorías.

## B. Navegación comparada con el patrón del docente

| Patrón del docente | ExplorePuno hoy |
|---|---|
| `MainActivity` solo pone el tema y llama a la navegación | Sí: `MainActivity.kt` (41 líneas) → `RoamReadyTheme` → `RoamReadyAppShell` |
| `rememberNavController()` | Sí, en `core/navigation/RoamReadyAppShell.kt`, una sola instancia compartida por la barra inferior y el NavHost |
| `NavHost` + `composable` | Sí, en `core/navigation/RoamReadyNavHost.kt` |
| Rutas en un archivo (`Rutas.kt`) con `@Serializable` | **No**: rutas de texto en `RoamReadyDestination.kt` (`"lugar/{placeId}"`); falta el plugin `kotlinx-serialization` |
| `toRoute<...>()` para leer el ID | **No**: el ID se lee del `SavedStateHandle` como texto |
| Pantallas divididas en funciones `@Composable` | Sí: por ejemplo `CatalogScreen.kt` tiene `CatalogRoute` (conecta el ViewModel) y `CatalogScreen`, `PlaceCard`, filtros… |

Conclusión: la estructura ya es equivalente al patrón, pero le faltan las rutas tipadas y los nombres. El visitante entra a Explorar sin iniciar sesión y el login solo se pide al guardar, reseñar o armar itinerarios.

Defecto encontrado: estando dentro de Administración o de Mis negocios, volver a tocar la pestaña Perfil no regresa a Perfil.

## C. Carpetas de `feature/` y qué hace cada una

| Carpeta | Función real | ¿En uso? | Módulo / integrante |
|---|---|---|---|
| `auth` | Login, registro, sesión de la app | Sí | M1 · Gabriel (I1) |
| `profile` | Perfil, editar nombre, cambiar clave | Sí | M1 · Gabriel |
| `catalog` | **Explorar**: lista, búsqueda y filtros de atractivos y negocios | Sí | M2/M3 · Manuel (I2) |
| `placedetail` | Ficha de un lugar | Sí | M2/M3 · Manuel |
| `business` | Mis negocios (responsable) y solicitudes de cambio | Sí | M3 · Manuel |
| `map` | Mapa, GPS, distancias | Sí | M4 · Jonathan (I3) |
| `trips` | Itinerarios reales (servidor) | Sí | M5 · Jonathan |
| `reviews` | Reseñas dentro de la ficha | Sí | M6 · Alain (I4) |
| `favorites` | Favoritos y recomendaciones | Sí | M7 · Alain |
| `admin` | Panel de administración | Sí | M8 · compartido |
| `explore` | Inicio de RoamReady (ciudades) | **No**: no está en la navegación | Plantilla |
| `itinerary` | Itinerario local de RoamReady (Room) | **No** | Plantilla |
| `saved` | Guardados locales de RoamReady | **No** | Plantilla |
| `citydetail` | Detalle de una **ciudad** | Registrado en el NavHost, pero ningún botón lleva ahí | Plantilla |
| `places` | Lugares de una ciudad | Igual que `citydetail` | Plantilla |
| `synccenter` | Caché y sincronización de la plantilla | Enlace en Perfil | Plantilla |
| `settings` | Ajustes de la plantilla | Enlace en Perfil; `MainActivity` lee el modo oscuro | Plantilla (solo vale el modo oscuro) |

## D. Duplicados verificados

- **catalog / explore / places**: el catálogo real es `catalog`. `explore` y `places` eran la versión de ciudades de la plantilla.
- **trips / itinerary**: el módulo 5 real es `trips` (API `/itinerarios`). `itinerary` es el itinerario local de la plantilla.
- **favorites / saved**: el real es `favorites` (API `/favoritos`). `saved` es local de la plantilla.
- **placedetail / citydetail**: la ficha real es `placedetail`; `citydetail` describe ciudades.
- **sync / synccenter**: sincronizan los datos demo de la plantilla (`DemoDataInitializer`, `StartupSyncCoordinator`, `TravelApiService`). ExplorePuno lee del servidor y no los necesita.

Fuera de `feature/` también son de la plantilla:
- Casos de uso `domain/usecase/{city,place,itinerary,saved,sync,settings}`.
- Repositorios `City`, `Place`, `SavedPlace`, `Itinerary`, `Sync` y `Settings`.
- Las tablas Room de ciudades, lugares, itinerarios, guardados y sincronización.
- `DemoTravelData`, `TravelApiService`, `DemoCatalogDataSource` y `NetworkMonitor`.
- Los componentes `CityCard`, `CacheStatusChip` y `SyncStatusBanner`.

`test/` y `androidTest/` tienen pruebas de esas mismas piezas. Por ejemplo, `RoamReadyDatabaseTest` y `DemoDataInitializerTest` prueban la base local de la plantilla, no pantallas de ExplorePuno.

## E. Pantalla → ViewModel → repositorio → API → backend

| Pantalla (archivo) | ViewModel | Repositorio | Retrofit | Ruta del servidor (`backend/src/routes`) |
|---|---|---|---|---|
| Login / Registro (`auth/LoginScreen.kt`, `RegisterScreen.kt`) | `LoginViewModel`, `RegisterViewModel` | `AuthRepository` | `ExplorePunoApi` | `auth.js` (`/auth/login`, `/auth/registro`) |
| Explorar (`catalog/CatalogScreen.kt`) | `CatalogViewModel` | `CatalogRepository`, `CategoryRepository` | `CatalogApi`, `ExplorePunoApi` | `lugares.js`, `categorias.js` |
| Ficha (`placedetail/PlaceDetailScreen.kt`) | `PlaceDetailViewModel` | `CatalogRepository` | `CatalogApi` | `lugares.js` (`/lugares/{id}`) |
| Reseñas en la ficha (`reviews/ReviewsSection.kt`) | `PlaceReviewsViewModel` | `CommunityRepository` | `CommunityApi` | `resenas.js` |
| Mis negocios (`business/MyBusinessesScreen.kt`) | `MyBusinessesViewModel` | `CatalogRepository` | `CatalogApi` | `negocios.js` |
| Mapa (`map/MapScreen.kt`) | `MapViewModel` | `CatalogRepository` + `LocationProvider` | `CatalogApi` | `lugares.js` |
| Itinerarios (`trips/TripsScreens.kt`) | `TripsViewModel`, `TripDetailViewModel`, `AddToTripViewModel` | `TripRepository` | `ItinerariesApi` | `itinerarios.js` |
| Favoritos (`favorites/FavoritesScreen.kt`) | `FavoritesViewModel`, `FavoriteToggleViewModel` | `CommunityRepository` | `CommunityApi` | `favoritos.js` (incluye `/recomendaciones`) |
| Perfil (`profile/ProfileScreen.kt`) | `ProfileViewModel` | `AuthRepository` | `ExplorePunoApi` | `auth.js` (`/auth/perfil`, `/auth/clave`) |
| Administración (`admin/AdminScreen.kt`) | `AdminUsersViewModel`, `AdminReviewsViewModel`, `AdminRequestsViewModel`, `AdminCatalogViewModel` | `AdminRepository` | `AdminApi` | `admin-usuarios.js`, `admin-catalogo.js`, `resenas.js` |

## F. Backend

`backend/src` ya está separado:
- `routes/`: un archivo por módulo.
- `middleware/`: sesión, roles y validación.
- `utils/`: esquemas zod y consultas comunes.
- `config/`.

Además están `backend/db/migrations/` y `backend/db/seeds/`, `tests/` (node:test) y `docs/openapi.yaml`. No hace falta reorganizarlo; tampoco se cambian las rutas REST ni las migraciones.

## G. Riesgos al reorganizar

- Borrar la plantilla cambia el esquema de Room. No hay riesgo porque `DatabaseModule` usa `fallbackToDestructiveMigration`: es solo caché y se vuelve a llenar desde el servidor.
- Mover paquetes rompe los imports de las pruebas: se mueven junto con su código y se compila después de cada paso.
- Las rutas tipadas cambian cómo los ViewModels leen el ID (`SavedStateHandle`): hay que revisar Ficha e Itinerario.
- No se tocan: el paquete raíz `pe.edu.unap.explorepuno`, el `applicationId`, las rutas `/api/v1/...` ni las tablas de PostgreSQL.
