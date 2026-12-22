# Estructura final de ExplorePuno

Fecha: 22/12/2026. Integrada en `main` con el PR #13 y actualizada con la rama `cierre/requisitos` (sección 9). Cómo estaba antes: `diagnostico-estructura.md`. Cómo explicarlo en la sustentación: `guia-sustentacion.md`.

**Resumen:**
- Se quitó la plantilla RoamReady que ExplorePuno no usaba: de 198 a 113 archivos `.kt` en `src/main`, ahora más pequeños y con una sola responsabilidad.
- Cada módulo de la guía del proyecto tiene su carpeta en `feature/`, con nombre en español.
- Las capas MVVM están separadas: `feature` (View + ViewModel), `domain` (modelos e interfaces), `data` (API, base local, mapeo e implementaciones).
- La navegación sigue el patrón del curso: `MainActivity → AppNav → NavHost → pantallas`, con rutas `@Serializable` en `Rutas.kt`.

**No cambió:** el paquete `pe.edu.unap.explorepuno`, el `applicationId`, las rutas REST `/api/v1/...`, las tablas y migraciones de PostgreSQL ni las dependencias.

## 1. Árbol de `app/app/src/main/java/pe/edu/unap/explorepuno/`

```text
MainActivity.kt              Entrada: aplica el tema y llama a AppNav
ExplorePunoApp.kt            Arranca Hilt (@HiltAndroidApp)
│
├── core/                    Piezas técnicas que comparten todos los módulos
│   ├── navegacion/          Rutas.kt · AppNav.kt · BarraNavegacion.kt
│   ├── network/             ApiError.kt (apiCall, ApiException) · AuthInterceptor.kt (agrega el token)
│   ├── session/             SessionManager · SessionStorage · TokenCipher (token cifrado con Keystore)
│   ├── location/            LocationProvider (GPS, solo con permiso)
│   ├── designsystem/
│   │   ├── theme/           Color · Theme (ExplorePunoTheme) · Type
│   │   ├── component/       ContentStates · UiStateContent · SearchTextField · FormFields · FormErrorBanner · PlaceCard
│   │   └── travel/          Letra, formas, íconos por categoría y fotos del mapa y los itinerarios (I3)
│   ├── ui/                  UiState: Loading, Empty, Error, Success
│   └── common/              Dispatchers de corrutinas y reloj
│
├── di/                      Módulos Hilt: NetworkModule · RepositoryModule · DatabaseModule · DataStoreModule
│                            SessionModule · LocationModule · DispatcherModule
│
├── domain/                  Qué es cada cosa (sin Android ni Retrofit)
│   ├── model/               User · Catalog · Category · Trip · Community · Admin · Geo · AppSettings
│   └── repository/          Interfaces: AuthRepository · CatalogRepository · CategoryRepository · TripRepository
│                            CommunityRepository · AdminRepository · SettingsRepository
│
├── data/                    De dónde salen los datos
│   ├── remote/
│   │   ├── api/             Una interfaz Retrofit por módulo: AuthApi · CategoryApi · CatalogApi
│   │   │                    ItinerariesApi · CommunityApi · AdminApi
│   │   └── dto/             Forma exacta del JSON: AuthDtos · CategoryDtos · CatalogDtos
│   │                        ItinerariesDtos · CommunityDtos · AdminDtos
│   ├── local/               ExplorePunoDatabase (Room) · dao/CategoryDao · entity/CategoryEntity
│   │                        PreferencesDataSource (DataStore: modo oscuro)
│   ├── mapper/              DTO → modelo de domain: AuthMappers · CatalogMappers · CategoryMappers
│   └── repository/          Implementaciones *RepositoryImpl (usan api + mapper, y local cuando hay caché)
│
└── feature/                 Una carpeta por módulo: pantallas (View) y sus ViewModel
    ├── autenticacion/       Login, Registro y la sesión de la app          M1 · Gabriel (I1)
    ├── perfil/              Perfil, nombre, clave, modo oscuro              M1 · Gabriel
    ├── catalogo/            Explorar: búsqueda, filtros y paginación        M2 · Manuel (I2)
    ├── detalle/             Ficha de un atractivo o negocio                 M2/M3 · Manuel
    ├── negocios/            Mis negocios del responsable                    M3 · Manuel
    ├── mapa/                Mapa, GPS y distancias                          M4 · Jonathan (I3)
    ├── itinerarios/         Agenda, detalle con paradas, "Agregar a…"       M5 · Jonathan
    ├── resenas/             Calificación y comentarios en la ficha          M6 · Alain (I4)
    ├── favoritos/           Favoritos y la estrella de la ficha             M7 · Alain
    ├── recomendaciones/     Recomendaciones con reglas a la vista           M7 · Alain
    └── administracion/      Usuarios, reseñas, solicitudes y catálogo       M8 · compartido
```

