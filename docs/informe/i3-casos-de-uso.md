# Informe · Casos de uso de I3 (mapa e itinerarios)

Responsable: Jhonatan Parillo Umiña (I3). Desarrolla los requisitos RF-05 a RF-08. En el informe final, los itinerarios aparecen agrupados en CU-04; aquí se separan en CU-04.1 a CU-04.5. CU-08 y CU-09 son del mapa y se agregan a la figura de casos de uso.

```mermaid
flowchart LR
  V([Visitante])
  U([Usuario registrado])
  A([Android: GPS y permisos])
  O([OpenStreetMap])
  V --- C8[CU-08 Ver los lugares en el mapa]
  V --- C9[CU-09 Ver distancias desde mi ubicación]
  U --- C41[CU-04.1 Crear un itinerario]
  U --- C42[CU-04.2 Agregar un lugar]
  U --- C43[CU-04.3 Organizar el recorrido]
  U --- C44[CU-04.4 Escribir notas]
  U --- C45[CU-04.5 Editar o eliminar un itinerario]
  C8 --- O
  C9 --- A
```

El usuario registrado también puede hacer lo del visitante.

## CU-08 · Ver los lugares en el mapa (RF-05)

| | |
|---|---|
| **Actor** | Visitante o usuario registrado |
| **Precondición** | El servidor está disponible |
| **Flujo principal** | 1. El actor abre la pestaña Mapa.<br>2. La app pide los lugares publicados y muestra un marcador por lugar, con el ícono de su categoría.<br>3. El actor filtra por atractivos o negocios.<br>4. Toca un marcador y ve su tarjeta.<br>5. Toca «Ver ficha» y se abre el lugar. |
| **Alternativas** | 2a. Varios lugares se enciman: se muestra un círculo con la cantidad; al tocarlo, el mapa se acerca.<br>3a. El actor toca «Lista» y ve los mismos lugares como lista.<br>1a. El actor toca «Ver ubicación» en una ficha: el mapa abre centrado en ese lugar y desde ahí vuelve a la ficha. |
| **Excepciones** | 2b. No hay red: mensaje y «Reintentar».<br>1b. El lugar de la ficha no tiene ubicación publicada: se avisa y se ve el mapa de la ciudad.<br>2c. No cargan las teselas de OpenStreetMap: el fondo queda gris y los marcadores siguen funcionando. |
| **Postcondición** | La vista del mapa se conserva al volver. |

## CU-09 · Ver distancias desde mi ubicación (RF-06, CA-03)

| | |
|---|---|
| **Actor** | Visitante o usuario registrado. Actor secundario: Android |
| **Precondición** | El mapa está abierto |
| **Flujo principal** | 1. El actor toca «Usar mi ubicación».<br>2. Android pide el permiso y el actor acepta.<br>3. La app muestra su posición, calcula las distancias en el teléfono y ordena la lista por cercanía. |
| **Alternativas** | 1a. El permiso ya estaba dado: la app busca la posición sin preguntar.<br>3a. El actor está a más de 200 km de Puno: se avisa y el mapa se queda en la ciudad. |
| **Excepciones** | 2a. Niega el permiso: se explica y puede volver a darlo.<br>2b. El permiso quedó bloqueado: «Abrir Ajustes»; al volver con el permiso dado, la app lo ubica.<br>3b. La ubicación está apagada: «Encender ubicación».<br>3c. No llega señal: «Reintentar». |
| **Postcondición** | La posición no se envía al servidor ni se guarda. |

## CU-04.1 · Crear un itinerario (RF-07, CA-04)

| | |
|---|---|
| **Actor** | Usuario registrado |
| **Precondición** | Inició sesión |
| **Flujo principal** | 1. Abre Itinerarios y toca «Nuevo itinerario».<br>2. Escribe el nombre, elige la fecha y, si quiere, agrega notas.<br>3. Toca «Guardar».<br>4. El servidor lo guarda a su nombre y la app abre el detalle vacío. |
| **Excepciones** | 3a. Nombre de menos de 3 o más de 100 letras, fecha de hace más de un año o notas de más de 500: se marca el campo.<br>4a. Falla la red: se avisa y lo escrito se conserva. |
| **Postcondición** | El itinerario aparece en la agenda, en su fecha. |

## CU-04.2 · Agregar un lugar a un itinerario (RF-08, CA-04)

| | |
|---|---|
| **Actor** | Usuario registrado |
| **Precondición** | El lugar está publicado |
| **Flujo principal** | 1. Desde la tarjeta del mapa o la ficha, toca agregar.<br>2. Elige uno de sus itinerarios.<br>3. El servidor lo pone al final del recorrido y la app confirma. |
| **Alternativas** | 2a. Elige «Crear uno nuevo»: escribe nombre y fecha, y el lugar queda como primera parada. |
| **Excepciones** | 1a. No inició sesión: la app lo invita a entrar.<br>2b. No cargan los itinerarios: «Reintentar».<br>3a. El lugar ya estaba: se avisa y no se repite. |
| **Postcondición** | El recorrido tiene una parada más. |

## CU-04.3 · Organizar el recorrido (RF-08, CA-04)

| | |
|---|---|
| **Actor** | Usuario registrado |
| **Precondición** | El itinerario es suyo y tiene paradas |
| **Flujo principal** | 1. Abre el itinerario.<br>2. Sube o baja una parada; el servidor guarda el orden completo.<br>3. Marca los lugares visitados; el avance se actualiza. |
| **Alternativas** | 2a. Quita una parada: las demás se renumeran. Con «Deshacer» vuelve a su sitio, con su nota y su marca. |
| **Excepciones** | 2b. Falla la red: se avisa y se conserva lo que se veía.<br>2c. El lugar dejó de estar publicado: se puede quitar, pero no volver a agregar. |
| **Postcondición** | El orden y las marcas se ven en cualquier teléfono con esa cuenta. |

## CU-04.4 · Escribir notas (RF-07)

| | |
|---|---|
| **Actor** | Usuario registrado |
| **Precondición** | El itinerario es suyo |
| **Flujo principal** | 1. Toca las notas del itinerario, o «Agregar nota» en una parada.<br>2. Escribe y guarda.<br>3. La nota queda a la vista en el detalle. |
| **Alternativas** | 2a. Deja la nota vacía y guarda: se borra. |
| **Excepciones** | 2b. Más de 500 letras en el itinerario o 300 en una parada: se avisa y no se envía.<br>2c. Falla la red: se avisa y lo escrito se conserva. |
| **Postcondición** | La nota queda guardada en el servidor. |

## CU-04.5 · Editar o eliminar un itinerario (RF-07)

| | |
|---|---|
| **Actor** | Usuario registrado |
| **Precondición** | El itinerario es suyo |
| **Flujo principal** | 1. En el detalle abre el menú y elige «Editar» o «Eliminar».<br>2. Al editar, cambia nombre, fecha o notas y guarda.<br>3. Al eliminar, confirma; la app vuelve a la agenda. |
| **Alternativas** | 3a. Elige «Conservar»: no se borra nada. |
| **Excepciones** | 2a. Datos inválidos: se marca el campo.<br>El itinerario es de otra persona: el servidor responde 404 (CA-07). |
| **Postcondición** | Un itinerario eliminado se borra con sus paradas y no se puede recuperar. |
