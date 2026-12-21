const env = require('./config/env');
const { pool, verificarConexion } = require('./config/db');
const crearApp = require('./app');

const app = crearApp({ db: pool, verificarBd: () => verificarConexion(pool) });

app.listen(env.port, () => {
  console.log(`ExplorePuno API en http://localhost:${env.port}/api/v1/salud`);
  console.log(`Documentación y pruebas en http://localhost:${env.port}/docs`);
});
