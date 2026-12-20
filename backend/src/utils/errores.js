// Formato único de error de toda la API (contrato común del esqueleto):
// { "error": { "codigo": "...", "mensaje": "...", "detalles": [{ "campo": "...", "mensaje": "..." }] } }
class ErrorApi extends Error {
  constructor(status, codigo, mensaje, detalles) {
    super(mensaje);
    this.status = status;
    this.codigo = codigo;
    this.detalles = detalles;
  }
}

const errores = {
  validacion: (detalles, mensaje = 'Hay datos inválidos en la solicitud') =>
    new ErrorApi(400, 'VALIDACION', mensaje, detalles),
  noAutenticado: (mensaje = 'Debes iniciar sesión') => new ErrorApi(401, 'NO_AUTENTICADO', mensaje),
  prohibido: (mensaje = 'No tienes permiso para esta acción') => new ErrorApi(403, 'PROHIBIDO', mensaje),
  // Un recurso de otro usuario también responde 404, para no revelar que existe (CA-07).
  noEncontrado: (mensaje = 'Recurso no encontrado') => new ErrorApi(404, 'NO_ENCONTRADO', mensaje),
  conflicto: (codigo, mensaje) => new ErrorApi(409, codigo, mensaje),
};

module.exports = { ErrorApi, errores };
