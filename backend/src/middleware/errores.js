const { ErrorApi } = require('../utils/errores');

// Respuesta para rutas que no existen.
function rutaNoEncontrada(req, res) {
  res.status(404).json({ error: { codigo: 'NO_ENCONTRADO', mensaje: 'Ruta no encontrada' } });
}

// Traduce errores conocidos de Express y de PostgreSQL al formato único.
function normalizar(err) {
  if (err instanceof ErrorApi) return err;
  if (err.type === 'entity.parse.failed') {
    return new ErrorApi(400, 'JSON_INVALIDO', 'El cuerpo de la solicitud no es un JSON válido');
  }
  if (err.type === 'entity.too.large') {
    return new ErrorApi(413, 'DEMASIADO_GRANDE', 'El cuerpo de la solicitud es demasiado grande');
  }
  // Códigos de PostgreSQL: 23505 único repetido, 23503 clave foránea, 22P02 texto inválido para el tipo.
  if (err.code === '23505') return new ErrorApi(409, 'DUPLICADO', 'Ya existe un registro con esos datos');
  if (err.code === '23503') return new ErrorApi(404, 'NO_ENCONTRADO', 'Un registro relacionado no existe');
  if (err.code === '22P02') return new ErrorApi(400, 'VALIDACION', 'Un valor tiene un formato inválido');
  return null;
}

// Último middleware: cualquier error termina aquí con el formato { error: { codigo, mensaje, detalles } }.
// eslint-disable-next-line no-unused-vars
function manejarErrores(err, req, res, next) {
  const conocido = normalizar(err);
  if (!conocido) {
    console.error(err);
    return res.status(500).json({ error: { codigo: 'ERROR_INTERNO', mensaje: 'Error interno del servidor' } });
  }
  const cuerpo = { codigo: conocido.codigo, mensaje: conocido.message };
  if (conocido.detalles) cuerpo.detalles = conocido.detalles;
  return res.status(conocido.status).json({ error: cuerpo });
}

module.exports = { rutaNoEncontrada, manejarErrores };
