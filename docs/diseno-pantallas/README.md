# Pantallas de ExplorePuno

Capturas reales tomadas el 22/12/2026 en el emulador Pixel 7 (Android 15, API 35) con la app de la rama `cierre/requisitos` conectada al backend local y PostgreSQL con los datos demo. No son maquetas.

El diseño visual (íconos de la barra inferior, ilustraciones por categoría, colores de Puno y la franja andina) es el aporte del PR #12. La portada de inicio de sesión es ahora una foto de la Catedral de Puno (Omar Vega Ramos, CC BY-SA 4.0); ver [`../licencias/creditos.md`](../licencias/creditos.md). Las fotos de los atractivos vienen de Wikimedia Commons; sus créditos están en [`../datos-demo.md`](../datos-demo.md).

| # | Pantalla | Quién la ve | Qué muestra |
|---|---|---|---|
| 01 | [Portada e inicio de sesión](01-portada.png) | Todos | Pantalla completa sin barra superior. Se puede seguir como visitante. |
| 02 | [Explorar](02-explorar.png) | Todos | Búsqueda, filtros por tipo y categoría, tarjetas con foto. |
| 04 | [Ficha del lugar](04-ficha.png) | Todos | Foto con su crédito, categoría, favoritos, agregar a itinerario, horario. |
| 05 | [Ficha: reseñas](05-ficha-resenas.png) | Todos | Promedio, distribución por estrellas y lista de reseñas. |
| 06 | [Mapa](06-mapa.png) | Todos | Marcadores y aviso de ubicación antes de pedir el permiso. |
| 07 | [Itinerarios (agenda)](07-itinerarios.png) | Usuario con sesión | Itinerarios ordenados por fecha. |
| 08 | [Paradas del itinerario](08-itinerario-paradas.png) | Dueño del itinerario | Subir, bajar, quitar y marcar visitado. |
| 09 | [Favoritos y recomendaciones](09-favoritos-recomendaciones.png) | Usuario con sesión | Favoritos guardados y recomendaciones con su motivo. |
| 10 | [Perfil](10-perfil.png) | Usuario con sesión | Nombre, contraseña, modo oscuro, cierre de sesión. |
| 11 | [Administración: usuarios](11-admin-usuarios.png) | Administrador | Roles, activar y desactivar, clave temporal. |
| 12 | [Administración: reseñas](12-admin-resenas.png) | Administrador | Ocultar con motivo y volver a mostrar. |
| 13 | [Administración: catálogo](13-admin-catalogo.png) | Administrador | Publicar u ocultar lugares. |
| 14 | [Sin conexión](14-sin-conexion.png) | Todos | Error recuperable con "Reintentar". |
| 15 | [Colores del teléfono](15-colores-del-telefono.png) | Usuario (Android 12+) | Opción de color dinámico, apagada por defecto. |
| 16 | [Recorrido en el mapa](16-recorrido-en-el-mapa.png) | Usuario | Paradas del itinerario numeradas y unidas en orden, en línea recta. |
| 17 | [Ficha del Mirador Kuntur Wasi](17-ficha-kuntur-wasi.png) | Todos | Foto real de Wikimedia Perú (CC BY 4.0) con su crédito, en lugar de la ilustración. |

Las capturas 06, 07 y 08 son del diseño anterior del mapa y los itinerarios. El actual está en [`diseno-mapa-e-itinerarios.md`](diseno-mapa-e-itinerarios.md).

Las evidencias de cada criterio de aceptación están en [`../06-pruebas/`](../06-pruebas/).
