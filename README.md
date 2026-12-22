# ExplorePuno - Desarrollo Basado en Plataformas II

Aplicación de exploración de la región de Puno que reúne información de atractivos turísticos y negocios de Puno, permite ubicarlos en un mapa, organizar visitas mediante itinerarios y compartir experiencias con calificaciones y comentarios.

App Android (Kotlin y Jetpack Compose) con backend propio (Node.js + Express) y base de datos PostgreSQL. Grupo 9.

## Estructura del repositorio

```
├── app/        Proyecto de Android Studio, a partir de RoamReady-Android (MIT)
├── backend/    API REST en Node.js + Express con PostgreSQL
│   ├── src/            app.js, server.js, config/, routes/, middleware/, utils/
│   ├── db/migrations/  una migración por módulo (001 a 004)
│   ├── db/seeds/       datos demo
│   ├── docs/openapi.yaml  contrato de la API
│   └── tests/          pruebas automáticas (npm test)
└── docs/       índice en docs/README.md: arquitectura, informe, manuales, evidencias de pruebas
```

## Backend

Requisitos: Node.js 20 o superior y PostgreSQL 16 con dos bases: `explorepuno` (la de trabajo) y `explorepuno_test` (la usan las pruebas y se borra en cada corrida).

```bash
cd backend
cp .env.example .env      # en Windows: copy .env.example .env
# editar .env: DB_PASSWORD con la clave de PostgreSQL de tu PC y JWT_SECRET con una frase larga
npm install
npm run db:setup          # crea las tablas (migraciones) y carga los datos demo
npm run dev
```

- http://localhost:3000/api/v1/salud responde `{"estado":"ok","baseDeDatos":"conectada"}` si todo está listo. Si responde 503, la API corre pero no llega a PostgreSQL: revisa el `.env`.
- http://localhost:3000/docs abre Swagger UI. Ejecuta `POST /auth/login` con una cuenta demo, copia el `token`, pulsa **Authorize** y pégalo: desde ahí se prueban todas las rutas, incluida la administración.
- `npm test` corre las pruebas automáticas contra `explorepuno_test`. Si PostgreSQL no está encendido, las pruebas que usan base se saltan con un aviso.
- `npm run db:migrate` aplica solo las migraciones nuevas; `npm run db:seed` vuelve a cargar los datos demo sin duplicarlos.

### Cuentas demo

Todas tienen la clave `ExplorePuno2026` y están marcadas como demo en la base.

| Correo | Rol |
|---|---|
| admin@explorepuno.pe | ADMIN |
| turista@explorepuno.pe | USUARIO |
| turista2@explorepuno.pe | USUARIO (para probar que nadie ve datos ajenos) |
| responsable@explorepuno.pe | RESPONSABLE |

### Cómo agregar un módulo al backend

1. Escribir las rutas en `backend/docs/openapi.yaml` (contrato primero).
2. Crear la migración `db/migrations/00N_<modulo>.sql` y, si hay datos demo, `db/seeds/00N_<modulo>.js` con una función `sembrar(db)`.
3. Crear `src/routes/<modulo>.js` que exporte `crearRuta<Modulo>({ db, sesion })` y montarlo en `src/app.js`.
4. Usar `sesion.autenticar`, `sesion.autenticarOpcional` o `sesion.exigirRol('ADMIN')` para los permisos, `validar(esquema)` con zod para los datos, `errores.noEncontrado()` para un id ajeno (CA-07) y `audit()` dentro de `enTransaccion()` para toda acción de administración.

## App Android

Requisitos: un Android Studio reciente con soporte para AGP 9.2 y Kotlin 2.2 (probado con Android Studio 2026.1.3, que trae su propio JDK; no hace falta instalar otro). Android 8.0 (API 26) como mínimo.

1. En Android Studio, elegir **Open** y abrir la carpeta `app/`: la que contiene `settings.gradle.kts` y `gradlew.bat`. No la raíz del repositorio ni `app/app/` (el módulo). Si aparece "Task 'prepareKotlinBuildScriptModel' not found in project ':app'", se abrió la carpeta equivocada: ver la sección 5 de [`docs/07-manuales/manual-de-instalacion.md`](docs/07-manuales/manual-de-instalacion.md).
2. Con el backend corriendo, ejecutar la configuración `app` en un emulador. La app llega al backend en `http://10.0.2.2:3000/api/v1/` (10.0.2.2 es la PC vista desde el emulador).
3. Para un celular real en la misma red Wi-Fi, agregar en `app/local.properties` la IP de la PC y volver a compilar:
   ```
   explorepuno.apiUrl=http://192.168.1.50:3000/api/v1/
   ```

Desde la terminal: `cd app` y luego `./gradlew :app:assembleDebug` (en Windows, `gradlew.bat :app:assembleDebug`). Pruebas: `./gradlew :app:testDebugUnitTest`.

### Cómo conectar un módulo de la app al backend

1. Crear la interfaz Retrofit del módulo en `data/remote/api/` (como `CatalogApi`), sus DTO en `data/remote/dto/`, y proveerla en `di/NetworkModule.kt` con `retrofit.create(...)`. El token de sesión se agrega solo.
2. En el repositorio, envolver cada llamada con `apiCall { api.algo() }`: devuelve `Result` y los errores llegan como `ApiException` con mensaje en español (sin red, 4xx/5xx o respuesta inválida), así la pantalla nunca se cierra.
3. Si el módulo guarda datos en Room, es solo caché: la pantalla observa Room y `refresh()` la reemplaza con lo que llega del servidor (ver `CategoryRepositoryImpl`).
4. En la pantalla, usar `UiState` y `UiStateContent` para los estados de carga, vacío, error y éxito (RF-15).

## Créditos y licencias

- **App base: [RoamReady-Android](https://github.com/MuhammadFaheemAkram/RoamReady-Android)**, de RoamReady contributors, con licencia MIT. El código de `app/` parte de ese proyecto (commit [`644a829`](https://github.com/MuhammadFaheemAkram/RoamReady-Android/tree/644a829ff6b4c511c08e4fc2cba5e8d3208b2aa6)), y el grupo lo adapta a ExplorePuno. Su licencia original se conserva en [`app/LICENSE`](app/LICENSE) y su README original en [`app/README.md`](app/README.md). El 22/12/2026 se retiraron las pantallas, los datos demo y la documentación de la plantilla que ExplorePuno no usaba (ver [`docs/arquitectura/`](docs/arquitectura/)).
- **Backend de referencia: [tourify-backend](https://github.com/BorhanSaflo/tourify-backend)**, con licencia GPL-3. Solo se consultó cómo resuelve la sesión y las reseñas; no se copió su código, porque la GPL-3 obligaría a publicar todo el proyecto bajo esa misma licencia. El backend de `backend/` lo escribe el grupo.
