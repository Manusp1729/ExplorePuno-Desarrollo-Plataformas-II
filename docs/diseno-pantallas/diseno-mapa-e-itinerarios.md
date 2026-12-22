# Diseño de pantallas · Mapa e itinerarios (I3)

Responsable: Jhonatan Parillo Umiña (I3). Cubre las pantallas P-07 a P-10 y describe lo que hace la app hoy.

Las imágenes de [`pantallas/`](pantallas) se dibujaron en la PC a partir del código de la app, con datos demo y teselas reales de OpenStreetMap. No son capturas de un celular. Las fotos que aparecen son de esos mismos lugares, pero no siempre son las que carga el catálogo; los lugares que ahí salen con ilustración pueden tener foto en la app.

## 1. Idea

El mapa y los itinerarios son la parte del viaje: elegir a dónde ir y ordenar el día. El diseño toma tres cosas de Puno y las usa con medida:

| De Puno | En la app |
|---|---|
| El lago Titicaca | Verde azulado como color principal: botones, avance, enlaces |
| La tierra y las chullpas | Terracota para los días de la agenda y los negocios; arena para las notas |
| Los tejidos del Altiplano | Una franja delgada de rombos bajo la portada y en los estados vacíos |

Las fotos de los lugares y las ilustraciones por categoría de ExplorePuno ponen el resto del color. No hay degradados ni fondos decorativos.

Usa los colores del tema de ExplorePuno, así que también respeta la opción "Colores del teléfono". `TravelTheme` agrega solo en estas pantallas la letra de los títulos, las formas y la tarjeta blanca. El tema global no cambió.

## 2. Colores

| Uso | Claro | Oscuro |
|---|---|---|
| Principal (lago) | `#006A67` | `#80D5D0` |
| Secundario (terracota) | `#9C432D` | `#FFB5A1` |
| Notas (arena) | `#F4E7C8` | `#5A513C` |
| Fondo | `#F5FBF9` | `#0E1615` |
| Tarjeta | `#FFFFFF` | `#151E1C` |

La app sigue el modo claro u oscuro elegido en Perfil.

## 3. Letra

- **Títulos:** Alegreya, una letra con serifa hecha en Latinoamérica (Huerta Tipográfica). Se usa en nombres de lugares, itinerarios, meses y días.
- **Texto:** la letra del sistema, que ya respeta el tamaño elegido por la persona. Se revisó con letra al 130 %.

## 4. Íconos y marcadores

Cada categoría tiene ícono y color. El mapa, la lista, la tarjeta y el recorrido usan los mismos.

| Categoría | Ícono | Color |
|---|---|---|
| Naturaleza y lago | Olas | `#2B6C8A` |
| Arqueología | Chullpa (dibujo propio) | `#80601F` |
| Iglesias y arquitectura | Iglesia | `#6B4A6E` |
| Museos y cultura | Museo | `#4A5F8A` |
| Miradores | Cerros | `#4A6E3E` |
| Turismo vivencial | Personas | `#A23B4A` |
| Restaurante, hospedaje, transporte y servicio turístico | Uno por tipo | Terracota |

- El marcador elegido crece y queda encima de los demás.
- Los lugares muy juntos forman un círculo con la cantidad. Al tocarlo, el mapa se acerca.
- La posición de la persona es un punto azul con halo, que no se confunde con un lugar.

## 5. Bocetos

Son bocetos digitales de baja fidelidad. Si el docente pide bocetos a mano, sirven de guía para dibujarlos.

| Pantalla | Boceto |
|---|---|
| P-07 Mapa | ![Boceto del mapa](bocetos/p07-mapa.svg) |
| P-08 Agenda | ![Boceto de la agenda](bocetos/p08-agenda.svg) |
| P-09 Detalle | ![Boceto del detalle](bocetos/p09-detalle.svg) |
| P-10 Agregar | ![Boceto de agregar](bocetos/p10-agregar.svg) |

## 6. Pantallas

### P-07 · Mapa