Pruebas (`app/app/src/test/java/pe/edu/unap/explorepuno/`) con la misma organización: `feature/<módulo>/…ViewModelTest.kt`, `data/repository/…ImplTest.kt`, `data/local/PreferencesDataSourceTest.kt`, `core/session/SessionManagerTest.kt` y los dobles de prueba en `core/testing/`.

### Regla de nombres

- **Carpetas de módulo y rutas de navegación en español** (`catalogo`, `DetalleLugar`): son el lenguaje del negocio y de la guía.
- **Capas en inglés** (`core`, `data`, `domain`, `di`, `remote`, `local`): son los nombres estándar de Android que aparecen en la documentación oficial.
- **Clases y funciones en inglés** (`CatalogViewModel`, `searchPlaces`): siguen las convenciones de Kotlin y no se tradujeron para no cambiar más de 100 archivos y las pruebas.
- **Un archivo por responsabilidad**: una pantalla, un ViewModel, una pestaña o un diálogo. El archivo se llama como la declaración principal.

## 2. Qué hace cada carpeta

| Carpeta | Función | Puede usar | No debe usar |
|---|---|---|---|
| `feature/<módulo>/` | `…Screen.kt` dibuja; `…ViewModel.kt` guarda el estado y decide qué pedir | `domain`, `core` | `data` (las APIs, los DTO) |
| `domain/model/` | Modelos con los que trabaja la app (`CatalogPlace`, `Trip`, `Review`…) | nada | Android, Retrofit |
| `domain/repository/` | Contratos: qué datos se pueden pedir | `domain/model` | Implementaciones |
| `data/remote/api/` | Rutas del backend como funciones Kotlin (`@GET("lugares")`) | `data/remote/dto` | ViewModels |
| `data/remote/dto/` | El JSON tal como llega (`@SerializedName("datos")`) | Gson | — |
| `data/local/` | Lo que se guarda en el teléfono: caché de categorías (Room) y modo oscuro (DataStore) | Room, DataStore | — |
| `data/mapper/` | Convierte DTO en modelos de `domain` y descarta datos inválidos | `dto`, `domain` | — |
| `data/repository/` | Implementa cada contrato: llama a la API con `apiCall { }` y mapea | `remote`, `local`, `mapper` | Compose |
| `di/` | Le dice a Hilt cómo crear Retrofit, Room y DataStore, y qué implementación entrega cada interfaz | todo | — |
| `core/navegacion/` | Destinos, `NavController`, `NavHost` y barras | `feature` (las rutas de cada pantalla) | — |
| `core/network/` | Infraestructura de red: errores en español y token en cada petición | OkHttp | — |
| `core/session/` | Guarda el token cifrado y expone la sesión actual | Keystore | — |
| `core/designsystem/` | Tema y piezas visuales que usan varios módulos | Compose | — |

No existe carpeta `usecase`: los ViewModels llaman directo a los repositorios. Los casos de uso que había eran de la plantilla y no tenían uso; agregar unos vacíos solo sumaría archivos.

## 3. Cada pantalla con su ViewModel

