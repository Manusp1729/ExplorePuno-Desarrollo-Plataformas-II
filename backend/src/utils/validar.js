const { errores } = require('./errores');

// Valida req.body, req.query o req.params con un esquema de zod.
// Si es válido, reemplaza el valor por el resultado limpio (sin campos extra, con espacios recortados).
function validar(esquema, origen = 'body') {
  return (req, res, next) => {
    const resultado = esquema.safeParse(req[origen] ?? {});
    if (!resultado.success) {
      const detalles = resultado.error.issues.map((issue) => ({
        campo: issue.path.join('.') || origen,
        mensaje: issue.message,
      }));
      return next(errores.validacion(detalles));
    }
    if (origen === 'query') {
      // En Express 4 req.query se puede reasignar; se guarda aparte para no depender de eso.
      req.consulta = resultado.data;
    } else {
      req[origen] = resultado.data;
    }
    return next();
  };
}

module.exports = validar;
