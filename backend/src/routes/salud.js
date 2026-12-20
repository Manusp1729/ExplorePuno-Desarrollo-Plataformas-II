const express = require('express');

// GET /api/v1/salud: confirma que la API corre y que llega a PostgreSQL.
function crearRutaSalud({ verificarBd }) {
  const router = express.Router();

  router.get('/', async (req, res) => {
    try {
      await verificarBd();
      res.json({ estado: 'ok', baseDeDatos: 'conectada' });
    } catch (error) {
      res.status(503).json({
        estado: 'error',
        baseDeDatos: 'sin conexión',
        detalle: error.message,
      });
    }
  });

  return router;
}

module.exports = crearRutaSalud;
