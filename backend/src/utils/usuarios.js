// Forma pública de un usuario: nunca incluye la clave.
function usuarioPublico(fila) {
  return {
    id: fila.id,
    nombre: fila.nombre,
    correo: fila.correo,
    rol: fila.rol,
    activo: fila.activo,
    debeCambiarClave: fila.debe_cambiar_clave,
    creadoEn: fila.creado_en,
  };
}

const COLUMNAS_USUARIO = 'id, nombre, correo, rol, activo, debe_cambiar_clave, creado_en';

module.exports = { usuarioPublico, COLUMNAS_USUARIO };
