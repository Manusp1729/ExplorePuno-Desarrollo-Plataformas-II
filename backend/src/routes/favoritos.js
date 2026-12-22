const express = require('express');
const ruta = require('../utils/ruta');
const validar = require('../utils/validar');
const { errores } = require('../utils/errores');
const { idParam } = require('../utils/esquemas');
const { COLUMNAS_LUGAR, lugarResumen } = require('../utils/lugares');

// Módulo 7 (I4): favoritos en el servidor (RF-09, CA-05). Las recomendaciones están en recomendaciones.js.

// Rutas bajo /favoritos. Guardar y quitar son idempotentes: repetir no cambia nada.
function crearRutaFavoritos({ db, sesion }) {
  const router = express.Router();
  router.use(sesion.autenticar);

  // GET /favoritos: los lugares guardados que siguen publicados, el último primero.
  router.get(
    '/',
    ruta(async (req, res) => {
      const { rows } = await db.query(
        `SELECT ${COLUMNAS_LUGAR}, f.creado_en AS guardado_en
           FROM favoritos f
           JOIN lugares l ON l.id = f.lugar_id
           JOIN categorias c ON c.id = l.categoria_id
          WHERE f.usuario_id = $1 AND l.estado = 'PUBLICADO'
          ORDER BY f.creado_en DESC, l.id`,
        [req.usuario.id],
      );
      res.json({ datos: rows.map((f) => ({ ...lugarResumen(f), guardadoEn: f.guardado_en })) });
    }),
  );

  // PUT /favoritos/{id}: guarda el lugar. 201 si es nuevo, 200 si ya estaba.
  router.put(
    '/:id',
    validar(idParam, 'params'),
    ruta(async (req, res) => {
      const lugar = await db.query("SELECT 1 FROM lugares WHERE id = $1 AND estado = 'PUBLICADO'", [req.params.id]);
      if (!lugar.rows[0]) throw errores.noEncontrado('Lugar no encontrado');
      const { rowCount } = await db.query(
        'INSERT INTO favoritos (usuario_id, lugar_id) VALUES ($1, $2) ON CONFLICT DO NOTHING',
        [req.usuario.id, req.params.id],
      );
      res.status(rowCount ? 201 : 200).json({ lugarId: req.params.id, favorito: true });
    }),
  );

  // DELETE /favoritos/{id}: lo quita. 204 aunque no estuviera.
  router.delete(
    '/:id',
    validar(idParam, 'params'),
    ruta(async (req, res) => {
      await db.query('DELETE FROM favoritos WHERE usuario_id = $1 AND lugar_id = $2', [req.usuario.id, req.params.id]);
      res.status(204).end();
    }),
  );

  return router;
}


module.exports = { crearRutaFavoritos };
