# Manual de instalación · ExplorePuno

Responsable: Gabriel (I1). Sirve para el criterio CA-10: una persona de otro grupo debe poder levantar el backend y la app siguiendo solo este manual.

Está escrito para **Windows 10 u 11**. En macOS o Linux los pasos son los mismos; solo cambian los comandos marcados.

## 1. Programas necesarios

| Programa | Versión | Para qué |
|---|---|---|
| Git | Cualquiera reciente | Descargar el proyecto |
| Node.js | 20 LTS o superior | Backend |
| PostgreSQL | 16 | Base de datos |
| Android Studio | Reciente, con soporte para AGP 9.2 | App |
| Emulador Pixel con API 34 | Desde Android Studio | Probar la app |

Comprueba en una terminal (PowerShell):

```powershell
git --version
node -v
psql --version
```

Si `psql` no se reconoce, agrega `C:\Program Files\PostgreSQL\16\bin` a la variable PATH o usa la "SQL Shell (psql)" que instala PostgreSQL.

## 2. Descargar el proyecto

```powershell
cd $HOME\Documents
git clone https://github.com/Manusp1729/ExplorePuno-Desarrollo-Plataformas-II.git
cd ExplorePuno-Desarrollo-Plataformas-II
```

Si recibiste el ZIP de entrega, extráelo y entra a la carpeta `ExplorePuno_Equipo09`.

## 3. Crear las bases de datos

Abre "SQL Shell (psql)" o una terminal y entra con el usuario `postgres` (la clave es la que pusiste al instalar PostgreSQL):

```powershell
psql -U postgres
```

Dentro de psql:

```sql
CREATE DATABASE explorepuno;
CREATE DATABASE explorepuno_test;
\l
\q
```

`\l` debe mostrar las dos bases. `explorepuno_test` la usan solo las pruebas y se borra en cada corrida.

## 4. Levantar el backend

```powershell
cd backend
copy .env.example .env
notepad .env
```

En el `.env` cambia:

- `DB_PASSWORD`: la clave del usuario `postgres`.
- `JWT_SECRET`: una frase larga y aleatoria. Puedes generarla con
  `node -e "console.log(require('crypto').randomBytes(32).toString('hex'))"`.

Guarda y luego:

```powershell
npm install
npm run db:setup
npm run dev
```

`npm run db:setup` crea las tablas y carga los datos demo. Debe terminar con "Datos demo listos.".

Comprueba en el navegador:

- http://localhost:3000/api/v1/salud muestra `{"estado":"ok","baseDeDatos":"conectada"}`.
- http://localhost:3000/docs abre Swagger UI.

Deja esta terminal abierta mientras uses la app.

### Probar la API en Swagger

1. En `/docs`, abre `POST /auth/login`, pulsa **Try it out** y envía:
   ```json
   { "correo": "admin@explorepuno.pe", "clave": "ExplorePuno2026" }
   ```
2. Copia el valor de `token` de la respuesta.
3. Pulsa **Authorize** (arriba a la derecha), pega el token y confirma.
4. Prueba `GET /admin/usuarios`: responde 200. Con el token de `turista@explorepuno.pe` responde 403.

### Cuentas demo

Todas con la clave `ExplorePuno2026`:

| Correo | Rol |
|---|---|
| admin@explorepuno.pe | Administrador |
| turista@explorepuno.pe | Usuario registrado |
| turista2@explorepuno.pe | Usuario registrado (para probar datos ajenos) |
| responsable@explorepuno.pe | Responsable de negocio |

### Correr las pruebas automáticas

En otra terminal, dentro de `backend`:

```powershell
npm test
```

Debe terminar con `# fail 0`. Si dice `skipped`, PostgreSQL no está encendido o los datos del `.env` no son correctos.

## 5. Ejecutar la app

1. Abre Android Studio, elige **Open** y selecciona la carpeta `app` que está dentro del repositorio, la que contiene `settings.gradle.kts`, `gradlew.bat` y la carpeta `gradle/`. Ejemplo: `C:\Users\<tú>\ExplorePuno-Desarrollo-Plataformas-II\app`.
   - **No** abras la raíz del repositorio (ahí no hay `settings.gradle.kts`).
   - **No** abras `app\app` (es el módulo, no el proyecto).
