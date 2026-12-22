# CA-03 y CA-04 · Mapa e itinerarios (I3)

Parte de Jhonatan (I3). Prueba automática del backend: `backend/tests/itinerarios.test.js` (`npm test`). Las filas de I3 en la tabla de CA-07 están en `backend/tests/ca07-control-de-acceso.test.js`.

## Backend: qué se prueba

| Criterio | Prueba | Resultado esperado |
|---|---|---|
| CA-04 Crear y armar | `POST /itinerarios` con nombre y fecha, luego `POST /itinerarios/{id}/paradas` con tres lugares | 201; las paradas quedan con orden 1, 2 y 3 |
| CA-04 Reordenar | `PUT /itinerarios/{id}/orden` con los ids en otro orden | El orden nuevo se guarda y se lee igual con `GET /itinerarios/{id}` |
| RF-08 Validaciones | Nombre de 2 letras, fecha inválida, lugar oculto o inexistente, lugar repetido, orden que no es una permutación exacta | 400 con el campo que falla; repetido 409 `PARADA_REPETIDA` |
| RF-07 Editar y marcar | `PATCH /itinerarios/{id}`, `PATCH .../paradas/{paradaId}` con `visitado`, `DELETE .../paradas/{paradaId}`, `DELETE /itinerarios/{id}` | Cambia nombre y fecha; la parada queda visitada; al quitar una, las demás se renumeran sin huecos; al eliminar, 204 y luego 404 |
| Agenda | `GET /itinerarios` con varios itinerarios | Ordenados por fecha, con el total de paradas, cuántas se visitaron y la portada (primera foto del recorrido) |
| RF-07 Notas | `PATCH` del itinerario y de una parada con texto, con más letras de las permitidas y con texto vacío | Se guardan; 400 si pasan de 500 o 300; vacías quedan en `null` |
| CA-07 Ajeno | turista2 abre, edita o agrega paradas al itinerario del turista | 404 (no se revela que existe) y no cambia nada |

Resultado en el entorno local de pruebas (22/12/2026): `npm test`, 58 de 58 pruebas pasan, de las cuales 7 son de itinerarios.

## En la app

Pruebas automáticas (`cd app` y `gradlew.bat :app:testDebugUnitTest`):

| Archivo | Qué comprueba |
|---|---|
| `MapViewModelTest` (12) | CA-03: sin permiso el mapa carga igual y no se pide la ubicación; permiso denegado se explica; permiso bloqueado manda a Ajustes y al volver ubica solo; con permiso las distancias se calculan y la lista se ordena por cercanía; sin señal y ubicación apagada tienen su propio aviso; lejos de Puno el mapa no se mueve; la vista se conserva; desde la ficha abre centrado en ese lugar y avisa si no tiene ubicación; marcadores juntos forman un grupo; filtros, selección y error de red recuperable; formato "850 m" y "12.4 km" |
| `TripViewModelsTest` (15) | CA-04: crear con validación y abrir el itinerario nuevo; subir una parada envía el orden completo; marcar visitado y quitar renumeran; deshacer devuelve la parada con su nota y su marca; notas del itinerario y de la parada; sin red se conserva lo que se veía y lo escrito; un itinerario ajeno muestra error; eliminar vuelve atrás; al volver del mapa aparecen los lugares nuevos; agregar avisa si el lugar ya estaba, reintenta, invita a entrar y permite crear uno nuevo |
| `TripAgendaTest` (4) | Próximos por mes y anteriores aparte, fechas en español, resumen de lugares y distancia entre paradas |
| `TripRepositoryImplTest` (6) | Rutas, métodos y cuerpos que la app envía a `/itinerarios`, notas, portada y avance, 204 al eliminar, 404 de un ajeno y fecha inválida como respuesta inválida |

Resultado en el entorno local de pruebas (22/12/2026): 109 de 109 pruebas pasan y `lintDebug` termina sin errores. Las pantallas se revisaron dibujadas en la PC en claro, en oscuro y con letra al 130 % ([imágenes](../diseno-pantallas/pantallas)), no en un celular.

## CA-03 a mano, en el celular o el emulador

El 21 y el 22/12/2026 se probó la versión anterior del diseño y cumplió: [sin permiso](evidencias/03-mapa-sin-permiso.png), [denegado](evidencias/05-permiso-denegado.png), [concedido](evidencias/06-permiso-concedido.png), [punto elegido](evidencias/07-punto-seleccionado.png), [lista](evidencias/08-mapa-lista.png), [ubicación apagada](evidencias/24-ubicacion-apagada.png), [ver ficha](evidencias/25-ver-ficha-desde-mapa.png) y [ver ubicación](evidencias/31-ver-ubicacion-mapa-interno.png). Con el diseño nuevo se repitió el 22/12/2026 en el emulador de Gabriel (I1), con ayuda de un asistente de IA: Pixel 8 con Android API 37.2 en inglés, versión `86fbf39` de `main` y backend con PostgreSQL 19.