| Pantalla (ruta) | Archivo | ViewModel | Repositorio | Retrofit | Backend (`backend/src/routes`) |
|---|---|---|---|---|---|
| Iniciar sesión (`IniciarSesion`) | `autenticacion/LoginScreen.kt` | `LoginViewModel` | `AuthRepository` | `AuthApi` | `auth.js` |
| Registro (`Registro`) | `autenticacion/RegisterScreen.kt` | `RegisterViewModel` | `AuthRepository` | `AuthApi` | `auth.js` |
| Sesión de toda la app | `MainActivity.kt` | `AppSessionViewModel` | `AuthRepository` | `AuthApi` | `auth.js` |
| Explorar (`Explorar`) | `catalogo/CatalogScreen.kt` | `CatalogViewModel` | `CatalogRepository`, `CategoryRepository` | `CatalogApi`, `CategoryApi` | `lugares.js`, `categorias.js` |
| Ficha (`DetalleLugar`) | `detalle/PlaceDetailScreen.kt` | `PlaceDetailViewModel` | `CatalogRepository` | `CatalogApi` | `lugares.js` |
| ↳ Reseñas en la ficha | `resenas/ReviewsSection.kt` | `PlaceReviewsViewModel` | `CommunityRepository` | `CommunityApi` | `resenas.js` |
| ↳ Estrella de favorito | `detalle/PlaceDetailScreen.kt` | `FavoriteToggleViewModel` | `CommunityRepository` | `CommunityApi` | `favoritos.js` |
| ↳ Agregar a itinerario | `itinerarios/AddToTripSheet.kt` | `AddToTripViewModel` | `TripRepository` | `ItinerariesApi` | `itinerarios.js` |
| Mis negocios (`MisNegocios`) | `negocios/MyBusinessesScreen.kt` | `MyBusinessesViewModel` | `CatalogRepository` | `CatalogApi` | `negocios.js` |
| Mapa (`Mapa`) | `mapa/MapScreen.kt` | `MapViewModel` | `CatalogRepository` + `LocationProvider` | `CatalogApi` | `lugares.js` |
| Itinerarios (`Itinerarios`) | `itinerarios/TripsScreen.kt` | `TripsViewModel` | `TripRepository` | `ItinerariesApi` | `itinerarios.js` |
| Detalle de itinerario (`DetalleItinerario`) | `itinerarios/TripDetailScreen.kt` | `TripDetailViewModel` | `TripRepository` | `ItinerariesApi` | `itinerarios.js` |
| Favoritos (`Favoritos`) | `favoritos/FavoritesScreen.kt` | `FavoritesViewModel` | `CommunityRepository` | `CommunityApi` | `favoritos.js` |
| ↳ Recomendados para ti | `recomendaciones/RecommendationsSection.kt` | `RecommendationsViewModel` | `CommunityRepository` + `LocationProvider` | `CommunityApi` | `recomendaciones.js` |
| Perfil (`Perfil`) | `perfil/ProfileScreen.kt` | `ProfileViewModel`, `AppThemeViewModel` | `AuthRepository`, `SettingsRepository` | `AuthApi` / DataStore | `auth.js` |
| Administración (`Administracion`) | `administracion/AdminScreen.kt` | — (cada pestaña tiene el suyo) | | | |
| ↳ Usuarios | `administracion/AdminUsersTab.kt` | `AdminUsersViewModel` | `AdminRepository` | `AdminApi` | `admin-usuarios.js` |
| ↳ Reseñas | `administracion/AdminReviewsTab.kt` | `AdminReviewsViewModel` | `AdminRepository` | `AdminApi` | `resenas.js` |
| ↳ Solicitudes | `administracion/AdminRequestsTab.kt` | `AdminRequestsViewModel` | `AdminRepository` | `AdminApi` | `admin-catalogo.js` |
| ↳ Catálogo | `administracion/AdminCatalogTab.kt` | `AdminCatalogViewModel` | `AdminRepository` | `AdminApi` | `admin-catalogo.js`, `admin-usuarios.js` |

Los cuatro ViewModels de administración heredan de `AdminTabViewModel` (mensaje de la última acción y `refresh()`); las piezas que comparten las pestañas están en `AdminComponents.kt`.

## 4. Diagrama de navegación

