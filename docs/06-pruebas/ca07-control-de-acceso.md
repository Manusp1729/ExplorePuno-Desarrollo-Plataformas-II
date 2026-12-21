# CA-07 · Nadie modifica datos ajenos

Responsable: Gabriel (I1). Prueba automática: `backend/tests/ca07-control-de-acceso.test.js` (`npm test`).

## Cómo se controla el acceso

- **Sesión**: cada ruta protegida pasa por `sesion.autenticar`, que valida la firma del JWT, que no esté cerrado (`/auth/logout`) y que la cuenta siga activa. Sin token o con uno inválido responde **401**.
- **Rol**: `sesion.exigirRol('ADMIN')` lee el rol **de la base de datos** en cada solicitud, no del token. Un rol falso escrito en el token no sirve y un cambio de rol vale de inmediato. Con un rol que no alcanza responde **403**.
- **Propiedad**: las rutas del propio usuario (`/auth/perfil`, `/auth/clave`) no reciben un id: siempre actúan sobre el usuario del token. Los demás módulos filtran por `req.usuario.id` y responden **404** ante un id ajeno, para no revelar que existe.
- Ocultar botones en la app es solo comodidad: el control real lo hace el servidor.

## Rutas de I1

| Ruta | Rol exigido | Control de propiedad | Visitante | turista2 | Responsable | Admin |
|---|---|---|---|---|---|---|
| `POST /auth/registro` | Ninguno | Crea siempre rol USUARIO; un `rol` enviado se ignora | 201 | — | — | — |
| `POST /auth/login` | Ninguno | — | 200 / 401 | — | — | — |
| `POST /auth/logout` | Sesión | Solo cierra el token que se envía | 401 | 204 | 204 | 204 |
| `GET /auth/perfil` | Sesión | Siempre el usuario del token | 401 | 200 | 200 | 200 |
| `PATCH /auth/perfil` | Sesión | Siempre el usuario del token; `id`, `correo` y `rol` se ignoran | 401 | 200 | 200 | 200 |
| `PATCH /auth/clave` | Sesión | Siempre el usuario del token y exige la clave actual | 401 | 200 / 400 | 200 / 400 | 200 / 400 |
| `GET /categorias` | Ninguno | Pública, solo las activas | 200 | 200 | 200 | 200 |
| `GET /admin/usuarios` | ADMIN | — | 401 | 403 | 403 | 200 |
| `PATCH /admin/usuarios/{id}` | ADMIN | No puede quitarse su propio rol ni desactivarse (409); auditado | 401 | 403 | 403 | 200 |
| `POST /admin/usuarios/{id}/clave-temporal` | ADMIN | Cierra las sesiones anteriores de esa cuenta; auditado sin guardar la clave | 401 | 403 | 403 | 200 |
| `POST /admin/categorias` | ADMIN | Auditado | 401 | 403 | 403 | 201 |
| `PATCH /admin/categorias/{id}` | ADMIN | Auditado | 401 | 403 | 403 | 200 |

## Casos negativos probados

| Caso | Resultado esperado | Prueba |
|---|---|---|
| turista2 envía `id: 2` y el correo de turista al editar su perfil | Se edita solo turista2; turista no cambia | `ca07-control-de-acceso.test.js` |
| turista2 intenta `PATCH /admin/usuarios/2` y sobre sí mismo | 403 en ambos | `ca07-control-de-acceso.test.js` |
| Token bien firmado que dice `rol: ADMIN` siendo USUARIO | 403 | `ca07-control-de-acceso.test.js` |
| Token alterado o firmado con otra clave | 401 | `sesion.test.js` |
| Token después de logout | 401 | `sesion.test.js` |
| Cuenta desactivada por el admin | Su token da 401 y su login 403 | `admin-usuarios.test.js` |
| Token anterior a una clave temporal | 401 | `admin-usuarios.test.js` |
| Admin intenta quitarse el rol o desactivarse | 409 | `admin-usuarios.test.js` |

## Rutas de los demás módulos

Cada integrante agrega aquí sus filas y sus rutas al arreglo `RUTAS` de la prueba, con el estado que espera cada actor (por ejemplo, un itinerario de turista pedido por turista2 debe dar 404).

| Ruta | Rol exigido | Control de propiedad | Visitante | turista2 | Responsable | Admin |
|---|---|---|---|---|---|---|
| | | | | | | |

## Evidencia

Resultado de `npm test` (pegar la salida con fecha y PC):

```
# tests 29
# pass 29
# fail 0
```
