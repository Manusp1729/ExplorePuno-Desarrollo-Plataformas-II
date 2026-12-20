const express = require('express');
const ruta = require('../utils/ruta');
const validar = require('../utils/validar');
const { z, TIPOS_CATEGORIA } = require('../utils/esquemas');

const esquemaFiltro = z.object({
  tipo: z.enum(TIPOS_CATEGORIA, { error: 'El tipo debe ser ATRACTIVO o NEGOCIO' }).optional(),
});

function categoriaPublica(fila) {
  return { id: fila.id, nombre: fila.nombre, slug: fila.slug, tipo: fila.tipo, descripcion: fila.descripcion, activa: fila.activa };
}

const COLUMNAS_CATEGORIA = 'id, nombre, slug, tipo, descripcion, activa';

// GET /categorias: pública; solo las activas, para los filtros de Explorar.
function crearRutaCategorias({ db }) {
  const router = express.Router();

  router.get(
    '/',
    validar(esquemaFiltro, 'query'),
    ruta(async (req, res) => {
      const { tipo } = req.consulta;
      const { rows } = await db.query(
        `SELECT ${COLUMNAS_CATEGORIA} FROM categorias
          WHERE activa AND ($1::text IS NULL OR tipo = $1)
          ORDER BY tipo, nombre`,
        [tipo ?? null],
      );
      res.json({ datos: rows.map(categoriaPublica) });
    }),
  );

  return router;
}

module.exports = { crearRutaCategorias, categoriaPublica, COLUMNAS_CATEGORIA };
