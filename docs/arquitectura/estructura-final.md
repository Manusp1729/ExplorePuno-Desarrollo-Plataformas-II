# Estructura final de la app (después de reorganizar)

Fecha: 22/12/2026. Rama `refactor/organizacion-es`. La foto de antes está en `diagnostico-estructura.md`.

**Resumen:**
- Se quitó la plantilla RoamReady que ExplorePuno no usaba: de 197 a 95 archivos `.kt` en `src/main`.
- Las pantallas quedaron en carpetas con nombre en español.
- La navegación sigue el patrón del curso: `MainActivity → AppNav → NavHost → pantallas`, con rutas `@Serializable` en `Rutas.kt`.

**No cambió:**
- El paquete `pe.edu.unap.explorepuno`.
- El `applicationId`.
- Las rutas REST `/api/v1/...`.
- Las tablas y migraciones de PostgreSQL.

## Árbol de `app/src/main/java/pe/edu/unap/explorepuno/`

```text
MainActivity.kt          Entrada: aplica el tema y llama a AppNav
ExplorePunoApp.kt        Arranca Hilt (@HiltAndroidApp)
│
├── core/                Piezas técnicas que usan todos los módulos
│   ├── navegacion/      Rutas.kt (destinos), AppNav.kt (NavController + NavHost), BarraNavegacion.kt
│   ├── network/         Retrofit: AuthInterceptor, ApiError (apiCall), y una interfaz *Api por módulo
│   ├── session/         Token cifrado con Keystore (SessionManager, SessionStorage, TokenCipher)
│   ├── database/        Room: solo la caché de categorías (ExplorePunoDatabase, CategoryDao)
│   ├── datastore/       Preferencias locales: el modo oscuro (PreferencesDataSource)
│   ├── location/        GPS del teléfono (LocationProvider)
│   ├── designsystem/    Tema (colores, letras) y componentes comunes (estados de carga/vacío/error)
│   ├── ui/              UiState: Loading, Empty, Error, Success
│   └── common/          Dispatchers de corrutinas y reloj
│
├── di/                  Módulos Hilt: cómo crear Retrofit, Room, DataStore y qué implementación usa cada repositorio
│
├── domain/              Qué es cada cosa, sin Android ni Retrofit
│   ├── model/           CatalogPlace, Trip, Review, User, Admin…
│   └── repository/      Interfaces: AuthRepository, CatalogRepository, TripRepository…
│
├── data/                Cómo se consiguen los datos
│   ├── repository/      Implementaciones (*RepositoryImpl): llaman a la API y convierten la respuesta
│   ├── mapper/          DTO del servidor → modelo de domain
│   └── auth|catalog|category/remote/   DTO (forma exacta del JSON)
│
└── feature/             Pantallas (View) y sus ViewModel, una carpeta por funcionalidad
    ├── autenticacion/   Login, Registro, sesión de la app          M1 · Gabriel (I1)
    ├── perfil/          Perfil, nombre, clave, modo oscuro          M1 · Gabriel
    ├── catalogo/        Explorar: búsqueda y filtros                M2/M3 · Manuel (I2)
    ├── detalle/         Ficha de un atractivo o negocio             M2/M3 · Manuel
    ├── negocios/        Mis negocios del responsable                M3 · Manuel
    ├── mapa/            Mapa, GPS y distancias                      M4 · Jonathan (I3)
    ├── itinerarios/     Agenda, itinerario y paradas                M5 · Jonathan
    ├── resenas/         Reseñas y calificación en la ficha          M6 · Alain (I4)
    ├── favoritos/       Favoritos y recomendaciones                 M7 · Alain
    └── administracion/  Usuarios, moderación, solicitudes, catálogo M8 · compartido
```

`core/`, `data/`, `domain/` y `di/` conservan sus nombres en inglés porque son los nombres estándar de Android (así aparecen en la documentación oficial y en el informe Waya). Traducirlos no aclara nada y cambiaría cerca de 90 archivos.

No existe carpeta `usecase`: los ViewModels llaman directo a los repositorios. Los casos de uso que había eran de la plantilla y no tenían uso.

## MVVM en una línea por capa

| Capa | Carpeta | Qué hace | Ejemplo real |
|---|---|---|---|
| View | `feature/*/…Screen.kt` | Dibuja con `@Composable` y avisa las acciones | `CatalogScreen` |
| ViewModel | `feature/*/…ViewModel.kt` | Guarda el estado (`StateFlow`) y decide qué pedir | `CatalogViewModel` |
| Model (contrato) | `domain/` | Modelos y la interfaz del repositorio | `CatalogRepository`, `CatalogPlace` |
| Model (datos) | `data/` | Implementación que habla con la API | `CatalogRepositoryImpl` |
| Red | `core/network/` | Interfaz Retrofit | `CatalogApi` |
| Inyección | `di/` | Une interfaz con implementación | `RepositoryModule`, `NetworkModule` |

