# CA-03 y CA-04 · Mapa e itinerarios (I3)

Parte de Jonathan (I3). Prueba automática del backend: `backend/tests/itinerarios.test.js` (`npm test`). Las filas de I3 en la tabla de CA-07 están en `backend/tests/ca07-control-de-acceso.test.js`.

## Backend: qué se prueba

| Criterio | Prueba | Resultado esperado |
|---|---|---|
| CA-04 Crear y armar | `POST /itinerarios` con nombre y fecha, luego `POST /itinerarios/{id}/paradas` con tres lugares | 201; las paradas quedan con orden 1, 2 y 3 |
| CA-04 Reordenar | `PUT /itinerarios/{id}/orden` con los ids en otro orden | El orden nuevo se guarda y se lee igual con `GET /itinerarios/{id}` |
| RF-08 Validaciones | Nombre de 2 letras, fecha inválida, lugar oculto o inexistente, lugar repetido, orden que no es una permutación exacta | 400 con el campo que falla; repetido 409 `PARADA_REPETIDA` |
| RF-07 Editar y marcar | `PATCH /itinerarios/{id}`, `PATCH .../paradas/{paradaId}` con `visitado`, `DELETE .../paradas/{paradaId}`, `DELETE /itinerarios/{id}` | Cambia nombre y fecha; la parada queda visitada; al quitar una, las demás se renumeran sin huecos; al eliminar, 204 y luego 404 |
| Agenda | `GET /itinerarios` con varios itinerarios | Ordenados por fecha, con el total de paradas |
| CA-07 Ajeno | turista2 abre, edita o agrega paradas al itinerario del turista | 404 (no se revela que existe) y no cambia nada |

Resultado en el entorno de Claude (21/12/2026): `npm test`, 50 de 50 pruebas pasan, de las cuales 5 son de itinerarios, y la tabla de CA-07 incluye 5 rutas de I3.

## En la app

Pruebas automáticas (`cd app` y `gradlew.bat :app:testDebugUnitTest`):

| Archivo | Qué comprueba |
|---|---|
| `MapViewModelTest` (6) | CA-03: sin permiso el mapa carga igual y no se pide la ubicación; permiso denegado se explica; con permiso las distancias se calculan y la lista se ordena por cercanía; sin señal y ubicación apagada tienen su propio aviso; filtros, selección de un punto y error de red recuperable; formato "850 m" y "12.4 km" |
| `TripViewModelsTest` (7) | CA-04: crear con validación en el cliente y abrir el itinerario nuevo; subir una parada envía el orden completo; marcar visitado y quitar renumeran; sin red se conserva lo que se veía; un itinerario ajeno muestra error; eliminar vuelve atrás; "Agregar a itinerario" avisa si el lugar ya estaba |
| `TripRepositoryImplTest` (4) | Rutas, métodos y cuerpos que la app envía a `/itinerarios`, 204 al eliminar, 404 de un ajeno y fecha inválida como respuesta inválida |

Resultado en el entorno de Claude (21/12/2026): 91 de 92 pruebas pasan. La que falla es `RoamReadyPreferencesDataSourceTest`, que ya fallaba antes en Windows (DataStore no puede renombrar su archivo temporal) y pasa en Linux.

## CA-03 a mano, en el celular o el emulador

| Paso | Qué hacer | Qué se debe ver | Resultado |
|---|---|---|---|
| 1 | Abrir la pestaña Mapa sin haber dado permiso | Mapa de OpenStreetMap centrado en Puno con los puntos; aviso "Usar mi ubicación" | ✅ Cumple. Puntos y aviso visibles; el fondo del mapa salió gris porque el DNS del emulador no resolvía tile.openstreetmap.org (problema del emulador, no de la app) [evidencia](evidencias/03-mapa-sin-permiso.png) |
| 2 | Tocar "Usar mi ubicación" y **denegar** | "Sin permiso de ubicación. El mapa funciona igual, pero sin distancias." | ✅ Cumple [evidencia](evidencias/05-permiso-denegado.png) |
| 3 | Tocar "Dar permiso" y **aceptar** (en el emulador: Extended controls → Location, por ejemplo -15.8402, -70.0219) | Punto "Tu ubicación"; la tarjeta de un lugar dice "A … de tu ubicación" | ✅ Cumple. "A 2.6 km de tu ubicación (en línea recta)" [evidencia](evidencias/06-permiso-concedido.png) [evidencia](evidencias/07-punto-seleccionado.png) |
| 4 | Apagar la ubicación del teléfono y tocar "Actualizar" | "La ubicación del teléfono está apagada…" | ✅ Cumple [evidencia](evidencias/24-ubicacion-apagada.png) |
| 5 | Tocar un punto y luego "Ver ficha" | Se abre la ficha de ese lugar | ✅ Cumple [evidencia](evidencias/25-ver-ficha-desde-mapa.png) |
| 6 | Tocar "Ver lista" | Lista con distancia, legible con TalkBack | ✅ Cumple. Lista ordenada por distancia (340 m, 531 m…); TalkBack no se probó [evidencia](evidencias/08-mapa-lista.png) |

## CA-04 a mano

| Paso | Qué hacer | Qué se debe ver | Resultado |
|---|---|---|---|
| 1 | Sin sesión, abrir Itinerarios | Invitación a iniciar sesión | ✅ Cumple [evidencia](evidencias/09-itinerarios-visitante.png) |
| 2 | Entrar como `turista@explorepuno.pe` y abrir Itinerarios | Agenda con "Fin de semana en Puno (demo)" | ✅ Cumple [evidencia](evidencias/11-agenda.png) |
| 3 | "Nuevo itinerario", nombre y fecha | Se abre el itinerario vacío | ✅ Cumple [evidencia](evidencias/27-nuevo-itinerario-creado.png) |
| 4 | En la ficha de dos lugares, "Agregar a itinerario" | "Agregado a «…»"; repetir el mismo lugar da el aviso de repetido | ✅ Cumple. "Agregado a «Fin de semana en Puno (demo)»" [evidencia](evidencias/17-favorito-y-agregado.png); el aviso de repetido lo cubren las pruebas unitarias |
| 5 | En el itinerario, "↓ Bajar" la primera parada, cerrar la app y volver | El orden nuevo se mantiene (está en el servidor) | ✅ Cumple. Tras cerrar la app (force-stop) el orden nuevo sigue [evidencia](evidencias/13-itinerario-reordenado.png) [evidencia](evidencias/14-itinerario-tras-reiniciar.png) |
| 6 | Marcar una parada como visitada, quitar otra, eliminar el itinerario | Contador "x de n visitadas"; renumeración; vuelve a la agenda | ✅ Cumple tras corregir un error: al volver de eliminar, la agenda mostraba el itinerario borrado. Se agregó la recarga al volver a la pantalla (TripsRoute/TripsViewModel.refresh) y su prueba unitaria [evidencia](evidencias/29-agenda-tras-eliminar.png) |

## Privacidad (RNF-06)

La ubicación se pide solo cuando la persona toca "Usar mi ubicación", se usa dentro del teléfono para calcular distancias y **no se envía al servidor** (no hay ninguna ruta que la reciba). Si se niega el permiso, el mapa y la lista siguen funcionando.
