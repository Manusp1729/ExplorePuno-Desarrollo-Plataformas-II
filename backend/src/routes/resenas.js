const express = require('express');
const ruta = require('../utils/ruta');
const validar = require('../utils/validar');
const audit = require('../utils/audit');
const { enTransaccion } = require('../config/db');
const { errores } = require('../utils/errores');
const { z, idParam, paginacion } = require('../utils/esquemas');

// Módulo 6 (I4): calificaciones de 1 a 5 con comentario (RF-10, RF-11, CA-06).
// Cada persona deja una reseña por lugar, solo cambia o borra la suya (CA-07) y el
// administrador puede ocultar una reseña con un motivo que queda en auditoría (CA-08).

const calificacion = z.coerce
  .number({ error: 'La calificación debe ser un número' })
  .int('La calificación debe ser un número entero')
  .min(1, 'La calificación va de 1 a 5')
  .max(5, 'La calificación va de 1 a 5');

const comentario = z
  .string({ error: 'El comentario es obligatorio' })
  .trim()
  .min(5, 'El comentario debe tener al menos 5 caracteres')
  .max(1000, 'El comentario no puede pasar de 1000 caracteres');

const esquemaNueva = z.object({ calificacion, comentario });

const esquemaCambio = z
  .object({ calificacion: calificacion.optional(), comentario: comentario.optional() })
  .refine((d) => Object.keys(d).length > 0, { message: 'Envía la calificación o el comentario' });

const esquemaListado = z.object({
  pagina: paginacion.pagina,
  tamano: z.coerce.number().int().min(1).max(50, 'Como máximo 50 por página').default(10),
  orden: z.enum(['recientes', 'mejores', 'peores'], { error: 'El orden debe ser recientes, mejores o peores' }).default('recientes'),
  calificacion: calificacion.optional(),
});

// El texto del ORDER BY sale siempre de esta lista, nunca de la solicitud.
const ORDEN_SQL = {
  recientes: 'r.creado_en DESC, r.id DESC',
  mejores: 'r.calificacion DESC, r.creado_en DESC, r.id DESC',
  peores: 'r.calificacion ASC, r.creado_en DESC, r.id DESC',
};

const ESTADOS_RESENA = ['VISIBLE', 'OCULTA'];

const esquemaListadoAdmin = z.object({
  estado: z.enum(ESTADOS_RESENA, { error: 'El estado debe ser VISIBLE u OCULTA' }).optional(),
  lugarId: z.coerce.number().int().positive().optional(),
  ...paginacion,
});

const esquemaModeracion = z
  .object({
    estado: z.enum(ESTADOS_RESENA, { error: 'El estado debe ser VISIBLE u OCULTA' }),
    motivo: z.string().trim().max(300, 'El motivo no puede pasar de 300 caracteres').optional(),
  })
  .refine((d) => d.estado !== 'OCULTA' || (d.motivo && d.motivo.length >= 5), {
    path: ['motivo'],
    message: 'Para ocultar una reseña escribe el motivo (al menos 5 caracteres)',
  });

const COLUMNAS_RESENA = `r.id, r.lugar_id, r.usuario_id, r.calificacion, r.comentario, r.estado, r.motivo_moderacion,
  r.creado_en, r.actualizado_en, u.nombre AS autor`;
const DESDE_RESENA = 'FROM resenas r JOIN usuarios u ON u.id = r.usuario_id';

// Forma pública: solo el nombre del autor, nunca su correo.
function resenaPublica(fila, usuarioId) {
  const base = {
    id: fila.id,
    lugarId: fila.lugar_id,
    calificacion: fila.calificacion,
    comentario: fila.comentario,
    autor: fila.autor,
    propia: usuarioId != null && fila.usuario_id === usuarioId,
    editada: fila.actualizado_en.getTime() - fila.creado_en.getTime() > 1000,
    creadoEn: fila.creado_en,
    actualizadoEn: fila.actualizado_en,
  };
  // Al autor se le dice si su reseña fue ocultada y por qué.
  if (base.propia) Object.assign(base, { estado: fila.estado, motivoModeracion: fila.motivo_moderacion });
  return base;
}

function resenaAdmin(fila) {
  return { ...resenaPublica(fila, null), usuarioId: fila.usuario_id, estado: fila.estado, motivoModeracion: fila.motivo_moderacion };
}

async function leerResena(db, id, { bloquear = false } = {}) {
  const { rows } = await db.query(`SELECT ${COLUMNAS_RESENA} ${DESDE_RESENA} WHERE r.id = $1 ${bloquear ? 'FOR UPDATE OF r' : ''}`, [id]);
  return rows[0] ?? null;
}