| Al entrar | Lugar elegido | Desde la ficha | Permiso bloqueado | Lista |
|---|---|---|---|---|
| ![Mapa al entrar](pantallas/mapa-inicio.jpg) | ![Lugar elegido](pantallas/mapa-lugar.jpg) | ![Mapa abierto desde la ficha](pantallas/mapa-desde-ficha.jpg) | ![Permiso bloqueado](pantallas/mapa-permiso-bloqueado.jpg) | ![Lista](pantallas/mapa-lista.jpg) |

- Los controles flotan sobre el mapa: filtros arriba, crédito, Lista y Mi ubicación abajo. No hay botones + y −; se acerca con dos dedos o doble toque.
- "Ver ubicación", en la ficha, abre este mismo mapa centrado en el lugar. Desde ahí se vuelve a la ficha.
- El aviso de ubicación aparece solo cuando hace falta y se puede cerrar.
- La vista del mapa se conserva al pasar a la lista, abrir una ficha o cambiar de pestaña.

### P-08 · Agenda

| Con itinerarios | Modo oscuro, letra al 130 % | Vacía | Sin sesión |
|---|---|---|---|
| ![Agenda](pantallas/agenda.jpg) | ![Agenda en oscuro](pantallas/agenda-oscuro.jpg) | ![Agenda vacía](pantallas/agenda-vacia.jpg) | ![Visitante](pantallas/agenda-visitante.jpg) |

- El día va a la izquierda, como en una agenda de papel. El próximo viaje lleva la foto grande.
- Los viajes pasados van en "Anteriores", del más reciente al más antiguo.

### P-09 · Detalle

| Recorrido | Editar | Eliminar |
|---|---|---|
| ![Detalle](pantallas/detalle.jpg) | ![Editar](pantallas/editar.jpg) | ![Eliminar](pantallas/eliminar.jpg) |

- Los números sobre la línea son el orden del recorrido; un lugar visitado cambia el número por un visto.
- Entre dos paradas se muestra la distancia **en línea recta**. La app no calcula rutas por carretera.
- **Ver el recorrido en el mapa** abre el mismo mapa con solo las paradas, numeradas como en el detalle y unidas por una línea recta en orden. Los filtros se cambian por el nombre del itinerario. Ver [16-recorrido-en-el-mapa.png](16-recorrido-en-el-mapa.png).
- Quitar una parada se puede deshacer; eliminar el itinerario pide confirmación porque no se puede deshacer.

### P-10 · Agregar a un itinerario

![Agregar a un itinerario](pantallas/agregar.jpg)

- Se abre desde la tarjeta del mapa y desde la ficha del lugar.
- Permite crear un itinerario ahí mismo, con ese lugar como primera parada.

## 7. Estados

| Estado | Qué se ve |
|---|---|
| Cargando | Indicador con texto. Si ya había datos, se quedan en pantalla mientras llega lo nuevo |
| Vacío | Qué falta y un botón para resolverlo |
| Sin sesión | Invitación a entrar, sin bloquear el mapa ni la lista |
| Error de red | Mensaje en español y Reintentar; un cambio que falla no borra lo que se veía |
| Lugar sin foto | La ilustración de su categoría, igual que en Explorar |
| Lugar sin ubicación publicada | Se avisa sobre el mapa al abrirlo desde la ficha |
| Lugar que ya no está publicado | Se avisa en la parada; se puede quitar, pero no abrir |

## 8. Accesibilidad (RNF-02)

- Subir y bajar paradas con botones: arrastrar no funciona bien con TalkBack.
- Los botones de ícono tienen descripción ("Subir Isla Taquile") y la fecha se lee completa.
- Los avisos de ubicación y los errores se anuncian solos.
- El botón Lista da la misma información que el mapa.
- **Pendiente:** revisar con TalkBack en un celular.

## 9. Movimiento

La tarjeta del mapa sube desde abajo, las paradas se deslizan al reordenar y las fotos aparecen con una transición corta. No hay otras animaciones.

## 10. Créditos

Ver [`../licencias/creditos.md`](../licencias/creditos.md).
