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

Resultado en el entorno de Claude (21/12/2026): `npm test`, 45 de 45 pruebas pasan, de las cuales 17 son de I2 y la tabla de CA-07 incluye 8 rutas de I2.

## RNF-03 · Tiempo de `GET /lugares`

La meta es menos de 1 s en la red local. La prueba `RNF-03` de `catalogo.test.js` falla si se pasa.

| Dónde | Datos | Medición | Resultado |
|---|---|---|---|
| Entorno de Claude, PostgreSQL 16 local, 10 llamadas con `curl` | 14 lugares, página de 20 | mediana 2 ms, máximo 12 ms | Cumple |
| PC de Manuel por Wi-Fi, desde el celular o el emulador | 14 lugares | _anotar_ | _anotar_ |

Para medir en tu PC (PowerShell, con el backend encendido):

```
Measure-Command { Invoke-WebRequest http://localhost:3000/api/v1/lugares -UseBasicParsing } | Select-Object TotalMilliseconds
```

## Capturas en la app

Faltan las capturas de Explorar con un filtro, la Ficha de un negocio demo y Mis negocios con una solicitud pendiente. Se guardan en `docs/06-pruebas/capturas/`.