Un solo `NavController` (en `AppNav.kt`). Las cinco pestañas de la barra inferior son destinos de primer nivel; el resto se abre encima y "‹" vuelve.

```mermaid
flowchart TD
    MA[MainActivity] --> AN["AppNav · NavHost<br/>startDestination = Explorar"]
    AN --> EX[Explorar]
    AN --> MP[Mapa]
    AN --> IT[Itinerarios]
    AN --> FA["Favoritos<br/>+ Recomendados"]
    AN --> PE[Perfil]

    EX -->|"DetalleLugar(lugarId)"| DL[Ficha del lugar]
    MP -->|"DetalleLugar(lugarId)"| DL
    FA -->|"DetalleLugar(lugarId)"| DL
    IT -->|"DetalleItinerario(itinerarioId)"| DI[Detalle de itinerario]
    DI -->|"DetalleLugar(lugarId)"| DL

    PE -->|responsable| MN[Mis negocios]
    PE -->|solo ADMIN| AD["Administración<br/>Usuarios · Reseñas · Solicitudes · Catálogo"]

    AN -.->|"al abrir sin sesión"| IS[Iniciar sesión]
    DL -.->|"acción que pide cuenta"| IS
    IT -.-> IS
    FA -.-> IS
    PE -.-> IS
    IS <-->|Registro| RG[Registro]
    IS -->|"Seguir como visitante / ingresar"| EX
```

Reglas de la barra inferior (`irAPestana` en `AppNav.kt`): si la pestaña ya está en la pila se vuelve a ella; si no, se navega con `popUpTo` al inicio (Explorar), `saveState` y `restoreState`, así tocar varias veces no apila pantallas y Atrás desde Explorar sale de la app.

## 5. Android → Retrofit → backend → PostgreSQL

```mermaid
flowchart LR
    subgraph App Android
      S["Screen<br/>(Compose)"] -->|acción| VM[ViewModel]
      VM -->|StateFlow&lt;UiState&gt;| S
      VM --> R["Repository<br/>(interfaz en domain)"]
      R -.Hilt.-> RI["RepositoryImpl<br/>(data/repository)"]
      RI --> API["*Api<br/>(data/remote/api)"]
      RI --> L["Room / DataStore<br/>(data/local)"]
    end
    API -->|"HTTP + JSON<br/>Authorization: Bearer token"| E
    subgraph Backend Node.js
      E["app.js<br/>/api/v1"] --> RT["routes/*.js<br/>sesion · validar (zod)"]
      RT --> DB["config/db.js<br/>Pool de pg"]
    end
    DB --> PG[(PostgreSQL<br/>migraciones + seeds)]
```

- `di/NetworkModule.kt` crea un solo Retrofit (OkHttp + Gson + `AuthInterceptor`) con la URL `BuildConfig` (`http://10.0.2.2:3000/api/v1/` en el emulador).
- Cada repositorio envuelve las llamadas en `apiCall { }`: sin red, 4xx/5xx o JSON inválido llegan como `ApiException` con un mensaje en español, y la pantalla muestra `UiState.Error` con "Reintentar" (CA-09).
- El servidor decide los permisos (`sesion.autenticar`, `sesion.exigirRol('ADMIN')`) y la propiedad de cada dato (404 si es ajeno, CA-07).

## 6. Backend y documentación: qué se revisó

**Backend (`backend/src/`).** Ya estaba organizado por módulo: un archivo de rutas por tema (`auth`, `categorias`, `lugares`, `negocios`, `itinerarios`, `resenas`, `favoritos`, `admin-usuarios`, `admin-catalogo`), con `middleware/` (sesión, errores, registro de actividad) y `utils/` (validación, esquemas, formas públicas). Solo se separó `routes/recomendaciones.js` de `favoritos.js`, igual que en la app. No se pasó a controladores y servicios: con 10 archivos de rutas de 70 a 340 líneas, eso duplicaría archivos sin aclarar nada y tocaría el código y las pruebas de los cuatro integrantes.

