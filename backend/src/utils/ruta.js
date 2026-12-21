// Express 4 no captura los errores de funciones async: este envoltorio los pasa a manejarErrores.
function ruta(fn) {
  return (req, res, next) => Promise.resolve(fn(req, res, next)).catch(next);
}

module.exports = ruta;
