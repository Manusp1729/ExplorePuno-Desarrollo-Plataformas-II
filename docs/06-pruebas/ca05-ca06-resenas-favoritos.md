# CA-05, CA-06 y CA-08 (moderación) · Reseñas, favoritos y recomendaciones (I4)

Parte de Alain (I4). Prueba automática del backend: `backend/tests/resenas-favoritos.test.js` (`npm test`). Las filas de I4 en la tabla de CA-07 están en `backend/tests/ca07-control-de-acceso.test.js`.

## Backend: qué se prueba

| Criterio | Prueba | Resultado esperado |
|---|---|---|
| CA-06 Reseña válida | turista2 califica Amantaní con 5 y un comentario | 201; promedio 5 con 1 reseña, también en `GET /lugares/{id}` y en la lista de Explorar |
| CA-06 Reseña inválida | Calificación 0, 6 o 3.5; comentario de 2 letras o sin comentario | 400 con el campo que falla; no se guarda nada |
| RF-10 Anti-duplicado | La misma persona califica otra vez el mismo lugar | 409 `RESENA_REPETIDA` |
| RF-11 Promedio | Uros con dos reseñas demo (5 y 4) | 4.5 con 2 reseñas; el correo del autor nunca aparece |
| RF-11 Desglose por estrellas | `distribucion` en `GET /lugares/{id}/resenas` de Uros, antes y después de ocultar una reseña | Una de 5 y una de 4, y las demás claves en 0; la reseña oculta deja de contar |
| RF-10 Editar y borrar la propia | `PATCH` y `DELETE /resenas/{id}` como autor | El promedio pasa a 3 y luego a "sin reseñas" |
| CA-07 Reseña ajena | turista intenta cambiar o borrar la de turista2 | 403 y la reseña no cambia |
| Reglas de negocio | El responsable califica su propio restaurante; alguien califica el café oculto | 403; 404 |
| CA-08 Moderación | Admin oculta una reseña sin motivo y con motivo; luego la vuelve a mostrar | 400 sin motivo; con motivo sale del promedio (Uros pasa a 5 con 1), su autor ve el motivo y queda `OCULTAR_RESENA` en auditoría con antes y después; al mostrarla vuelve a 4.5 |
| RF-12 Recomendaciones | turista (favoritos demo Sillustani y Taquile) y visitante | Con sesión: Cutimbo y Amantaní por "misma categoría que un favorito", nunca algo ya guardado; sin sesión empieza por la regla POPULAR (Sillustani, "5.0 de 5 con 1 reseña"); nunca un lugar oculto; las cuatro reglas llegan en `reglas` |
| CA-05 Favoritos | Guardar, repetir, guardar uno oculto, cerrar sesión y volver a entrar | 201, 200, 404; con la sesión nueva siguen los 3 favoritos (están en el servidor); turista2 no ve los de turista; quitar dos veces da 204 |

Resultado en el entorno local de pruebas (21/12/2026): `npm test`, 56 de 56 pruebas pasan, de las cuales 6 son de I4, y la tabla de CA-07 incluye 7 rutas de I4.

## En la app

Pruebas automáticas (`cd app` y `gradlew.bat :app:testDebugUnitTest`):

| Archivo | Qué comprueba |
|---|---|
| `PlaceReviewsViewModelTest` (5) | Promedio y lista sin sesión; CA-06: una reseña inválida no se envía y una válida actualiza el promedio; editar abre el formulario lleno y borrar la quita; una repetida muestra el mensaje del servidor; sin red, error recuperable |
| `FavoritesViewModelTest` (6) | Sin sesión hay recomendaciones pero no favoritos; CA-05: los favoritos vienen del servidor y quitar uno actualiza la lista; al volver a la pestaña aparece lo guardado en la ficha y, sin red, la lista no se pierde; si quitar falla, la lista queda igual; con permiso la cercanía se calcula en el teléfono y se puede ordenar; la estrella de la ficha guarda y quita |
| `CommunityRepositoryImplTest` (4) | Rutas, métodos y cuerpos de `/lugares/{id}/resenas`, `/resenas`, `/favoritos` y `/recomendaciones`; reseña con calificación inválida descartada; 409 de una repetida; regla desconocida descartada |

