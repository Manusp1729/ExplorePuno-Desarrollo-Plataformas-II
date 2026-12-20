// Respuesta para rutas que no existen.
function rutaNoEncontrada(req, res) {
  res.status(404).json({ error: { codigo: 'NO_ENCONTRADO', mensaje: 'Ruta no encontrada' } });
}

// Último middleware: cualquier error no controlado termina aquí.
// eslint-disable-next-line no-unused-vars
function manejarErrores(err, req, res, next) {
  console.error(err);
  res.status(err.status || 500).json({
    error: { codigo: err.codigo || 'ERROR_INTERNO', mensaje: err.status ? err.message : 'Error interno del servidor' },
  });
}

module.exports = { rutaNoEncontrada, manejarErrores };
