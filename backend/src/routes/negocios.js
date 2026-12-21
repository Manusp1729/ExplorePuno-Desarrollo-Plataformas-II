const express = require('express');
const ruta = require('../utils/ruta');
const validar = require('../utils/validar');
const { errores } = require('../utils/errores');
const { z, idParam } = require('../utils/esquemas');
const { camposEditables } = require('../utils/esquemas-catalogo');
const { COLUMNAS_LUGAR, lugarAdmin } = require('../utils/lugares');

// Lo que el responsable puede pedir cambiar de su negocio (boceto P-06). Al menos un campo.
const esquemaSolicitud = z
  .object({
    telefono: camposEditables.telefono.optional(),
    horario: camposEditables.horario.optional(),
    sitioWeb: camposEditables.sitioWeb.optional(),
    descripcion: camposEditables.descripcion.optional(),
  })
  .refine((d) => Object.keys(d).length > 0, { message: 'Envía al menos un campo para cambiar' });

function solicitudPublica(fila) {
  return {
    id: fila.id,
    lugarId: fila.lugar_id,
    lugarNombre: fila.lugar_nombre,
    usuarioId: fila.usuario_id,
    usuarioNombre: fila.usuario_nombre,
    cambios: fila.cambios,
    estado: fila.estado,
    motivoRechazo: fila.motivo_rechazo,
    creadoEn: fila.creado_en,
    revisadoEn: fila.revisado_en,
  };
}

const COLUMNAS_SOLICITUD = `s.id, s.lugar_id, l.nombre AS lugar_nombre, s.usuario_id, u.nombre AS usuario_nombre,
  s.cambios, s.estado, s.motivo_rechazo, s.creado_en, s.revisado_en`;
const DESDE_SOLICITUD = `solicitudes_cambio s JOIN lugares l ON l.id = s.lugar_id
  LEFT JOIN usuarios u ON u.id = s.usuario_id`;

// Módulo 3 (I2), gestión por el responsable (RF-13). El responsable no cambia la ficha pública:
// envía una solicitud y el administrador la aprueba en /admin/solicitudes.
function crearRutaNegocios({ db, sesion }) {
  const router = express.Router();
  router.use(sesion.autenticar, sesion.exigirRol('RESPONSABLE'));

  // GET /negocios/mios: los negocios asignados, en cualquier estado, con sus solicitudes recientes.
  router.get(
    '/mios',
    ruta(async (req, res) => {
      const negocios = await db.query(
        `SELECT ${COLUMNAS_LUGAR} FROM lugares l JOIN categorias c ON c.id = l.categoria_id
           JOIN negocio_responsables r ON r.lugar_id = l.id
          WHERE r.usuario_id = $1 ORDER BY l.nombre`,
        [req.usuario.id],
      );
      const ids = negocios.rows.map((n) => n.id);
      const solicitudes = ids.length === 0 ? { rows: [] } : await db.query(
        `SELECT ${COLUMNAS_SOLICITUD} FROM ${DESDE_SOLICITUD}
          WHERE s.lugar_id = ANY($1::int[]) ORDER BY s.creado_en DESC, s.id DESC`,
        [ids],
      );
      const datos = negocios.rows.map((fila) => ({
        ...lugarAdmin(fila),
        // Las 10 últimas: suficiente para ver el estado de cada pedido en la pantalla.
        solicitudes: solicitudes.rows.filter((s) => s.lugar_id === fila.id).slice(0, 10).map(solicitudPublica),
      }));
      res.json({ datos });
    }),
  );

  // POST /negocios/{id}/solicitudes: pedir un cambio. 404 si el negocio no existe; 403 si no es suyo.
  router.post(
    '/:id/solicitudes',
    validar(idParam, 'params'),
    validar(esquemaSolicitud),
    ruta(async (req, res) => {
      const { id } = req.params;
      const negocio = await db.query(
        `SELECT l.id, l.tipo, EXISTS (SELECT 1 FROM negocio_responsables r WHERE r.lugar_id = l.id AND r.usuario_id = $2) AS es_suyo
           FROM lugares l WHERE l.id = $1`,
        [id, req.usuario.id],
      );
      const fila = negocio.rows[0];
      if (!fila || fila.tipo !== 'NEGOCIO') throw errores.noEncontrado('Negocio no encontrado');
      if (!fila.es_suyo) throw errores.prohibido('Este negocio no está asignado a tu cuenta');

      const { rows } = await db.query(
        `INSERT INTO solicitudes_cambio (lugar_id, usuario_id, cambios) VALUES ($1, $2, $3)
         ON CONFLICT (lugar_id) WHERE estado = 'PENDIENTE' DO NOTHING RETURNING id`,
        [id, req.usuario.id, req.body],
      );
      if (!rows[0]) {
        throw errores.conflicto('SOLICITUD_PENDIENTE', 'Ya hay una solicitud pendiente para este negocio. Espera a que el administrador la revise.');
      }
      const creada = await db.query(`SELECT ${COLUMNAS_SOLICITUD} FROM ${DESDE_SOLICITUD} WHERE s.id = $1`, [rows[0].id]);
      res.status(201).json(solicitudPublica(creada.rows[0]));
    }),
  );

  return router;
}

module.exports = { crearRutaNegocios, solicitudPublica, COLUMNAS_SOLICITUD, DESDE_SOLICITUD };
