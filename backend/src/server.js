const env = require('./config/env');
const { verificarConexion } = require('./config/db');
const crearApp = require('./app');

const app = crearApp({ verificarBd: verificarConexion });

app.listen(env.port, () => {
  console.log(`ExplorePuno API en http://localhost:${env.port}/api/v1/salud`);
});
