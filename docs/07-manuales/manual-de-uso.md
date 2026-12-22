# Manual de uso de ExplorePuno

Guía breve para usar la app. Para instalarla y levantar el backend, mira el [manual de instalación](manual-de-instalacion.md). Las capturas de cada pantalla están en [`../diseno-pantallas/`](../diseno-pantallas/).

## Requisitos y permisos

- Android 8.0 o superior (`minSdk 26`). Probada en el emulador Pixel 7 con Android 15.
- Conexión con el backend de ExplorePuno. Sin conexión, la app muestra un aviso con **Reintentar** y no se cierra.
- **Internet**: para pedir los datos al backend y cargar el mapa y las fotos.
- **Ubicación (opcional)**: solo se pide al tocar **Usar mi ubicación** en el mapa. Sirve para mostrar a qué distancia está cada lugar. La ubicación se usa en el teléfono y no se envía al servidor. Si la niegas, el mapa y la lista siguen funcionando sin distancias.

## Cuentas de demostración

Todas usan la clave `ExplorePuno2026`. Son datos de prueba marcados como demo en la base.

| Correo | Rol | Para qué sirve |
|---|---|---|
| admin@explorepuno.pe | Administrador | Panel de administración |
| turista@explorepuno.pe | Usuario registrado | Itinerarios, favoritos y reseñas |
| turista2@explorepuno.pe | Usuario registrado | Probar que no se ven datos de otra persona |
| responsable@explorepuno.pe | Responsable de negocio | Pedir cambios en "Restaurante La Totora (demo)" |

## 1. Entrar a la app

- **Seguir como visitante**: explora el catálogo, las fichas, las reseñas y el mapa sin cuenta. No puedes publicar nada.
- **Crear una cuenta**: nombre, correo y contraseña (mínimo 8 caracteres, con letras y números). La contraseña se repite para confirmarla.
- **Ingresar**: correo y contraseña. Si los datos no coinciden, aparece "Correo o contraseña incorrectos".
- **Olvidé mi contraseña**: el administrador asigna una clave temporal desde **Administración → Usuarios** y te la entrega. Al entrar con ella, la app te lleva a **Perfil** para que elijas una nueva. Las sesiones anteriores se cierran.

## 2. Explorar y buscar (pestaña Explorar)

1. Escribe en la búsqueda un nombre o distrito. No importa si pones tildes ("amantani" encuentra "Amantaní").
2. Filtra por tipo (**Atractivos** o **Negocios**) y por categoría.
3. Toca una tarjeta para abrir la **ficha**: fotos con su crédito, descripción, recomendaciones prácticas, horario, dirección, contacto (negocios), ubicación y reseñas.

## 3. Mapa (pestaña Mapa)

- Los marcadores muestran los lugares publicados. Toca uno para ver su nombre y **Ver ficha**.
- Filtra por **Todos**, **Atractivos** o **Negocios**.
- **Ver lista** muestra los mismos lugares como lista (más cómoda con lector de pantalla).
- **Usar mi ubicación** pide el permiso. Si lo concedes, verás tu posición y "A 340 m de ti" en cada lugar. Si lo niegas, la app lo indica y sigue funcionando.
- **Desde una ficha**, **Ver ubicación** abre este mismo mapa centrado en el lugar, con su marcador resaltado y su nombre en la tarjeta. **Volver a la ficha** (o la flecha ‹) regresa a la ficha tal como la dejaste. **Cómo llegar ↗**, junto a ese botón, abre la app de mapas del teléfono con la ruta hasta el lugar.

## 4. Itinerarios (pestaña Itinerarios, requiere cuenta)

1. **+ Nuevo**: nombre, fecha de la visita y notas opcionales (hasta 500 caracteres: qué llevar, horarios…).
2. Desde la ficha de un lugar, toca **Agregar a itinerario** y elige uno. Dentro de un itinerario, **+ Agregar lugares** te lleva a Explorar para buscarlos.
3. **Mis itinerarios** separa los **Próximos** de los **Ya realizados** y dice cuánto falta («Hoy», «En 5 días»).
4. Al abrir uno ves el **resumen**: fecha, número de paradas, distritos de destino, distancia total **en línea recta** entre paradas, cuántas visitaste y tus notas.
5. El **Recorrido** muestra las paradas numeradas con su foto y categoría, y la distancia en línea recta hasta la siguiente. **↑** / **↓** cambian el orden, **Quitar** retira la parada (pide confirmación), **Visitado** la marca. Toca una parada para abrir su ficha.
6. **Ver en el mapa** abre el mapa de ExplorePuno solo con esas paradas, numeradas y unidas en orden de visita.
7. **Editar** cambia nombre, fecha o notas. **Eliminar** borra el itinerario con sus paradas, después de confirmar.

