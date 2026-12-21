# Informe · Secciones de I1 (Gabriel)

Secciones §5, §9 y §13 de la guía del Proyecto Integrador. Se copian al informe final.

## §5 Actores y permisos

| Actor | Rol en el servidor | Qué puede hacer | Cómo se verifica |
|---|---|---|---|
| Visitante | Sin sesión | Explorar fichas publicadas, buscar, ver el mapa y las categorías. No publica ni guarda nada. | Las rutas públicas no exigen token; las demás responden 401 sin él. |
| Usuario registrado | `USUARIO` | Lo del visitante, más su perfil, favoritos, itinerarios y reseñas propias. | `sesion.autenticar`; cada consulta filtra por el usuario del token y un id ajeno responde 404. |
| Responsable de negocio | `RESPONSABLE` | Lo del usuario, más ver los negocios que el administrador le asignó y enviar cambios que el administrador aprueba. | `sesion.exigirRol('RESPONSABLE')` y la tabla de asignaciones de I2. |
| Administrador | `ADMIN` | Usuarios, roles, categorías, catálogo, solicitudes y moderación, desde Swagger UI (`/docs`). Toda acción queda en la tabla `auditoria`. | `sesion.exigirRol('ADMIN')`; no puede quitarse su propio rol ni desactivarse. |
| Servicio de mapas y GPS | No autenticado | OpenStreetMap entrega las teselas y el GPS del dispositivo la posición. No es actor del backend. | La ubicación solo se usa en el dispositivo y no se guarda en el servidor. |

**Decisiones de seguridad**

- Las contraseñas se guardan con bcrypt; nunca en texto claro ni en la auditoría.
- El token es un JWT firmado con `JWT_SECRET` (en el `.env`, fuera del repositorio) que dura 8 horas.
- El rol y el estado de la cuenta se leen de la base en cada solicitud: un rol falso dentro del token no sirve y un cambio de rol vale de inmediato.
- `POST /auth/logout` revoca el token aunque no haya vencido. La clave temporal que da el administrador cierra las sesiones anteriores de esa persona y le obliga a cambiarla.
- En la app, el token se guarda cifrado con AES-256-GCM y una clave que vive en el Android Keystore, fuera de DataStore y excluido de las copias de seguridad.
- Ocultar botones en la app es solo comodidad: el control de acceso real está en el servidor (CA-07, ver `docs/06-pruebas/ca07-control-de-acceso.md`).

## §9 Arquitectura y tecnologías

```mermaid
flowchart LR
  subgraph App["App Android (Kotlin, Jetpack Compose)"]
    UI["ui · pantallas Compose<br/>Login, Perfil, Explorar, Mapa..."]
    VM["ViewModel<br/>StateFlow de UiState"]
    REPO["data · repositorios"]
    ROOM[("Room<br/>solo caché")]
    DS[("DataStore<br/>preferencias")]
    KS[("Android Keystore<br/>token cifrado")]
    NET["Retrofit + OkHttp<br/>AuthInterceptor"]
    GPS["GPS y osmdroid"]
    UI --> VM --> REPO
    REPO --> ROOM
    REPO --> NET
    VM --> DS
    NET --> KS
    UI --> GPS
  end
  subgraph Servidor["Backend (Node.js + Express)"]
    MW["middleware<br/>sesión, rol, validación,<br/>errores, actividad"]
    RT["routes/<br/>auth, categorias, admin,<br/>lugares, itinerarios, reseñas..."]
    SW["Swagger UI /docs<br/>(openapi.yaml)"]
    MW --> RT
  end
  DB[("PostgreSQL<br/>migraciones 001 a 004")]
  OSM["OpenStreetMap"]
  NET -- "HTTP JSON + JWT<br/>/api/v1" --> MW
  RT --> DB
  GPS -- "teselas" --> OSM
  ADMIN(["Administrador"]) --> SW --> MW
```

**Capas de la app (MVVM)**

| Capa | Paquete | Qué contiene |
|---|---|---|
| Interfaz | `feature/*` | Pantallas Compose y sus ViewModel. Cada pantalla dibuja carga, vacío, error y éxito con `UiStateContent` (RF-15). |
| Dominio | `domain/` | Modelos (`User`, `Category`, `Place`...) e interfaces de repositorio. |
| Datos | `data/` | Repositorios que llaman a la API y guardan en Room como caché. |
| Núcleo | `core/` | Red (`ExplorePunoApi`, `AuthInterceptor`, `apiCall`), sesión (`SessionManager`, `KeystoreTokenCipher`), base local, navegación y componentes comunes. |
| Inyección | `di/` | Módulos Hilt: red, sesión, base local y repositorios. |

