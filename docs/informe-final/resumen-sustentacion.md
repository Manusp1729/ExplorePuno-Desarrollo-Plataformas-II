# Resumen para preparar la sustentación

Duración: de 12 a 15 minutos, según la guía del proyecto. El informe completo está en `Informe_Final_ExplorePuno_Grupo09.pdf` y su versión editable en `.docx`.

## Qué es ExplorePuno, en 30 segundos

ExplorePuno es una app Android nativa, escrita en Kotlin con Jetpack Compose y organizada en MVVM. Tiene su propia API REST en Node.js y Express sobre PostgreSQL 16. Sirve para explorar los atractivos y negocios de Puno, verlos en un mapa, organizar itinerarios, calificar los lugares y guardar favoritos. Hay cuatro roles (visitante, usuario, responsable de negocio y administrador), y el servidor comprueba el rol en cada operación.

## Cifras verificadas el 22/12/2026

| Dato | Valor |
|---|---|
| Módulos de la guía implementados | 8 de 8 |
| Requerimientos funcionales | 15 implementados (RF-13 y RF-14 con las salvedades de abajo) |
| Criterios de aceptación | CA-01 a CA-10 comprobados en el emulador |
| Operaciones de la API | 46 (contrato OpenAPI 0.4.0, Swagger en `/docs`) |
| Base de datos | 13 tablas y 1 vista, 4 migraciones |
| Pruebas | backend 58/58 · app unitarias 110/110 · instrumentadas 3/3 |
| Código de la app | 121 archivos Kotlin en `core`, `data`, `domain`, `di` y `feature` |
| Integración | 23 PR fusionados; GitHub Actions (`Android CI`, `Backend CI`) en verde |

## Orden de la demostración

1. **I2 (0–2 min):** el problema, el objetivo y la arquitectura (figuras 1 y 3 del informe).
2. **I1 (2–4 min):** inicio de sesión, roles y seguridad. Mostrar en Swagger que un usuario recibe 403 en `/admin/usuarios` (CA-07).
3. **I2 (4–6 min):** Explorar. Buscar "amantani" sin tilde, filtrar por Atractivos y Arqueología, abrir la ficha con el crédito de la foto y abrir un negocio. Después, como responsable, usar **Pedir un cambio**.
4. **I3 (6–8 min):** el mapa sin permiso (aviso de privacidad) y luego **Usar mi ubicación**. Mostrar la lista accesible. En el itinerario: agregar un lugar, subir y bajar paradas y abrir **Ver el recorrido en el mapa**.
5. **I4 (8–10 min):** calificar un lugar y ver cómo cambia el promedio. Mostrar que el favorito sigue ahí después de reiniciar la app y explicar **¿Cómo se eligen?** en las recomendaciones.
6. **I1/I2 (10–12 min):** como administrador, aprobar la solicitud y ocultar una reseña con motivo. Activar el modo avión y mostrar el error y **Reintentar** (CA-09).
7. **Todos (12–15 min):** pruebas (58/110/3), limitaciones y preguntas.

Antes de empezar:

- Levantar el backend con `npm run dev` y comprobar que `/salud` responde "conectada".
- Si se corrieron las pruebas instrumentadas, reinstalar la app: `connectedDebugAndroidTest` la desinstala al terminar.
- Para restablecer los datos de demostración, correr `npm run db:setup`.

## Limitaciones que conviene decir antes de que pregunten

- **Inicio de sesión con Google: no está implementado.** La guía no lo pide; RF-01 se cumple con correo y contraseña.
- **RF-13:** el responsable no crea negocios. Pide cambios sobre los que tiene asignados y el administrador los aprueba.
- **RF-14:** crear y editar lugares por completo y asignar responsables se hace desde Swagger. La app permite publicar u ocultar lugares, moderar reseñas, revisar solicitudes y gestionar usuarios y categorías.
- La auditoría se guarda en la tabla `auditoria`, pero no tiene pantalla de consulta.
- Todo se probó en el emulador, con la ubicación simulada. La prueba en un teléfono físico y con TalkBack sigue pendiente.
- Las fotos vienen de Wikimedia Commons y el mapa de OpenStreetMap, así que necesitan internet. Sin conexión se muestran ilustraciones.
- Los 5 negocios son ficticios y llevan la marca "Dato de demostración".

## Preguntas probables y respuestas cortas

- **¿Por qué PostgreSQL y no solo Room?** La guía exige un backend con base de datos. Los datos se comparten entre usuarios y necesitan integridad (claves foráneas, CHECK, UNIQUE). Room solo guarda la caché de categorías.
- **¿Cómo evitan que alguien edite datos ajenos?** El servidor saca la identidad del token, nunca del cuerpo de la petición. Los recursos ajenos responden 404 y las rutas de otro rol responden 403. Hay una prueba que recorre 29 rutas con 4 actores.
- **¿Dónde se guarda el token en el teléfono?** Cifrado con AES-GCM, con una clave del Android Keystore, y fuera de las copias de seguridad.
- **¿Qué pasa si se cae la red?** Cada pantalla tiene los estados de carga, vacío, error y éxito. El error ofrece **Reintentar** y la app no se cierra.
- **¿Cómo funciona la recomendación?** Con reglas fijas y públicas: misma categoría que tus favoritos, lugares populares (promedio de 4 o más) y el resto del catálogo. La cercanía se calcula en el teléfono.
- **¿Usaron IA?** Sí, como asistencia. Los commits lo registran con una línea de coautoría y `docs/contribuciones.md` lo explica. El equipo revisó, probó e integró todo.

## Datos que faltan completar en la portada

Faltan los apellidos de Gabriel (I1) y de Manuel (I2), la fecha de entrega y los logotipos de la UNA Puno y de la FIMEES.
