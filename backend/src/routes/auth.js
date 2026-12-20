const express = require('express');
const bcrypt = require('bcryptjs');
const ruta = require('../utils/ruta');
const validar = require('../utils/validar');
const { errores } = require('../utils/errores');
const { firmarToken } = require('../utils/tokens');
const { usuarioPublico, COLUMNAS_USUARIO } = require('../utils/usuarios');
const { z, correo, nombre, claveNueva, claveIngresada } = require('../utils/esquemas');

const esquemaRegistro = z.object({ nombre, correo, clave: claveNueva });
const esquemaLogin = z.object({ correo, clave: claveIngresada });
const esquemaPerfil = z.object({ nombre });
const esquemaClave = z
  .object({ claveActual: claveIngresada, claveNueva })
  .refine((d) => d.claveActual !== d.claveNueva, {
    path: ['claveNueva'],
    message: 'La contraseña nueva debe ser distinta de la actual',
  });

// Hash de relleno: si el correo no existe se compara igual, para que la respuesta tarde lo mismo
// y no se pueda adivinar qué correos están registrados.
const HASH_DE_RELLENO = bcrypt.hashSync('relleno-para-igualar-tiempos', 10);

function crearRutaAuth({ db, sesion, jwt, bcryptRondas }) {
  const router = express.Router();

  function respuestaDeSesion(fila) {
    return { ...firmarToken(fila, jwt), usuario: usuarioPublico(fila) };
  }

  // POST /auth/registro: crea una cuenta con rol USUARIO y abre la sesión.
  router.post(
    '/registro',
    validar(esquemaRegistro),
    ruta(async (req, res) => {
      const { nombre: nombreUsuario, correo: correoUsuario, clave } = req.body;
      const claveHash = await bcrypt.hash(clave, bcryptRondas);
      const { rows } = await db.query(
        `INSERT INTO usuarios (nombre, correo, clave_hash) VALUES ($1, $2, $3)
         ON CONFLICT (lower(correo)) DO NOTHING
         RETURNING ${COLUMNAS_USUARIO}`,
        [nombreUsuario, correoUsuario, claveHash],
      );
      if (!rows[0]) throw errores.conflicto('CORREO_REGISTRADO', 'Ya existe una cuenta con ese correo');
      res.status(201).json(respuestaDeSesion(rows[0]));
    }),
  );

  // POST /auth/login
  router.post(
    '/login',
    validar(esquemaLogin),
    ruta(async (req, res) => {
      const { rows } = await db.query(
        `SELECT ${COLUMNAS_USUARIO}, clave_hash FROM usuarios WHERE lower(correo) = $1`,
        [req.body.correo],
      );
      const fila = rows[0];
      const claveCorrecta = await bcrypt.compare(req.body.clave, fila ? fila.clave_hash : HASH_DE_RELLENO);
      if (!fila || !claveCorrecta) {
        throw errores.noAutenticado('Correo o contraseña incorrectos');
      }
      if (!fila.activo) throw errores.prohibido('La cuenta está desactivada. Comunícate con el administrador');
      res.json(respuestaDeSesion(fila));
    }),
  );

  // POST /auth/logout: el token deja de valer aunque no haya vencido.
  router.post(
    '/logout',
    sesion.autenticar,
    ruta(async (req, res) => {
      await db.query('DELETE FROM sesiones_revocadas WHERE expira_en < now()');
      await db.query(
        `INSERT INTO sesiones_revocadas (jti, usuario_id, expira_en) VALUES ($1, $2, $3)
         ON CONFLICT (jti) DO NOTHING`,
        [req.token.jti, req.usuario.id, req.token.expira],
      );
      res.status(204).end();
    }),
  );

  // GET /auth/perfil
  router.get(
    '/perfil',
    sesion.autenticar,
    ruta(async (req, res) => {
      const { rows } = await db.query(`SELECT ${COLUMNAS_USUARIO} FROM usuarios WHERE id = $1`, [req.usuario.id]);
      res.json(usuarioPublico(rows[0]));
    }),
  );

  // PATCH /auth/perfil: por ahora solo el nombre; el correo y el rol no se cambian aquí.
  router.patch(
    '/perfil',
    sesion.autenticar,
    validar(esquemaPerfil),
    ruta(async (req, res) => {
      const { rows } = await db.query(
        `UPDATE usuarios SET nombre = $1, actualizado_en = now() WHERE id = $2 RETURNING ${COLUMNAS_USUARIO}`,
        [req.body.nombre, req.usuario.id],
      );
      res.json(usuarioPublico(rows[0]));
    }),
  );

  // PATCH /auth/clave: pide la clave actual. Un error aquí es 400 y no 401,
  // para que la app no lo confunda con una sesión vencida.
  router.patch(
    '/clave',
    sesion.autenticar,
    validar(esquemaClave),
    ruta(async (req, res) => {
      const { rows } = await db.query('SELECT clave_hash FROM usuarios WHERE id = $1', [req.usuario.id]);
      const correcta = await bcrypt.compare(req.body.claveActual, rows[0].clave_hash);
      if (!correcta) {
        throw errores.validacion(
          [{ campo: 'claveActual', mensaje: 'La contraseña actual no es correcta' }],
          'La contraseña actual no es correcta',
        );
      }
      const claveHash = await bcrypt.hash(req.body.claveNueva, bcryptRondas);
      await db.query(
        `UPDATE usuarios SET clave_hash = $1, debe_cambiar_clave = FALSE, actualizado_en = now() WHERE id = $2`,
        [claveHash, req.usuario.id],
      );
      res.json({ mensaje: 'Contraseña actualizada' });
    }),
  );

  return router;
}

module.exports = crearRutaAuth;
