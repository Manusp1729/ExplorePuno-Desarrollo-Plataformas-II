# Contribuciones

Cada integrante anota aquí sus aportes al terminar una tarea (rutina R.5 del esqueleto).

| Fecha | Integrante | Tarea | Qué se hizo | Commit o PR |
|---|---|---|---|---|
| 2026-12-20 | Gabriel (I1) | 1.1 | Repositorio con RoamReady-Android en app/, backend mínimo con `/api/v1/salud` y carpetas de docs | |
| 2026-12-20 | Gabriel (I1) | 1.5, 1.8, 1.10, 1.11, 1.14 | Backend: migración 001, sesión JWT con bcrypt, roles, auditoría, formato de error, Swagger en /docs, cuentas demo, rutas de usuarios y administración, 26 pruebas | PR #2 |
| 2026-12-20 | Gabriel (I1) | 1.6, 1.7, 1.10, 1.12 | App: paquete propio, Retrofit + OkHttp, red real, Room como caché, token cifrado con Keystore, Login, Registro, Perfil, barra de 5 pestañas y UiState (RF-15) | PR #2 |
| 2026-12-20 | Gabriel (I1) | 1.14, CA-10, informe | Avance 2: prueba CA-07 de control de acceso por actor y su tabla en docs/06-pruebas, manual de instalación en docs/07-manuales y secciones §5, §9 y §13 del informe | |
| 2026-12-21 | Gabriel (I1) | 1.15, 1.18 | Interfaz en español, pruebas de Registro y Perfil sin red, guía CA-09 y script del ZIP de entrega | |
| 2026-12-21 | Gabriel (I1) | 1.15 | Pantallas que seguían en inglés traducidas al español: Explorar, Lugares, Favoritos, Itinerarios, detalle de ciudad, categorías, tiempos relativos y datos de muestra | |
| 2026-12-21 | Manuel (I2) | 2.4, 2.5, 2.8, 2.10–2.12 | Backend: migración 002 (lugares, imágenes, responsables, solicitudes), 10 atractivos y 5 negocios demo, rutas de lugares, negocios y administración del catálogo con auditoría, contrato en openapi.yaml, 17 pruebas (CA-01, CA-02, CA-08) y filas de I2 en CA-07 | |
| 2026-12-21 | Manuel (I2) | App del catálogo | App: Explorar conectado a `GET /lugares` (búsqueda, filtros por tipo y categoría, Cargar más), Ficha del lugar (`GET /lugares/{id}`) y Mis negocios con el formulario de solicitudes de cambio (`/negocios/mios`, `POST /negocios/{id}/solicitudes`); 14 pruebas unitarias | |
| 2026-12-21 | Manuel (I2), parte de I3 (Jonathan) | Backend de itinerarios | Migración 003 (itinerarios y paradas), 2 itinerarios demo, rutas `/itinerarios` (agenda, crear, editar, eliminar, paradas, reordenar, marcar visitado), contrato en openapi.yaml, 5 pruebas (CA-04) y filas de I3 en CA-07 | |
| 2026-12-21 | Manuel (I2), parte de I3 (Jonathan) | App de mapa e itinerarios | App: Mapa con OpenStreetMap (osmdroid), modo lista, permiso de ubicación en contexto con sus cuatro estados y distancias calculadas en el teléfono (CA-03); Itinerarios del servidor en agenda, detalle con subir/bajar, visitado, quitar, editar y eliminar, y "Agregar a itinerario" en la ficha (CA-04); 17 pruebas unitarias | |
| 2026-12-21 | Manuel (I2), parte de I4 (Alain) | Backend de reseñas, favoritos y recomendaciones | Migración 004 (reseñas, vista del promedio, favoritos), reseñas y favoritos demo, rutas `/lugares/{id}/resenas`, `/resenas`, `/favoritos`, `/recomendaciones` y moderación `/admin/resenas` con auditoría, promedio real en el catálogo, contrato en openapi.yaml (0.4.0), 6 pruebas (CA-05, CA-06, CA-08) y filas de I4 en CA-07 | |
| 2026-12-21 | Manuel (I2), parte de I4 (Alain) | App de reseñas y favoritos | App: reseñas en la ficha (promedio, lista, formulario de estrellas accesible, editar y borrar la propia, aviso de moderación), estrella de favorito en la ficha y pestaña Favoritos desde el servidor con recomendaciones que muestran su motivo y sus reglas; cercanía calculada en el teléfono; 14 pruebas unitarias | |
