# CA-09 · Sin red, respuestas inválidas y permiso denegado no cierran la app

Responsable: Gabriel (I1), paso 1.15. Coordina RNF-06.

## Cómo lo resuelve la app

- Toda llamada al backend pasa por `apiCall { }` (`core/network/ApiError.kt`), que convierte cualquier falla en una `ApiException` con un mensaje en español:

  | Situación | Mensaje que ve la persona |
  |---|---|
  | Sin red, modo avión o backend apagado | "No se pudo conectar con el servidor. Revisa tu conexión e inténtalo de nuevo." |
  | Error del servidor con el formato común | El `mensaje` que manda la API (por ejemplo, "Correo o contraseña incorrectos") |
  | Respuesta que no es JSON o le faltan datos | "El servidor respondió algo inesperado. Inténtalo más tarde." |
  | 401 con sesión abierta | La sesión se borra y la app vuelve al modo visitante |

- Las pantallas muestran el error con `ErrorState` (botón Reintentar) o con un aviso en el formulario, sin cerrar nada.
- Lo que ya se descargó sigue visible desde la caché de Room.

## Pruebas automáticas

| Prueba | Qué comprueba |
|---|---|
| `AuthRepositoryImplTest` · "sin servidor o con respuesta invalida no se cae (CA-09)" | Backend apagado, cuerpo que no es JSON y JSON sin token devuelven un error y no una excepción |
| `AuthRepositoryImplTest` · "logout borra la sesion aunque el servidor no responda" | Cerrar sesión funciona sin red |
| `AuthRepositoryImplTest` · "un 401 con sesion abierta la cierra" | Un token vencido no deja la app en un estado roto |
| `RegisterViewModelTest` · "sin red muestra el mensaje y deja reintentar" | El formulario muestra el error y se puede volver a enviar |
| `ProfileViewModelTest` · "sin red el dialogo sigue abierto con el mensaje" | Editar el nombre sin red no pierde lo escrito |

Se corren con `cd app` y `gradlew.bat :app:testDebugUnitTest`.

## Prueba manual en el emulador o el celular

Para cada pantalla, probar los tres casos y marcar el resultado. "Bien" significa que la app no se cierra, muestra un mensaje claro y se recupera al volver la red.

1. **Modo avión**: activar el modo avión con la app abierta y navegar.
2. **Backend apagado**: con red, detener `npm run dev` (Ctrl+C) y navegar.
3. **Respuesta inválida**: con el backend corriendo, cambiar en `app/local.properties` la URL por una que no sea la API (por ejemplo `explorepuno.apiUrl=http://10.0.2.2:3000/docs/`), compilar y navegar. Al terminar, volver a poner la URL correcta.

| Pantalla | Dueño | Modo avión | Backend apagado | Respuesta inválida | Notas |
|---|---|---|---|---|---|
| Login | I1 | | | | |
| Registro | I1 | | | | |
| Perfil: editar nombre y cambiar clave | I1 | | | | |
| Explorar | I2 | | | | |
| Ficha de lugar | I2 | | | | |
| Mis negocios | I2 | | | | |
| Mapa (también permiso denegado) | I3 | | | | |
| Mis itinerarios y detalle | I3 | | | | |
| Reseñas | I4 | | | | |
| Favoritos | I4 | | | | |
| Recomendados | I4 | | | | |

Fecha, dispositivo y versión de Android de la prueba: ____________________

Guardar una captura por pantalla en `docs/06-pruebas/capturas/ca09/` con el nombre `pantalla-caso.png` (por ejemplo `login-modo-avion.png`).

## Resultado de la prueba manual (21/12/2026, emulador Pixel 7)

Con el modo avión activado, la ficha de un lugar no guardado muestra "No se pudo conectar con el servidor. Revisa tu conexión e inténtalo de nuevo." con el botón **Reintentar** ([evidencia](evidencias/22-sin-red-error.png)). Al quitar el modo avión y tocar Reintentar, la ficha carga bien ([evidencia](evidencias/23-reintentar-ok.png)). La app no se cerró.