Resultado en el entorno local de pruebas (21/12/2026): 105 de 106 pruebas pasan. La que falla es `RoamReadyPreferencesDataSourceTest`, que ya fallaba antes en Windows (DataStore no puede renombrar su archivo temporal) y pasa en Linux.

## A mano, en el celular o el emulador

| Paso | Qué hacer | Qué se debe ver | Resultado |
|---|---|---|---|
| 1 | Sin sesión, abrir la ficha de Uros | "★ 4.5 (2)" y dos reseñas demo; botón "Inicia sesión para dejar tu reseña" | ✅ Cumple [evidencia](evidencias/02-ficha-resenas-visitante.png) |
| 2 | Entrar como `turista2@explorepuno.pe`, abrir Isla Amantaní, "Escribir una reseña", tocar Publicar sin elegir estrellas | "Elige de 1 a 5 estrellas" y no se envía (CA-06 inválida) | ✅ Cumple. También avisa del comentario corto. Se usó la cuenta turista [evidencia](evidencias/18-resena-invalida.png) |
| 3 | Elegir 4 estrellas, escribir un comentario y Publicar | "Gracias, tu reseña ya se publicó." y el promedio cambia (CA-06 válida) | ✅ Cumple. Pasó de "Sin reseñas aún" a "★ 4.0 (1)" [evidencia](evidencias/19-resena-publicada.png) |
| 4 | Editar y luego Borrar la reseña | El promedio se actualiza cada vez | No se hizo a mano; lo cubren las pruebas automáticas (PlaceReviewsViewModelTest y resenas-favoritos.test.js) |
| 5 | En la ficha, "☆ Guardar en favoritos"; cerrar la app por completo y volver a abrir Favoritos | El lugar sigue en la lista (CA-05) | ✅ Cumple. Isla Amantaní sigue en Favoritos tras force-stop [evidencia](evidencias/20-favoritos-tras-reiniciar.png) |
| 6 | En Favoritos, "¿Cómo se eligen?" | Las cuatro reglas, incluida la de cercanía en el teléfono | Se vieron las recomendaciones con sus reglas (Por tus favoritos, Popular, Del catálogo) y la distancia [evidencia](evidencias/21-recomendaciones.png); el diálogo de reglas no se abrió a mano |
| 7 | En Swagger (`/docs`) como admin: `PATCH /admin/resenas/{id}` con `estado: OCULTA` y un motivo | La reseña desaparece de la ficha y el promedio cambia; su autor ve el motivo (CA-08) | No se hizo a mano; lo cubre resenas-favoritos.test.js (ocultar con motivo, auditoría y promedio) |
| 8 | Con sesión, abrir Favoritos, entrar a un lugar recomendado, "☆ Guardar en favoritos" y volver atrás | El lugar ya aparece en Mis favoritos, sin reiniciar la app | Pendiente |
| 9 | Abrir la ficha de Uros y bajar a Reseñas | Bajo "★ 4.5 (2)", cinco barras: 5 ★ con 1, 4 ★ con 1 y el resto en 0 | Pendiente |
| 10 | En la ficha de Uros, tocar "Peores" y luego "4 ★" | Primero la reseña de 4 estrellas; con el filtro queda solo esa y el promedio sigue en 4.5 | Pendiente |
| 11 | Mirar las reseñas de Uros | Cada una con la inicial del autor y su fecha; arriba, el promedio grande junto a las barras | Pendiente |
| 12 | Cerrar sesión con favoritos guardados, activar el modo avión tras entrar con otra cuenta y abrir la ficha de un favorito de la primera | No aparece "★ En favoritos" de la cuenta anterior | Pendiente |
| 13 | Abrir Favoritos y bajar a Recomendados para ti | Cada tarjeta con su miniatura y la regla como etiqueta, que no responde al toque | Pendiente |

## Privacidad (RNF-06)

La regla de cercanía de las recomendaciones se calcula en el teléfono, solo si la persona ya dio permiso de ubicación en el Mapa. La pestaña Favoritos no pide el permiso y la posición no viaja al servidor.
