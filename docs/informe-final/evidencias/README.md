# Evidencias del informe final

Todas se tomaron el 22/12/2026 con la rama `main` (commit 939c4bb). La app corría en el emulador Pixel 7 (Android 15, API 35) y estaba conectada al backend local, que usaba PostgreSQL 16.16 y los datos de demostración. La ubicación del emulador es simulada en el centro de Puno (`adb emu geo fix -70.0219 -15.8402`). Ninguna imagen es una maqueta.

Las capturas de la app están reducidas a 720 px de ancho. En las de Swagger se tapó la línea que muestra la clave de demostración: la clave está en el README del repositorio y no se repite aquí.

## `app/`: capturas de la aplicación

| Archivo | Pantalla | Figura del informe |
|---|---|---|
| `inf-01-portada.jpg` | Iniciar sesión (foto de la Catedral) | 6 |
| `inf-02-registro.jpg` | Crear cuenta | 7 |
| `inf-03-explorar.jpg` | Explorar: 14 lugares publicados | 9 |
| `inf-04-filtros.jpg` | Filtros Atractivos + Arqueología | 10 |
| `inf-05-busqueda.jpg` | Búsqueda "lago" | 11 |
| `inf-06-ficha.jpg`, `inf-07-ficha-datos.jpg` | Ficha de Sillustani | 12, 13 |
| `inf-08-ficha-resenas.jpg` | Reseñas: promedio, distribución, reseña propia | 26 |
| `inf-09-negocios.jpg`, `inf-10-ficha-negocio.jpg` | Directorio y ficha de negocio | 14, 15 |
| `inf-11-mapa.jpg` … `inf-14-mapa-ubicacion.jpg` | Mapa sin permiso, selección, lista y ubicación | 18–21 |
| `inf-15-itinerarios-agenda.jpg` … `inf-18-itinerario-mapa.jpg` | Agenda, detalle, paradas y recorrido | 22–25 |
| `inf-19-favoritos.jpg`, `inf-20-recomendaciones.jpg` | Favoritos y recomendaciones | 28, 29 |
| `inf-21-perfil.jpg`, `inf-22-perfil-admin.jpg` | Perfil de usuario y de administrador | 8, 34 |
| `inf-23-admin-usuarios.jpg` … `inf-27-admin-lugares.jpg` | Administración: usuarios, reseñas, solicitudes, categorías y lugares | 27, 30–33 |
| `inf-28-mis-negocios.jpg`, `inf-29-pedir-cambio.jpg` | Responsable: Mis negocios y Pedir un cambio (formulario abierto, no enviado) | 16, 17 |
| `inf-30-error-red.jpg` | CA-09: error de red con Reintentar (modo avión) | 36 |

## `sistema/`: backend, base de datos y pruebas

| Archivo | Contenido | Figura |
|---|---|---|
| `swagger-1.png`, `swagger-2.png` | Swagger UI en `/docs` (contrato OpenAPI 0.4.0) | 37, 38 |
| `postgres.png` | Tablas, filas, migraciones y roles (consulta con la conexión del backend) | 39 |
| `test-backend.png` | `npm test`: 58 de 58 | 40 |
| `test-android-unit.png` | `testDebugUnitTest`: 110 pruebas, 0 fallos | 41 |
| `test-android-inst.png` | `connectedDebugAndroidTest`: 3 de 3 | 42 |

## `diagramas/`

Son diagramas propios, hechos a partir del código: `fig-arquitectura.png` (figura 1), `fig-secuencia-catalogo.png` (2), `fig-mvvm.png` (3), `fig-modulos.png` (4), `fig-navegacion.png` (5) y `fig-er.png` (35).
