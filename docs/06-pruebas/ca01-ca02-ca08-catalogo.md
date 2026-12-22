# CA-01, CA-02 y CA-08 · Catálogo (I2)

Responsable: Manuel (I2). Prueba automática: `backend/tests/catalogo.test.js` (`npm test`). Las filas de I2 en la tabla de CA-07 están en `backend/tests/ca07-control-de-acceso.test.js`.

## Qué se prueba

| Criterio | Prueba | Resultado esperado |
|---|---|---|
| CA-01 Explorar y abrir detalle | `GET /lugares` sin sesión y luego `GET /lugares/{id}` | Lista paginada de 20 con los 14 lugares publicados; la ficha trae descripción, recomendaciones, horario, contacto, imágenes y fuente |
| CA-01 Solo lo publicado | Café demo en estado OCULTO; `GET /lugares/999999` | No sale en la lista; su ficha y un id inexistente responden 404 |
| CA-02 Búsqueda | `?q=AMANTANI` y `?q=zzzz-no-existe` | Encuentra "Isla Amantaní" sin importar tildes ni mayúsculas; sin resultados devuelve lista vacía |
| CA-02 Filtros | `?tipo=NEGOCIO`, `?categoria=arqueologia` (o su id) y los tres juntos | 4 negocios; Sillustani y Cutimbo; solo Taquile |
| CA-02 Cargar más | `?tamano=5&pagina=1, 2, 3` | Se recorren los 14 lugares sin repetir ninguno |
| RF-13 Responsable | `GET /negocios/mios` y `POST /negocios/{id}/solicitudes` como responsable demo | Ve solo su restaurante; la solicitud queda PENDIENTE y la ficha pública no cambia; una segunda solicitud responde 409 |
| Negocio ajeno | El responsable pide un cambio en el hostal demo | 403 y no se guarda nada; un atractivo o un id inexistente responden 404 |
| CA-08 Admin actualiza | `PATCH /admin/lugares/{id}` como admin, turista y visitante | Admin 200 y la ficha pública ya lo muestra; turista 403; visitante 401; queda en auditoría con antes y después |
| CA-08 Publicar u ocultar | `PATCH` con `estado: OCULTO` y luego `PUBLICADO` | Sale de Explorar y vuelve; auditoría `ESTADO_LUGAR_OCULTO` |
| CA-08 Aprobar solicitud | `PATCH /admin/solicitudes/{id}` con APROBAR y con RECHAZAR | Aprobar cambia la ficha en la misma transacción; rechazar sin motivo es 400; con motivo, el responsable lo ve en Mis negocios |

Resultado en el entorno local de pruebas (21/12/2026): `npm test`, 45 de 45 pruebas pasan, de las cuales 17 son de I2 y la tabla de CA-07 incluye 8 rutas de I2.

## RNF-03 · Tiempo de `GET /lugares`

La meta es menos de 1 s en la red local. La prueba `RNF-03` de `catalogo.test.js` falla si se pasa.

| Dónde | Datos | Medición | Resultado |
|---|---|---|---|
| Entorno local de pruebas, PostgreSQL 16 local, 10 llamadas con `curl` | 14 lugares, página de 20 | mediana 2 ms, máximo 12 ms | Cumple |
| PC de Manuel por Wi-Fi, desde el celular o el emulador | 14 lugares | _anotar_ | _anotar_ |

Para medir en tu PC (PowerShell, con el backend encendido):

```
Measure-Command { Invoke-WebRequest http://localhost:3000/api/v1/lugares -UseBasicParsing } | Select-Object TotalMilliseconds
```

## En la app

Pruebas automáticas (`cd app` y `gradlew.bat :app:testDebugUnitTest`):

| Archivo | Qué comprueba |
|---|---|
| `CatalogRepositoryImplTest` | La app arma bien `/lugares?q=&tipo=&categoria=&pagina=&tamano=`, no manda filtros vacíos, descarta un lugar sin datos mínimos, muestra el 404 de un lugar oculto con el mensaje del servidor, lee Mis negocios con sus solicitudes y envía solo los campos que cambian (409 si ya hay una pendiente) |
| `CatalogViewModelTest` | Explorar: primera página de 20 y Cargar más sin repetir (CA-02), la búsqueda espera 400 ms a que se deje de escribir, sin resultados muestra el estado vacío, el filtro de tipo quita una categoría de otro tipo, sin red muestra el error en español y Reintentar vuelve a cargar (RF-15, CA-09) |
| `MyBusinessesViewModelTest` | Mis negocios: estado vacío sin negocios, solo viaja el campo cambiado, sin cambios no se envía nada y el error de campo del servidor se muestra debajo del campo |

