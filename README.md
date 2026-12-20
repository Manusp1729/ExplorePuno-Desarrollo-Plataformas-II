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
└── docs/       informe, manuales, evidencias y diseno-pantallas/
```

## Backend

Requisitos: Node.js 20 o superior y PostgreSQL con una base de datos llamada `explorepuno`.

```bash
cd backend
cp .env.example .env      # en Windows: copy .env.example .env
# editar .env con el usuario y la clave de PostgreSQL de tu PC
npm install
npm run dev
```

Abre http://localhost:3000/api/v1/salud. Si responde `{"estado":"ok","baseDeDatos":"conectada"}`, el backend y la base de datos están listos. Si responde 503, la API corre pero no llega a PostgreSQL: revisa los datos del `.env`.

Para ejecutar las pruebas: `npm test`.

## App Android

Requisitos: un Android Studio reciente con soporte para AGP 9.2 y Kotlin 2.2, y JDK 17.

1. En Android Studio, elegir **Open** y abrir la carpeta `app/` (no la raíz del repositorio).
2. Esperar a que Gradle sincronice y ejecutar la configuración `app` en un emulador o celular.

Desde la terminal: `cd app` y luego `./gradlew :app:assembleDebug` (en Windows, `gradlew.bat :app:assembleDebug`).

## Créditos y licencias

- **App base: [RoamReady-Android](https://github.com/MuhammadFaheemAkram/RoamReady-Android)**, de RoamReady contributors, con licencia MIT. El código de `app/` parte de ese proyecto (commit [`644a829`](https://github.com/MuhammadFaheemAkram/RoamReady-Android/tree/644a829ff6b4c511c08e4fc2cba5e8d3208b2aa6)), y el grupo lo adapta a ExplorePuno. Su licencia original se conserva en [`app/LICENSE`](app/LICENSE) y su README original en [`app/README.md`](app/README.md).
- **Backend de referencia: [tourify-backend](https://github.com/BorhanSaflo/tourify-backend)**, con licencia GPL-3. Solo se consultó cómo resuelve la sesión y las reseñas; no se copió su código, porque la GPL-3 obligaría a publicar todo el proyecto bajo esa misma licencia. El backend de `backend/` lo escribe el grupo.