| Paso | Qué hacer | Qué se debe ver | Resultado |
|---|---|---|---|
| 1 | Abrir la pestaña Mapa sin haber dado permiso | Mapa centrado en la Plaza Mayor, marcadores por categoría, "© OpenStreetMap" y el aviso "Usar mi ubicación" | Cumple |
| 2 | Tocar "Usar mi ubicación" y **denegar** | "Sin permiso de ubicación. El mapa funciona igual, pero sin distancias." | Cumple |
| 3 | Tocar "Dar permiso" y **denegar** otra vez | "El permiso de ubicación está bloqueado…" y "Abrir Ajustes" | Cumple |
| 4 | "Abrir Ajustes", dar el permiso y volver (en el emulador: Extended controls, Location, `-15.8402, -70.0219`) | Punto azul y distancias, sin tocar nada más | Cumple. Al volver ubicó y calculó distancias sin tocar nada; el emulador daba su posición de fábrica, así que avisó que Puno está lejos. Fijada la de Puno, salió el punto azul con el botón redondo |
| 5 | Apagar la ubicación del teléfono y tocar el botón redondo | "La ubicación del teléfono está apagada." y "Encender ubicación" | Cumple |
| 6 | Mover y acercar el mapa, tocar un marcador, "Ver ficha" y volver | El mapa sigue donde estaba | Cumple. Mapa, acercamiento y tarjeta quedaron iguales |
| 7 | Tocar el círculo con número | El mapa se acerca y los lugares se separan | Cumple. El grupo de 2 se separó en la Catedral y el Museo Dreyer |
| 8 | Tocar "Lista" | Lista con foto y distancia, de cerca a lejos | Cumple en los cinco primeros lugares, de 340 m a 797 m |
| 9 | En una ficha, "Ver ubicación" y luego "Volver a la ficha" | El mapa abre centrado en el lugar, con su tarjeta; al volver, la ficha sigue igual | Cumple con el Mirador Kuntur Wasi |
| 10 | Revisar las fotos en la lista de Atractivos | Cada foto corresponde a su lugar; sin foto se ve la ilustración | Cumple en los 10. Mientras la foto carga se ve la ilustración |

## CA-04 a mano

El 21 y el 22/12/2026 se probó la versión anterior del diseño y cumplió: [visitante](evidencias/09-itinerarios-visitante.png), [agenda](evidencias/11-agenda.png), [crear](evidencias/27-nuevo-itinerario-creado.png), [agregar](evidencias/17-favorito-y-agregado.png), [reordenar](evidencias/13-itinerario-reordenado.png), [tras reiniciar](evidencias/14-itinerario-tras-reiniciar.png) y [eliminar](evidencias/29-agenda-tras-eliminar.png). Con el diseño nuevo se repitió el 22/12/2026 en el emulador de Gabriel (I1), con ayuda de un asistente de IA: Pixel 8 con Android API 37.2 en inglés, versión `86fbf39` de `main` y backend con PostgreSQL 19.

| Paso | Qué hacer | Qué se debe ver | Resultado |
|---|---|---|---|
| 1 | Sin sesión, abrir Itinerarios | "Arma tu viaje por Puno" e "Iniciar sesión" | Cumple |
| 2 | Entrar como `turista@explorepuno.pe` y abrir Itinerarios | Agenda por mes con "Fin de semana en Puno (demo)" y su foto | Cumple |
| 3 | "Nuevo itinerario" con nombre, fecha y notas | Se abre vacío, con las notas a la vista | Cumple |
| 4 | "Ver el mapa", tocar un lugar, **+** y elegir el itinerario | "Agregado a «…»"; al volver a Itinerarios, el lugar está en el recorrido | Cumple |
| 5 | Agregar el mismo lugar otra vez | "Ese lugar ya está en el itinerario" | Cumple |
| 6 | En la ficha de otro lugar, "Agregar a itinerario" y "Crear uno nuevo" | Se crea con ese lugar como primera parada | Cumple con el Arco Deustua |
| 7 | Bajar la primera parada, cerrar la app y volver | El orden nuevo se mantiene | Cumple. También se conservó la sesión |
| 8 | Escribir una nota en una parada, quitarla y tocar "Deshacer" | Vuelve a su sitio con su nota | Cumple |
| 9 | Marcar visitado y eliminar el itinerario | El avance cambia; pide confirmación y vuelve a la agenda | Cumple |

## Recorrido de un itinerario en el mapa

Se probó el mismo día, con un itinerario de dos paradas.

| Qué hacer | Qué se debe ver | Resultado |
|---|---|---|
| "Ver el recorrido en el mapa" | Solo las paradas del itinerario, numeradas y unidas por una línea en orden de visita | Cumple |
| Tocar un número | Tarjeta "Parada 1 · …" con "Ver ficha" | Cumple |
| Tocar "Lista" | Las mismas paradas, en orden de visita | Cumple |

No se probó una parada sin ubicación publicada.

## Observaciones de la prueba manual

La app no se cerró sola en ningún paso. Quedan por corregir:

1. **El teclado tapa la contraseña y "Ingresar" en Iniciar sesión.** Con el teclado abierto la pantalla no se desplaza hasta el campo. Se puede entrar con la tecla ✓ del teclado o cerrándolo.
2. **"Nuevo itinerario" no tiene nombre para los lectores de pantalla.** El botón se ve bien, pero su texto no llega a TalkBack (`TripsScreen.kt`, ícono con `contentDescription = null`).

El emulador con API 37.2 se congeló una vez y hubo que reiniciarlo; los pasos del mapa se completaron después del reinicio.

## Privacidad (RNF-06)

La ubicación se pide solo cuando la persona toca "Usar mi ubicación", se usa dentro del teléfono para calcular distancias y **no se envía al servidor** (no hay ninguna ruta que la reciba). Si se niega el permiso, el mapa y la lista siguen funcionando.