## Pantalla → ViewModel → repositorio → API → backend

| Pantalla | Archivo | ViewModel | Repositorio | Retrofit | Backend (`backend/src/routes`) |
|---|---|---|---|---|---|
| Iniciar sesión / Registro | `autenticacion/LoginScreen.kt`, `RegisterScreen.kt` | `LoginViewModel`, `RegisterViewModel` | `AuthRepository` | `ExplorePunoApi` | `auth.js` |
| Explorar | `catalogo/CatalogScreen.kt` | `CatalogViewModel` | `CatalogRepository`, `CategoryRepository` | `CatalogApi`, `ExplorePunoApi` | `lugares.js`, `categorias.js` |
| Ficha | `detalle/PlaceDetailScreen.kt` | `PlaceDetailViewModel` | `CatalogRepository` | `CatalogApi` | `lugares.js` |
| Reseñas (dentro de la ficha) | `resenas/ReviewsSection.kt` | `PlaceReviewsViewModel` | `CommunityRepository` | `CommunityApi` | `resenas.js` |
| Mis negocios | `negocios/MyBusinessesScreen.kt` | `MyBusinessesViewModel` | `CatalogRepository` | `CatalogApi` | `negocios.js` |
| Mapa | `mapa/MapScreen.kt` | `MapViewModel` | `CatalogRepository` + `LocationProvider` | `CatalogApi` | `lugares.js` |
| Itinerarios | `itinerarios/TripsScreens.kt` | `TripsViewModel`, `TripDetailViewModel`, `AddToTripViewModel` | `TripRepository` | `ItinerariesApi` | `itinerarios.js` |
| Favoritos | `favoritos/FavoritesScreen.kt` | `FavoritesViewModel`, `FavoriteToggleViewModel` | `CommunityRepository` | `CommunityApi` | `favoritos.js` (y `/recomendaciones`) |
| Perfil | `perfil/ProfileScreen.kt` | `ProfileViewModel`, `AppThemeViewModel` | `AuthRepository`, `SettingsRepository` | `ExplorePunoApi` / DataStore | `auth.js` |
| Administración | `administracion/AdminScreen.kt` | `AdminUsersViewModel`, `AdminReviewsViewModel`, `AdminRequestsViewModel`, `AdminCatalogViewModel` | `AdminRepository` | `AdminApi` | `admin-usuarios.js`, `admin-catalogo.js`, `resenas.js` |

## Módulo 8 (administración): qué hay y cómo se demuestra

| Operación | Quién | En la app | En Swagger (`/docs`) |
|---|---|---|---|
| Usuarios: rol, activar, clave temporal | Gabriel | Administración → Usuarios | Sí |
| Categorías | Gabriel / Manuel | Administración → Catálogo | Sí |
| Publicar u ocultar lugares | Manuel | Administración → Catálogo | Sí |
| Aprobar o rechazar solicitudes | Manuel | Administración → Solicitudes | Sí |
| Moderar reseñas | Alain | Administración → Reseñas | Sí |
| Crear o editar la ficha completa de un lugar | Manuel | **No** (solo publicar/ocultar) | Sí: `POST`/`PATCH /admin/lugares` |

La evidencia en la app está en `docs/06-pruebas/ca01-ca02-ca08-catalogo.md` (11 capturas).

## Pruebas

- `app/src/test/`: pruebas unitarias. Hay 88 y corren en la PC sin emulador (`gradlew testDebugUnitTest`). Siguen la misma organización: `feature/catalogo/CatalogViewModelTest.kt`, `data/repository/…`, y los dobles de prueba en `core/testing/`.
- `app/src/androidTest/`: solo queda `ExampleInstrumentedTest`. Las pruebas instrumentadas que había eran de pantallas de la plantilla.
- `backend/tests/`: 56 pruebas de la API con PostgreSQL (`npm test`).

## Cómo verificar que todo sigue funcionando

1. `cd backend && npm test`: todas pasan.
2. `cd app && gradlew clean testDebugUnitTest assembleDebug`: el build termina bien y las pruebas pasan.
3. En el emulador, con el backend encendido:
   - abrir sin sesión → aparece Iniciar sesión → "Seguir como visitante" → Explorar;
   - tocar un lugar → ficha → "‹" vuelve;
   - pasar por las 5 pestañas;
   - entrar como admin → Perfil → Administración → tocar Perfil (vuelve a Perfil);
   - cerrar sesión → Iniciar sesión.
