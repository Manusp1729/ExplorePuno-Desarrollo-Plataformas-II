const express = require('express');
const ruta = require('../utils/ruta');
const validar = require('../utils/validar');
const { errores } = require('../utils/errores');
const { z, idParam } = require('../utils/esquemas');
const { COLUMNAS_LUGAR, lugarResumen } = require('../utils/lugares');

// Módulo 7 (I4): favoritos en el servidor (RF-09, CA-05) y recomendaciones con reglas a la vista (RF-12).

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

// Las reglas se devuelven junto con la lista para que la app las muestre tal cual (transparencia).
const REGLAS = [
  { regla: 'CATEGORIA_FAVORITA', descripcion: 'Lugares de la misma categoría que tus favoritos (necesita sesión).' },
  { regla: 'POPULAR', descripcion: 'Lugares con promedio de 4 o más en las reseñas visibles.' },
  { regla: 'CATALOGO', descripcion: 'El resto del catálogo publicado, para completar la lista.' },
  {
    regla: 'CERCANIA',
    descripcion: 'Si das permiso de ubicación, la app ordena por cercanía en el teléfono. Tu posición no se envía al servidor.',
  },
];

const esquemaRecomendaciones = z.object({
  tamano: z.coerce.number().int().min(1).max(30, 'Como máximo 30 recomendaciones').default(10),
});

function resenasTexto(total) {
  return total === 1 ? '1 reseña' : `${total} reseñas`;
}

// Rutas bajo /recomendaciones. El visitante también recibe recomendaciones (sin la regla de favoritos).
function crearRutaRecomendaciones({ db, sesion }) {
  const router = express.Router();

  router.get(
    '/',
    sesion.autenticarOpcional,
    validar(esquemaRecomendaciones, 'query'),
    ruta(async (req, res) => {
      const { tamano } = req.consulta;
      const favoritos = req.usuario
        ? (
            await db.query(
              `SELECT l.id, l.nombre, l.categoria_id FROM favoritos f JOIN lugares l ON l.id = f.lugar_id
                WHERE f.usuario_id = $1 AND l.estado = 'PUBLICADO' ORDER BY f.creado_en DESC`,
              [req.usuario.id],
            )
          ).rows
        : [];
      // Lo que ya está en favoritos no se recomienda.
      const { rows } = await db.query(
        `SELECT ${COLUMNAS_LUGAR} FROM lugares l JOIN categorias c ON c.id = l.categoria_id
          WHERE l.estado = 'PUBLICADO' AND NOT (l.id = ANY($1::int[]))
          ORDER BY promedio DESC NULLS LAST, total_resenas DESC, l.nombre
          LIMIT 300`,
        [favoritos.map((f) => f.id)],
      );

      const favoritoPorCategoria = new Map();
      for (const f of favoritos) if (!favoritoPorCategoria.has(f.categoria_id)) favoritoPorCategoria.set(f.categoria_id, f);

      const elegidos = [];
      const usados = new Set();
      const agregar = (fila, regla, motivo) => {
        if (elegidos.length >= tamano || usados.has(fila.id)) return;
        usados.add(fila.id);
        elegidos.push({ lugar: lugarResumen(fila), regla, motivo });
      };
      for (const fila of rows) {
        const favorito = favoritoPorCategoria.get(fila.categoria_id);
        if (favorito) agregar(fila, 'CATEGORIA_FAVORITA', `Es de ${fila.categoria_nombre}, como «${favorito.nombre}», que guardaste en favoritos`);
      }
      for (const fila of rows) {
        if (fila.promedio != null && Number(fila.promedio) >= 4) {
          agregar(fila, 'POPULAR', `Bien calificado: ${Number(fila.promedio).toFixed(1)} de 5 con ${resenasTexto(fila.total_resenas)}`);
        }
      }
      for (const fila of rows) agregar(fila, 'CATALOGO', `${fila.tipo === 'NEGOCIO' ? 'Negocio' : 'Atractivo'} de ${fila.categoria_nombre}`);

      res.json({ datos: elegidos, reglas: REGLAS });
    }),
  );

  return router;
}

module.exports = { crearRutaFavoritos, crearRutaRecomendaciones, REGLAS };