async function promedioDe(db, lugarId) {
  const { rows } = await db.query('SELECT promedio, total FROM vista_promedio_lugar WHERE lugar_id = $1', [lugarId]);
  return { promedio: rows[0] ? Number(rows[0].promedio) : null, totalResenas: rows[0]?.total ?? 0 };
}

// Cuántas reseñas visibles hay de cada calificación. Las cinco claves van siempre, aunque sean 0.
async function distribucionDe(db, lugarId) {
  const { rows } = await db.query(
    "SELECT calificacion, count(*)::int AS n FROM resenas WHERE lugar_id = $1 AND estado = 'VISIBLE' GROUP BY calificacion",
    [lugarId],
  );
  const distribucion = { 1: 0, 2: 0, 3: 0, 4: 0, 5: 0 };
  for (const fila of rows) distribucion[fila.calificacion] = fila.n;
  return distribucion;
}

// La reseña es de quien la escribió. Otro usuario recibe 403 aunque manipule el id (CA-07).
async function exigirPropia(db, id, usuarioId) {
  const fila = await leerResena(db, id, { bloquear: true });
  if (!fila) throw errores.noEncontrado('Reseña no encontrada');
  if (fila.usuario_id !== usuarioId) throw errores.prohibido('Solo puedes cambiar tus propias reseñas');
  return fila;
}

// Rutas bajo /lugares/{id}/resenas.
function crearRutaResenasLugar({ db, sesion }) {
  const router = express.Router();

  // GET /lugares/{id}/resenas: las visibles, la más nueva primero, con el promedio.
  // Se puede cambiar el orden y pedir solo una calificación; el promedio y el desglose siguen siendo de todas.
  // Con sesión trae además la reseña propia aunque esté oculta, para poder editarla.
  router.get(
    '/:id/resenas',
    sesion.autenticarOpcional,
    validar(idParam, 'params'),
    validar(esquemaListado, 'query'),
    ruta(async (req, res) => {
      const lugarId = req.params.id;
      const { pagina, tamano, orden, calificacion: soloCalificacion } = req.consulta;
      const lugar = await db.query("SELECT 1 FROM lugares WHERE id = $1 AND estado = 'PUBLICADO'", [lugarId]);
      if (!lugar.rows[0]) throw errores.noEncontrado('Lugar no encontrado');

      const usuarioId = req.usuario?.id ?? null;
      const { rows } = await db.query(
        `SELECT ${COLUMNAS_RESENA} ${DESDE_RESENA}
          WHERE r.lugar_id = $1 AND r.estado = 'VISIBLE' AND ($4::int IS NULL OR r.calificacion = $4)
          ORDER BY ${ORDEN_SQL[orden]} LIMIT $2 OFFSET $3`,
        [lugarId, tamano, (pagina - 1) * tamano, soloCalificacion ?? null],
      );
      let miResena = null;
      if (usuarioId) {
        const propia = await db.query(`SELECT ${COLUMNAS_RESENA} ${DESDE_RESENA} WHERE r.lugar_id = $1 AND r.usuario_id = $2`, [
          lugarId,
          usuarioId,
        ]);
        if (propia.rows[0]) miResena = resenaPublica(propia.rows[0], usuarioId);
      }
      const resumen = await promedioDe(db, lugarId);
      const distribucion = await distribucionDe(db, lugarId);
      res.json({
        datos: rows.map((f) => resenaPublica(f, usuarioId)),
        pagina,
        tamano,
        total: soloCalificacion ? distribucion[soloCalificacion] : resumen.totalResenas,
        ...resumen,
        distribucion,
        miResena,
      });
    }),
  );

  // POST /lugares/{id}/resenas: una por persona y lugar.
  router.post(
    '/:id/resenas',
    sesion.autenticar,
    validar(idParam, 'params'),
    validar(esquemaNueva),
    ruta(async (req, res) => {
      const lugarId = req.params.id;
      const resultado = await enTransaccion(db, async (cliente) => {
        const lugar = await cliente.query("SELECT 1 FROM lugares WHERE id = $1 AND estado = 'PUBLICADO'", [lugarId]);
        if (!lugar.rows[0]) throw errores.noEncontrado('Lugar no encontrado');
        // Quien administra un negocio no se califica a sí mismo.
        const propio = await cliente.query('SELECT 1 FROM negocio_responsables WHERE lugar_id = $1 AND usuario_id = $2', [
          lugarId,
          req.usuario.id,
        ]);
        if (propio.rows[0]) throw errores.prohibido('No puedes calificar un negocio que administras');

        const { rows } = await cliente.query(
          `INSERT INTO resenas (lugar_id, usuario_id, calificacion, comentario) VALUES ($1, $2, $3, $4)
           ON CONFLICT (lugar_id, usuario_id) DO NOTHING RETURNING id`,
          [lugarId, req.usuario.id, req.body.calificacion, req.body.comentario],
        );
        if (!rows[0]) throw errores.conflicto('RESENA_REPETIDA', 'Ya calificaste este lugar. Puedes editar tu reseña.');
        return rows[0].id;
      });
      const fila = await leerResena(db, resultado);
      res.status(201).json({ resena: resenaPublica(fila, req.usuario.id), ...(await promedioDe(db, lugarId)) });
    }),
  );

  return router;
}