**Documentación (`docs/`).** Las carpetas no se movieron porque el informe, el PDF y los PR abiertos (#11 agrega `docs/sustentacion/`) enlazan esas rutas. Se agregó `docs/README.md` con el índice de cada entregable de la guía y dónde está.

## 7. Módulo 8 (administración)

| Operación | Quién | En la app | En Swagger (`/docs`) |
|---|---|---|---|
| Usuarios: rol, activar, clave temporal | Gabriel | Administración → Usuarios | Sí |
| Categorías | Gabriel / Manuel | Administración → Catálogo | Sí |
| Publicar u ocultar lugares | Manuel | Administración → Catálogo | Sí |
| Aprobar o rechazar solicitudes | Manuel | Administración → Solicitudes | Sí |
| Moderar reseñas | Alain | Administración → Reseñas | Sí |
| Crear o editar la ficha completa de un lugar | Manuel | **No** (solo publicar/ocultar) | Sí: `POST`/`PATCH /admin/lugares` |

La evidencia en la app está en `docs/06-pruebas/ca01-ca02-ca08-catalogo.md` (11 capturas).

## 8. Pruebas y cómo verificar

- `app/app/src/test/`: 90 pruebas unitarias que corren en la PC sin emulador.
- `app/app/src/androidTest/`: `ExampleInstrumentedTest` y `data/local/CategoryDaoTest` (la caché de Room en el dispositivo). Las instrumentadas que había eran de pantallas de la plantilla y se fueron con ella.
- `backend/tests/`: 56 pruebas de la API contra PostgreSQL.

1. `cd backend && npm test`: todas pasan.
2. `cd app && gradlew clean testDebugUnitTest assembleDebug`: el build termina bien y las pruebas pasan.
3. En el emulador, con el backend encendido:
   - abrir sin sesión → Iniciar sesión → "Seguir como visitante" → Explorar;
   - tocar un lugar → ficha → "‹" vuelve; pasar por las 5 pestañas;
   - Favoritos: guardar un lugar desde su ficha, verlo en la lista, quitarlo; las recomendaciones se actualizan;
   - Itinerarios: crear uno, agregarle un lugar desde la ficha, abrirlo, eliminarlo;
   - entrar como admin → Perfil → Administración → las 4 pestañas → tocar Perfil (vuelve a Perfil);
   - cerrar sesión → Iniciar sesión.
4. `cd app && gradlew connectedDebugAndroidTest` con el emulador abierto: 3 de 3. Gradle desinstala la app al terminar; vuelve a instalar el APK antes de la demo.

El resultado completo del 22/12/2026, con los criterios CA-01 a CA-10, está en [`../06-pruebas/verificacion-final.md`](../06-pruebas/verificacion-final.md).

## 9. Cambios después de la reorganización (rama `cierre/requisitos`)

| Cambio | Archivos | Por qué |
|---|---|---|
| Fotos reales de 9 atractivos | `backend/db/seeds/002_lugares_negocios.js`, `docs/datos-demo.md` | La guía pide imágenes en la ficha. Son fotos de Wikimedia Commons con licencia libre y su crédito se muestra debajo. La semilla solo agrega fotos a los lugares que no tienen. |
| Encabezado `User-Agent` propio para Coil | `ExplorePunoApp.kt` (`ImageLoaderFactory`) | Wikimedia rechaza con 403 el agente genérico `okhttp`; sin esto las fotos no cargaban en el teléfono. |
| Ilustración debajo de cada foto | `PlaceCard.kt`, `PlaceDetailScreen.kt` | Si una foto no carga, se ve la ilustración de la categoría del PR #12 en vez de un hueco. |
| Opción "Colores del teléfono" | `PreferencesDataSource`, `SettingsRepository(Impl)`, `AppThemeViewModel`, `ProfileScreen` | El PR #12 dejó el color dinámico apagado para que se vean los colores de Puno. Sigue apagado por defecto, pero la persona lo puede activar en Perfil (Android 12+), como antes de la reorganización. |
| "1 reseña" en singular | `PlaceCard.kt` | El lector de pantalla decía "1 reseñas". |
| Prueba instrumentada de Room | `androidTest/.../CategoryDaoTest.kt` | Solo existía la prueba de plantilla. |