**Tecnologías y por qué**

| Capa | Tecnología | Por qué |
|---|---|---|
| App | Kotlin, Jetpack Compose, MVVM, Hilt | Exigidos por la guía; ya venían en RoamReady-Android (MIT). |
| App | Retrofit 3 + OkHttp 4 + Gson | Cliente REST hacia nuestro backend; reemplaza la API falsa de RoamReady. |
| App | Room | Solo caché ligera: se borra al cambiar de versión, porque los datos de negocio viven en el servidor. |
| App | DataStore | Preferencias comunes (tema, caché). |
| App | Android Keystore | La guía pide proteger el token y no guardarlo como dato común. |
| App | osmdroid con OpenStreetMap | Sin clave ni costo (I3 documenta los límites y la alternativa). |
| Servidor | Node.js 20 + Express 4 | Escrito por el equipo; Tourify (GPL-3) solo se consultó, sin copiar código. |
| Servidor | zod | Validación de cada cuerpo con mensajes en español por campo. |
| Servidor | jsonwebtoken + bcryptjs | Sesión sin estado y contraseñas con hash. |
| Servidor | Swagger UI | Documentación de la API y panel de administración. |
| Datos | PostgreSQL 16 | Relaciones fuertes (itinerario y paradas, reseña única por usuario y lugar) y transacciones. |

**Contrato común de la API**

- Base `/api/v1`, JSON en ambos sentidos, token en `Authorization: Bearer <token>`.
- Errores siempre con el formato `{ "error": { "codigo", "mensaje", "detalles": [{ "campo", "mensaje" }] } }`: la app muestra el mensaje tal cual y marca el campo.
- 400 datos inválidos, 401 sin sesión, 403 rol insuficiente, 404 no existe o es ajeno, 409 conflicto (correo repetido, categoría repetida).
- Listas paginadas con `pagina` y `tamano` (20 por defecto) y respuesta `{ datos, pagina, tamano, total }`.
- Cada acción de administración se registra con `audit()` en la misma transacción que el cambio.

**Manejo de errores en la app (RNF-06, CA-09)**

Toda llamada pasa por `apiCall { }`, que convierte cualquier falla en una `ApiException` con mensaje en español: sin red o servidor apagado ("No se pudo conectar con el servidor"), error del servidor (el mensaje que manda la API) o respuesta inválida ("El servidor respondió algo inesperado"). Ninguna pantalla se cierra; si el servidor responde 401, la sesión local se borra y la app vuelve al modo visitante.

## §13 Entregables

| N.º | Entregable | Dónde está | Responsable |
|---|---|---|---|
| 1 | App Android instalable (APK) y código fuente | `app/` y `ExplorePuno.apk` en el ZIP | I1 |
| 2 | Backend, configuración de ejemplo sin secretos y guía de ejecución | `backend/`, `backend/.env.example`, `README.md` | I1 |
| 3 | Migraciones y datos de demostración identificados | `backend/db/migrations/`, `backend/db/seeds/`, `docs/datos-demo.md` | I2 |
| 4 | Requisitos con casos de uso, diagrama de arquitectura y modelo de datos | `docs/` (este documento tiene el diagrama de arquitectura) | I2, I1 |
| 5 | Especificación de la API con rutas, autorización, ejemplos y errores | `backend/docs/openapi.yaml` y `/docs` | I3 |
| 6 | Manual de instalación y uso con permisos y cuentas demo | `docs/07-manuales/` | I3, I1 |
| 7 | Evidencias de pruebas: casos, resultados y defectos conocidos | `docs/06-pruebas/`, `npm test`, `gradlew :app:testDebugUnitTest` | I4 |
| 8 | Presentación de sustentación y registro de contribuciones | `docs/08`, `docs/contribuciones.md` | I4 |
| 9 | Diseño de pantallas a mano | `docs/diseno-pantallas/` | I3 |

**Contenido del ZIP `ExplorePuno_Equipo09.zip`**

```
ExplorePuno_Equipo09/
├── README.md
├── ExplorePuno.apk
├── app/        sin build/, .gradle/ ni local.properties
├── backend/    sin node_modules/ ni .env
└── docs/
```

Antes de comprimir se revisa que no haya `.env`, `local.properties`, claves ni datos personales: solo las cuentas demo.
