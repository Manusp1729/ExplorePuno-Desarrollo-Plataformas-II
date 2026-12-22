const express = require('express');
const ruta = require('../utils/ruta');
const validar = require('../utils/validar');
const { z } = require('../utils/esquemas');
const { COLUMNAS_LUGAR, lugarResumen } = require('../utils/lugares');

// Módulo 7 (I4): recomendaciones con reglas transparentes (RF-12). Cada lugar recomendado
// lleva la regla que lo eligió y un motivo en español; la cercanía la calcula la app (RNF-06).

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

module.exports = { crearRutaRecomendaciones, REGLAS };