// Rutas bajo /resenas/{id}: editar o borrar la propia.
function crearRutaResenas({ db, sesion }) {
  const router = express.Router();
  router.use(sesion.autenticar);

  router.patch(
    '/:id',
    validar(idParam, 'params'),
    validar(esquemaCambio),
    ruta(async (req, res) => {
      const lugarId = await enTransaccion(db, async (cliente) => {
        const fila = await exigirPropia(cliente, req.params.id, req.usuario.id);
        const campos = Object.keys(req.body);
        await cliente.query(
          `UPDATE resenas SET ${campos.map((c, i) => `${c} = $${i + 2}`).join(', ')}, actualizado_en = now() WHERE id = $1`,
          [fila.id, ...campos.map((c) => req.body[c])],
        );
        return fila.lugar_id;
      });
      const fila = await leerResena(db, req.params.id);
      res.json({ resena: resenaPublica(fila, req.usuario.id), ...(await promedioDe(db, lugarId)) });
    }),
  );

  router.delete(
    '/:id',
    validar(idParam, 'params'),
    ruta(async (req, res) => {
      await enTransaccion(db, async (cliente) => {
        const fila = await exigirPropia(cliente, req.params.id, req.usuario.id);
        await cliente.query('DELETE FROM resenas WHERE id = $1', [fila.id]);
      });
      res.status(204).end();
    }),
  );

  return router;
}

// Rutas bajo /admin/resenas: moderación (CA-08).
function crearRutaAdminResenas({ db, sesion }) {
  const router = express.Router();
  router.use('/resenas', sesion.autenticar, sesion.exigirRol('ADMIN'));

  router.get(
    '/resenas',
    validar(esquemaListadoAdmin, 'query'),
    ruta(async (req, res) => {
      const { estado, lugarId, pagina, tamano } = req.consulta;
      const condicion = '($1::text IS NULL OR r.estado = $1) AND ($2::int IS NULL OR r.lugar_id = $2)';
      const valores = [estado ?? null, lugarId ?? null];
      const total = await db.query(`SELECT count(*)::int AS n FROM resenas r WHERE ${condicion}`, valores);
      const { rows } = await db.query(
        `SELECT ${COLUMNAS_RESENA}, l.nombre AS lugar_nombre ${DESDE_RESENA} JOIN lugares l ON l.id = r.lugar_id
          WHERE ${condicion} ORDER BY r.creado_en DESC, r.id DESC LIMIT $3 OFFSET $4`,
        [...valores, tamano, (pagina - 1) * tamano],
      );
      res.json({
        datos: rows.map((f) => ({ ...resenaAdmin(f), lugarNombre: f.lugar_nombre })),
        pagina,
        tamano,
        total: total.rows[0].n,
      });
    }),
  );

  // PATCH /admin/resenas/{id}: ocultar (con motivo) o volver a mostrar. Queda en auditoría.
  router.patch(
    '/resenas/:id',
    validar(idParam, 'params'),
    validar(esquemaModeracion),
    ruta(async (req, res) => {
      const { estado, motivo } = req.body;
      await enTransaccion(db, async (cliente) => {
        const antes = await leerResena(cliente, req.params.id, { bloquear: true });
        if (!antes) throw errores.noEncontrado('Reseña no encontrada');
        const nuevoMotivo = estado === 'OCULTA' ? motivo : null;
        await cliente.query('UPDATE resenas SET estado = $2, motivo_moderacion = $3 WHERE id = $1', [antes.id, estado, nuevoMotivo]);
        await audit(cliente, {
          usuarioId: req.usuario.id,
          accion: estado === 'OCULTA' ? 'OCULTAR_RESENA' : 'MOSTRAR_RESENA',
          entidad: 'resenas',
          entidadId: antes.id,
          detalle: {
            lugarId: antes.lugar_id,
            antes: { estado: antes.estado, motivo: antes.motivo_moderacion },
            despues: { estado, motivo: nuevoMotivo },
          },
        });
      });
      const fila = await leerResena(db, req.params.id);
      res.json({ resena: resenaAdmin(fila), ...(await promedioDe(db, fila.lugar_id)) });
    }),
  );

  return router;
}

module.exports = { crearRutaResenasLugar, crearRutaResenas, crearRutaAdminResenas };
