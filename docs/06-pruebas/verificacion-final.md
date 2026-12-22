# Verificación final después de integrar los PR #10, #12 y #13

Fecha: 22/12/2026. La hizo Manuel (I2) con ayuda de un asistente de IA (Claude Code), sobre la rama `cierre/requisitos` (main + fotos, color dinámico y estas pruebas).

Esta verificación no reemplaza las evidencias por criterio de cada módulo, que siguen en esta carpeta. Repite los flujos completos con el código ya reorganizado y el diseño del PR #12 integrado. Así se comprueba que la reorganización no rompió nada.

## Entorno

| Componente | Detalle |
|---|---|
| PC | Windows 11, JDK 21 de Android Studio |
| Base de datos | PostgreSQL 16 local con las 4 migraciones y los datos demo (`npm run db:setup`) |
| Backend | Node.js en `http://localhost:3000` |
| App | APK debug 1.0.0 (`minSdk 26`, `targetSdk 36`) |
| Dispositivo | Emulador Pixel 7, Android 15 (API 35). Ubicación simulada con `adb emu geo fix -70.0219 -15.8402` (centro de Puno) |

La ubicación del emulador es **simulada**. En un teléfono real la toma el GPS.

## Pruebas automáticas

| Suite | Comando | Resultado |
|---|---|---|
| Backend (node:test + PostgreSQL) | `cd backend && npm test` | **56 de 56** aprobadas |
| App, unitarias (JVM) | `cd app && gradlew :app:testDebugUnitTest` | **90 de 90** aprobadas, 0 omitidas |
| App, instrumentadas (emulador) | `cd app && gradlew connectedDebugAndroidTest` | **3 de 3** aprobadas (`ExampleInstrumentedTest` y `CategoryDaoTest`, nueva, que prueba la caché de Room en el dispositivo) |
| Compilación | `gradlew :app:assembleDebug` | BUILD SUCCESSFUL, sin advertencias del compilador |
| GitHub Actions en `main` (commit 2600e90) | `Android CI` y `Backend CI` | Ambas en verde |

## Pruebas manuales de punta a punta

Cada fila se hizo en el emulador contra el backend real. La columna "Prueba en el servidor" copia la línea del log del backend o la consulta a PostgreSQL que confirma el resultado.

