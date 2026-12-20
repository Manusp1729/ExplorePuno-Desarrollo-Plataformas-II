// Registro de actividad: una línea por solicitud con método, ruta, estado, duración y usuario.
// Nunca escribe el cuerpo de la solicitud, para no dejar claves en el registro.
function registrarActividad({ escribir = console.log } = {}) {
  return (req, res, next) => {
    const inicio = process.hrtime.bigint();
    res.on('finish', () => {
      const ms = Number(process.hrtime.bigint() - inicio) / 1e6;
      const usuario = req.usuario ? `usuario=${req.usuario.id}(${req.usuario.rol})` : 'visitante';
      escribir(`${new Date().toISOString()} ${req.method} ${req.originalUrl} ${res.statusCode} ${ms.toFixed(1)}ms ${usuario}`);
    });
    next();
  };
}

module.exports = registrarActividad;