Prueba manual con el backend encendido y el emulador:

| Paso | Resultado esperado |
|---|---|
| Entrar como visitante y abrir Explorar | Lista de 14 lugares publicados con "Dato de demostración" |
| Escribir `amantani` | Aparece "Isla Amantaní" |
| Elegir Negocios y luego una categoría | Solo los negocios de esa categoría |
| Tocar una tarjeta | Ficha con descripción, recomendaciones, horario, contacto, fotos y fuente |
| Apagar el backend y pulsar Reintentar | Mensaje "No se pudo conectar con el servidor", la app no se cierra |
| Entrar como `responsable@explorepuno.pe` → Perfil → Mis negocios | Se ve su restaurante; "Pedir un cambio" envía la solicitud y queda Pendiente |
| Como admin en `/docs`, aprobar la solicitud y volver a la ficha | La ficha ya muestra el cambio (CA-08) |

## Capturas en la app

Faltan las capturas de Explorar con un filtro, la Ficha de un negocio demo y Mis negocios con una solicitud pendiente. Se guardan en `docs/06-pruebas/capturas/`.

## CA-08 desde la app: panel de administración

Desde el 22/12/2026 el administrador ya no necesita `/docs`: en **Perfil → Administración** (solo aparece con rol ADMIN) hay cuatro pestañas que usan las rutas `/admin/*` que ya existían. Código en `app/.../feature/administracion/` (`AdminScreen.kt`, `AdminViewModels.kt`), `core/network/AdminApi.kt` y `data/repository/AdminRepositoryImpl.kt`. Pruebas unitarias: `AdminViewModelsTest` (14).

Prueba manual del 22/12/2026, emulador Pixel 7 con el backend local y los datos demo recién cargados:

| Paso | Esperado | Resultado | Captura |
|---|---|---|---|
| Entrar como `admin@explorepuno.pe` → Perfil | Aparece "Administración" | Pasa | `admin-01-perfil.png` |
| Abrir Administración | Pestañas Usuarios, Reseñas, Solicitudes, Catálogo; lista de usuarios con rol y estado | Pasa | `admin-02-usuarios.png` |
| Pulsar "Desactivar" sobre la propia cuenta | El servidor lo impide (409) y la app muestra el motivo | Pasa: "Un administrador no puede quitarse su propio rol ni desactivar su propia cuenta" | `admin-03-autoproteccion.png` |
| "Clave temporal" a Turista Demo → Generar | Pide confirmación y muestra la clave una sola vez | Pasa (la captura no se sube porque contiene la clave) | — |
| Reseñas → "Ocultar" sin motivo | No se envía: "Escribe el motivo (al menos 5 caracteres)" | Pasa | `admin-05-resenas.png`, `admin-06-motivo-vacio.png` |
| Escribir un motivo y confirmar | La reseña queda "Oculta: <motivo>" con botón "Volver a mostrar" | Pasa | `admin-08-resena-oculta.png` |
| Responsable envía una solicitud (horario y teléfono) → Solicitudes | Al volver a la pestaña aparece con los campos en español | Pasa | `admin-09-solicitudes.png` |
| Aprobar | "Cambios aplicados…", la lista queda vacía y `GET /lugares/11` ya trae el horario y teléfono nuevos | Pasa | `admin-10-aprobada.png` |
| Catálogo → "Ocultar" en Islas flotantes de los Uros | `GET /lugares` pasa de 14 a 13; "Publicar" lo devuelve a 14 | Pasa | `admin-11-catalogo.png`, `admin-12-lugar-oculto.png` |
| Entrar como `turista2@explorepuno.pe` → Perfil | No aparece "Administración"; `GET /admin/usuarios` con su token responde 403 | Pasa | `admin-13-turista-sin-panel.png` |
