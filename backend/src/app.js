const fs = require('node:fs');
const path = require('node:path');
const express = require('express');
const YAML = require('yaml');
const swaggerUi = require('swagger-ui-express');

const env = require('./config/env');
const crearSesion = require('./middleware/sesion');
const registrarActividad = require('./middleware/actividad');
const { rutaNoEncontrada, manejarErrores } = require('./middleware/errores');
const crearRutaSalud = require('./routes/salud');
const crearRutaAuth = require('./routes/auth');
const { crearRutaCategorias } = require('./routes/categorias');
const crearRutaAdminUsuarios = require('./routes/admin-usuarios');
const crearRutaLugares = require('./routes/lugares');
const { crearRutaNegocios } = require('./routes/negocios');
const crearRutaAdminCatalogo = require('./routes/admin-catalogo');
const crearRutaItinerarios = require('./routes/itinerarios');
const { crearRutaResenasLugar, crearRutaResenas, crearRutaAdminResenas } = require('./routes/resenas');
const { crearRutaFavoritos } = require('./routes/favoritos');
const { crearRutaRecomendaciones } = require('./routes/recomendaciones');

const RUTA_OPENAPI = path.join(__dirname, '..', 'docs', 'openapi.yaml');

// Las dependencias se inyectan para poder probar la app con una base de pruebas o sin base.
//   db: pool de pg (o un cliente compatible con query y connect)
//   verificarBd: función que confirma la conexión (la usa /salud)
// Para agregar un módulo: crear src/routes/<modulo>.js que exporte crearRuta<Modulo>({ db, sesion })
// y montarlo abajo con app.use('/api/v1/<ruta>', ...).
function crearApp({ db, verificarBd, jwt = env.jwt, bcryptRondas = env.bcryptRondas, registrar = !env.esPrueba } = {}) {
  const app = express();
  app.disable('x-powered-by');
  app.use(express.json({ limit: '100kb' }));
  if (registrar) app.use(registrarActividad());

  const sesion = crearSesion({ db, secreto: jwt.secreto });
  const dependencias = { db, sesion, jwt, bcryptRondas };

  // Swagger UI en /docs: también sirve de panel de administración (Authorize con el token).
  const openapi = YAML.parse(fs.readFileSync(RUTA_OPENAPI, 'utf8'));
  app.get('/docs/openapi.json', (req, res) => res.json(openapi));
  app.use('/docs', swaggerUi.serve, swaggerUi.setup(openapi, {
    customSiteTitle: 'ExplorePuno API',
    swaggerOptions: { persistAuthorization: true },
  }));

  const api = express.Router();
  api.use('/salud', crearRutaSalud({ verificarBd: verificarBd || (() => db.query('SELECT 1')) }));
  api.use('/auth', crearRutaAuth(dependencias));
  api.use('/categorias', crearRutaCategorias(dependencias));
  api.use('/admin', crearRutaAdminUsuarios(dependencias));
  // I2: catálogo público, negocios del responsable y administración del catálogo.
  api.use('/lugares', crearRutaLugares(dependencias));
  api.use('/negocios', crearRutaNegocios(dependencias));
  api.use('/admin', crearRutaAdminCatalogo(dependencias));
  // I3: itinerarios del usuario con sus paradas.
  api.use('/itinerarios', crearRutaItinerarios(dependencias));
  // I4: reseñas y su moderación, favoritos y recomendaciones.
  api.use('/lugares', crearRutaResenasLugar(dependencias));
  api.use('/resenas', crearRutaResenas(dependencias));
  api.use('/admin', crearRutaAdminResenas(dependencias));
  api.use('/favoritos', crearRutaFavoritos(dependencias));
  api.use('/recomendaciones', crearRutaRecomendaciones(dependencias));
  app.use('/api/v1', api);

  app.use(rutaNoEncontrada);
  app.use(manejarErrores);
  return app;
}

module.exports = crearApp;
