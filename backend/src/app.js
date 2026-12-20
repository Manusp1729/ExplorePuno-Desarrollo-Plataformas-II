const express = require('express');
const crearRutaSalud = require('./routes/salud');
const { rutaNoEncontrada, manejarErrores } = require('./middleware/errores');

// Las dependencias se inyectan para poder probar la app sin una base de datos real.
function crearApp({ verificarBd }) {
  const app = express();
  app.use(express.json());

  app.use('/api/v1/salud', crearRutaSalud({ verificarBd }));

  app.use(rutaNoEncontrada);
  app.use(manejarErrores);
  return app;
}

module.exports = crearApp;