Las distancias son en línea recta con las coordenadas de cada lugar: el camino a pie o en vehículo puede ser más largo. La app no estima duraciones porque no usa un servicio de rutas.

## 5. Favoritos y recomendaciones (pestaña Favoritos, requiere cuenta)

- En la ficha, **☆ Guardar en favoritos** guarda el lugar; tócalo otra vez para quitarlo. Los favoritos se guardan en el servidor y siguen ahí al cerrar la app o cambiar de teléfono.
- **Recomendados para ti** muestra lugares que no tienes en favoritos, con el motivo: misma categoría que tus favoritos, cercanía (si diste tu ubicación) o buena calificación. **¿Cómo se eligen?** explica las reglas.

## 6. Reseñas (en la ficha)

- **Escribir una reseña**: de 1 a 5 estrellas y un comentario opcional. Solo hay **una reseña por persona y lugar**; si ya tienes una, la puedes **editar** o **borrar**.
- Sin estrellas, la reseña no se envía y aparece el motivo.
- El promedio y la distribución de estrellas se actualizan al publicar.
- Si el administrador oculta tu reseña, verás el motivo en ella.

## 7. Mis negocios (responsable de negocio)

1. En **Perfil → Mis negocios** aparecen los negocios que el administrador te asignó.
2. **Pedir un cambio**: cambia teléfono, horario, sitio web o descripción. Los campos vacíos no se modifican.
3. El cambio queda **Pendiente de revisión** y no se publica hasta que el administrador lo aprueba. Solo puede haber una solicitud pendiente por negocio.

## 8. Administración (solo administrador)

En **Perfil → Administración** hay cuatro pestañas:

| Pestaña | Qué se hace |
|---|---|
| Usuarios | Cambiar rol, activar o desactivar cuentas, asignar clave temporal. El administrador no puede quitarse su propio rol. |
| Reseñas | Ocultar una reseña con motivo obligatorio, o volver a mostrarla. |
| Solicitudes | Aprobar o rechazar los cambios pedidos por los responsables. Al aprobar, los datos del negocio cambian. |
| Catálogo | Publicar u ocultar lugares. Un lugar oculto no aparece en Explorar ni en el mapa. |

Crear lugares nuevos, editar todos sus campos y asignar responsables se hace con la API (`POST/PATCH /api/v1/admin/lugares`, `/admin/lugares/{id}/responsables`) desde Swagger en `http://localhost:3000/docs`.

Cada acción de administración queda registrada en la tabla `auditoria` (quién, qué, sobre qué registro y cuándo). Para revisarla:

```sql
SELECT creado_en, usuario_id, accion, entidad, entidad_id, detalle
FROM auditoria ORDER BY id DESC LIMIT 20;
```

Ocultar un botón en la app no basta como control: el backend revisa el rol y la propiedad en cada petición. Por ejemplo, un turista recibe `403` en `/admin/...` y `404` al pedir el itinerario de otra persona.

## 9. Perfil y apariencia

- **Editar nombre** y **Cambiar contraseña** (pide la actual).
- **Modo oscuro**: interruptor para usar la app con fondo oscuro. La elección se guarda en el teléfono.
- **Colores del teléfono** (Android 12 o superior): usa los colores del fondo de pantalla en lugar de los colores de Puno. Viene apagado.
- **Cerrar sesión** revoca el token en el servidor.

## Problemas frecuentes

| Mensaje | Qué hacer |
|---|---|
| "No se pudo conectar con el servidor…" | Verifica que el backend esté encendido y que la URL de la app apunte a él (ver manual de instalación). Toca **Reintentar**. |
| "Tu sesión venció" | Vuelve a ingresar. El token dura 8 horas. |
| El mapa no muestra tu posición | En el emulador, fija una ubicación en *Extended controls → Location*. En un teléfono, activa la ubicación del sistema. |
| Una foto no carga | La ficha muestra la ilustración de la categoría en su lugar. Las fotos vienen de Wikimedia Commons y necesitan internet. |