2. Espera a que termine "Gradle sync". La primera vez descarga varias dependencias. Android Studio usa su propio JDK (*Gradle JDK: GRADLE_LOCAL_JAVA_HOME*, el JBR que viene con Android Studio); no hace falta instalar otro.
3. En **Device Manager**, crea o inicia un emulador Pixel con API 34 o 35.
4. Con el backend corriendo, pulsa **Run 'app'**.

### Si sale "Task 'prepareKotlinBuildScriptModel' not found in project ':app'"

Significa que Android Studio abrió el **módulo** `app\app` como si fuera el proyecto (o volvió a sincronizar un proyecto viejo al pulsar *Try again* en un aviso anterior). No es un error del código: desde la terminal `gradlew.bat :app:assembleDebug` compila bien.

1. **File → Close Project** (cierra todas las ventanas de ExplorePuno).
2. Si existe la carpeta `app\app\.idea`, bórrala. Es configuración local de Android Studio; no está en Git.
3. En la pantalla de bienvenida, **Open** → la carpeta `app` del paso 1 (la que tiene `settings.gradle.kts`).
4. Si aparece un aviso de sincronización viejo, ciérralo y usa **File → Sync Project with Gradle Files** (no *Try again*).

Si después de cambiar de rama la compilación dice que no encuentra una clase que ya no existe (por ejemplo `RoamReadyApp`), son archivos compilados de la rama anterior: **Build → Clean Project** o `gradlew.bat clean` y vuelve a compilar.

La app abre en Iniciar sesión. Entra con `turista@explorepuno.pe` o pulsa **Seguir como visitante**. En el emulador, la app llega al backend por `http://10.0.2.2:3000`, que es tu PC.

### En un celular real

1. Conecta la PC y el celular a la misma red Wi-Fi.
2. En la PC, busca su IP con `ipconfig` (línea "Dirección IPv4", por ejemplo `192.168.1.50`).
3. Crea o abre `app\local.properties` y agrega esta línea con tu IP:
   ```
   explorepuno.apiUrl=http://192.168.1.50:3000/api/v1/
   ```
4. Permite Node.js en el Firewall de Windows (redes privadas) cuando lo pregunte, o crea una regla para el puerto 3000.
5. En el celular, desde Chrome, abre `http://192.168.1.50:3000/api/v1/salud`. Si responde, instala la app con **Run 'app'** y el celular conectado por USB con la depuración USB activada.

### Generar el APK

En Android Studio: **Build > Generate App Bundles or APKs > Generate APKs**. El archivo queda en `app\app\build\outputs\apk\debug\app-debug.apk`. Desde la terminal: `cd app` y `gradlew.bat :app:assembleDebug`.

## 6. Problemas frecuentes

| Problema | Solución |
|---|---|
| `/salud` responde 503 | PostgreSQL apagado o clave equivocada en `.env`. Abre "Servicios" de Windows e inicia `postgresql-x64-16`. |
| `npm run db:setup` dice "password authentication failed" | La clave en `DB_PASSWORD` no es la del usuario `postgres`. |
| `npm run db:setup` dice "database explorepuno does not exist" | Falta el paso 3. |
| La app dice "No se pudo conectar con el servidor" | El backend no está corriendo, o en un celular la IP de `local.properties` no es la de la PC o el firewall bloquea el puerto 3000. |
| La app vuelve a Iniciar sesión sola | El token venció (dura 8 horas) o el admin desactivó la cuenta. Vuelve a entrar. |
| Gradle falla con "Unsupported AGP version" | Actualiza Android Studio. |
| `npm test` dice `skipped` | Falta la base `explorepuno_test` o PostgreSQL no está encendido. |

## 7. Qué no se sube al repositorio

- `backend/.env` (claves de la base y de JWT). Solo se sube `.env.example`.
- `app/local.properties` (ruta del SDK y la IP de la PC).
- Ninguna clave de firma (`*.jks`, `*.keystore`).