| Criterio | Qué se hizo | Resultado observado | Prueba en el servidor |
|---|---|---|---|
| RF-01 | Registro de una cuenta nueva desde la app; primero con contraseñas distintas | El caso con contraseñas distintas se rechaza en el formulario ("Las contraseñas no coinciden"). Con los datos corregidos, la cuenta se crea y entra | `POST /auth/registro 201` |
| RF-01 | Cerrar sesión e ingresar con otras cuentas (turista2, responsable, admin) | Cada cuenta ve su perfil y su rol | `POST /auth/logout 204` (turista2, responsable y admin) y `POST /auth/login 200` |
| CA-01 | Abrir Explorar y una ficha | 14 lugares con fotos reales y crédito del autor | `GET /lugares 200` |
| CA-02 | Buscar "amantani" (sin tilde); filtrar Negocios; filtrar Atractivos + Arqueología | 2, 4 y 2 resultados. El negocio oculto no aparece | — |
| CA-03 | Mapa sin permiso → **Usar mi ubicación** → "Mientras se usa la app" | Antes: aviso de privacidad y marcadores sin distancias. Después: "Distancias desde tu ubicación actual" y "A 340 m de ti" en la lista | La ubicación no se envía al backend (no aparece en el log) |
| CA-04 | Abrir "Ruta arqueológica (demo)", bajar la primera parada, salir y volver a entrar | El orden cambiado se mantiene | `PUT /itinerarios/2/orden 200` y `GET /itinerarios/2 200` |
| CA-05 | Guardar Sillustani en favoritos, cerrar la app (`am force-stop`) y abrirla | El favorito sigue en la lista ([captura](evidencias/30-favorito-tras-reiniciar-app.png)) | `PUT /favoritos/4 201` |
| CA-06 | Reseña sin estrellas; luego 4 estrellas y comentario en Cutimbo | La vacía no se envía. La válida aparece con "★ 4.0 (1)" y su distribución | `POST /lugares/5/resenas 201` |
| CA-07 | Con el token de turista2: pedir `/admin/usuarios`, moderar una reseña, pedir cambio de un negocio ajeno, abrir el itinerario 1 (de otra persona) | El servidor rechaza todo, aunque la petición se arme a mano | `403`, `403`, `403`, `404` |
| CA-07 | Perfil de turista2 | No aparecen "Administración" ni "Mis negocios" | — |
| RF-13 | Como responsable: **Pedir un cambio** de horario en "Restaurante La Totora (demo)" | "Solicitud enviada…" y la solicitud queda "Pendiente de revisión" | `POST /negocios/11/solicitudes 201` |
| CA-08 | Como admin: **Solicitudes → Aprobar** | El horario nuevo queda publicado | `GET /lugares/11` devuelve "Lunes a domingo, 8:00 a 21:00"; `auditoria` registra `APROBAR_SOLICITUD` |
| CA-08 | Como admin: **Reseñas → Ocultar** con motivo | La reseña aparece "Oculta: …" y deja de contar en el promedio | `PATCH /admin/resenas/32 200`; el promedio de Cutimbo vuelve a "sin reseñas" |
| CA-09 | Apagar wifi y datos (`svc wifi/data disable`) y abrir Explorar | "No se pudo conectar con el servidor…" con **Reintentar**. Al volver la red, Reintentar carga los lugares | `logcat`: 0 `FATAL EXCEPTION` |
| CA-10 | Clonar `main` en una carpeta nueva y seguir solo el README con bases vacías | `npm install`, `db:setup` y `npm test` (56/56) funcionan; `/salud` responde "conectada"; Swagger en `/docs`; la app compila y pasa sus pruebas | — |
| Diseño | Portada, íconos, ilustraciones, modo oscuro y "Colores del teléfono" | Se ven como en el PR #12. El color dinámico viene apagado y se puede activar en Perfil | Capturas en [`../diseno-pantallas/`](../diseno-pantallas/) |

## Defectos y limitaciones conocidos

| # | Qué pasa | Impacto | Estado |
|---|---|---|---|
| 1 | El administrador solo publica u oculta lugares desde la app. Crear un lugar, editar todos sus campos o asignar responsables se hace por la API (Swagger). | Medio: RF-14 se cumple en el backend, pero no todo está en la app. | Documentado en el manual de uso. |
| 2 | La auditoría se guarda en la tabla `auditoria` pero no tiene pantalla ni endpoint de consulta. | Bajo: la trazabilidad existe y se revisa con SQL. | Documentado en el manual de uso. |
| 3 | Kuntur Wasi no tiene foto libre en Wikimedia Commons. | Bajo: muestra la ilustración de su categoría. | Aceptado. |
| 4 | Las fotos dependen de Wikimedia. Sin internet o si Wikimedia limita las descargas, no cargan. | Bajo: se ve la ilustración de la categoría y la app sigue funcionando. | Aceptado. |
| 5 | `connectedDebugAndroidTest` desinstala la app del emulador al terminar (comportamiento normal de Gradle). | Ninguno para el usuario. Para la demo hay que reinstalar el APK después de correr esas pruebas. | Documentado aquí. |
| 6 | La ubicación del emulador es simulada. | Ninguno: en un teléfono real se usa el GPS. En la sustentación se debe decir que la posición es simulada. | Documentado aquí. |

## Corregido durante esta verificación

- La etiqueta de accesibilidad de las calificaciones decía "1 reseñas". Ahora dice "1 reseña" o "N reseñas" (`PlaceCard.kt`).
- Se agregó `CategoryDaoTest`. Antes solo existía la prueba de plantilla de Android Studio entre las instrumentadas.
