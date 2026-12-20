const { errores } = require('../utils/errores');
const { verificarToken } = require('../utils/tokens');
const ruta = require('../utils/ruta');

// Crea los middlewares de sesión. Cada módulo los recibe desde app.js:
//   router.get('/', sesion.autenticar, ...)                    exige sesión
//   router.get('/', sesion.autenticarOpcional, ...)            visitante o usuario
//   router.post('/', sesion.autenticar, sesion.exigirRol('ADMIN'), ...)
// El rol y el estado activo se leen de la base en cada solicitud: si un admin cambia un rol
// o desactiva una cuenta, el cambio vale de inmediato aunque el token siga vigente.
function crearSesion({ db, secreto }) {
  async function leerSesion(req) {
    const cabecera = req.get('authorization') || '';
    const [tipo, token] = cabecera.split(' ');
    if (tipo !== 'Bearer' || !token) return null;

    const datos = verificarToken(token, secreto);
    if (!datos || !datos.jti) throw errores.noAutenticado('La sesión no es válida o ya venció');

    const { rows } = await db.query(
      `SELECT u.id, u.nombre, u.correo, u.rol, u.activo,
              EXTRACT(EPOCH FROM u.sesiones_desde)::bigint AS sesiones_desde,
              EXISTS (SELECT 1 FROM sesiones_revocadas s WHERE s.jti = $2) AS revocada
         FROM usuarios u WHERE u.id = $1`,
      [Number(datos.sub), datos.jti],
    );
    const usuario = rows[0];
    // sesiones_desde cambia cuando el admin da una clave temporal: los tokens anteriores dejan de valer.
    const anteriorAlCorte = usuario && datos.iat < Number(usuario.sesiones_desde);
    if (!usuario || usuario.revocada || anteriorAlCorte) throw errores.noAutenticado('La sesión no es válida o ya venció');
    if (!usuario.activo) throw errores.noAutenticado('La cuenta está desactivada');

    return {
      usuario: { id: usuario.id, nombre: usuario.nombre, correo: usuario.correo, rol: usuario.rol },
      token: { jti: datos.jti, expira: new Date(datos.exp * 1000) },
    };
  }

  const autenticar = ruta(async (req, res, next) => {
    const sesion = await leerSesion(req);
    if (!sesion) throw errores.noAutenticado();
    req.usuario = sesion.usuario;
    req.token = sesion.token;
    next();
  });

  // Para rutas públicas que muestran algo extra con sesión (por ejemplo, "es mía" en reseñas).
  const autenticarOpcional = ruta(async (req, res, next) => {
    const sesion = await leerSesion(req);
    if (sesion) {
      req.usuario = sesion.usuario;
      req.token = sesion.token;
    }
    next();
  });

  // Siempre después de autenticar.
  function exigirRol(...roles) {
    return (req, res, next) => {
      if (!req.usuario) return next(errores.noAutenticado());
      if (!roles.includes(req.usuario.rol)) return next(errores.prohibido());
      return next();
    };
  }

  return { autenticar, autenticarOpcional, exigirRol };
}

module.exports = crearSesion;
