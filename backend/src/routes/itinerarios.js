const express = require('express');
const ruta = require('../utils/ruta');
const validar = require('../utils/validar');
const { errores } = require('../utils/errores');
const { z, idParam } = require('../utils/esquemas');
const { enTransaccion } = require('../config/db');
const { COLUMNAS_LUGAR, lugarResumen } = require('../utils/lugares');

// Módulo 5 (I3): itinerarios del usuario con sus paradas en orden (RF-07, RF-08, CA-04).
// Todo itinerario es de su dueño: un id ajeno responde 404, como si no existiera (CA-07).

const fecha = z
  .string({ error: 'La fecha es obligatoria' })
  .regex(/^\d{4}-\d{2}-\d{2}$/, 'La fecha debe tener el formato AAAA-MM-DD')
  .refine((valor) => !Number.isNaN(Date.parse(`${valor}T00:00:00Z`)), 'La fecha no es válida');

const nombreItinerario = z
  .string({ error: 'El nombre es obligatorio' })
  .trim()
  .min(3, 'El nombre debe tener al menos 3 caracteres')
  .max(100, 'El nombre no puede pasar de 100 caracteres');

// Un texto vacío borra la nota: así la app puede limpiarla sin enviar null.
const vacioEsNull = (valor) => valor || null;

const notas = z.string().trim().max(500, 'Las notas no pueden pasar de 500 caracteres').nullable().transform(vacioEsNull);
const notaParada = z.string().trim().max(300, 'La nota no puede pasar de 300 caracteres').nullable().transform(vacioEsNull);

const esquemaNuevo = z.object({ nombre: nombreItinerario, fecha, notas: notas.optional() });

const esquemaCambio = z
  .object({ nombre: nombreItinerario.optional(), fecha: fecha.optional(), notas: notas.optional() })
  .refine((d) => Object.keys(d).length > 0, { message: 'Envía al menos un campo para cambiar' });

const esquemaParada = z.object({
  lugarId: z.coerce.number({ error: 'lugarId debe ser un número' }).int().positive('lugarId debe ser positivo'),
  nota: notaParada.optional(),
});

const esquemaCambioParada = z
  .object({
    visitado: z.boolean({ error: 'visitado debe ser true o false' }).optional(),
    nota: notaParada.optional(),
  })
  .refine((d) => Object.keys(d).length > 0, { message: 'Envía visitado o nota' });

const esquemaOrden = z.object({
  paradas: z
    .array(z.number({ error: 'Cada parada debe ser un id numérico' }).int().positive(), { error: 'paradas debe ser una lista de ids' })
    .min(1, 'La lista de paradas no puede estar vacía'),
});

const paradaParams = z.object({
  id: idParam.shape.id,
  paradaId: z.coerce.number({ error: 'El id de la parada debe ser un número' }).int().positive(),
});

const COLUMNAS_ITINERARIO = `i.id, i.nombre, to_char(i.fecha, 'YYYY-MM-DD') AS fecha, i.notas, i.creado_en, i.actualizado_en,
  (SELECT count(*)::int FROM itinerario_paradas p WHERE p.itinerario_id = i.id) AS total_paradas,
  (SELECT count(*)::int FROM itinerario_paradas p WHERE p.itinerario_id = i.id AND p.visitado) AS total_visitadas,
  (SELECT img.url FROM itinerario_paradas p JOIN imagenes_lugar img ON img.lugar_id = p.lugar_id
    WHERE p.itinerario_id = i.id ORDER BY p.orden, img.orden, img.id LIMIT 1) AS portada`;

function itinerarioResumen(fila) {
  return {
    id: fila.id,
    nombre: fila.nombre,
    fecha: fila.fecha,
    notas: fila.notas,
    totalParadas: fila.total_paradas,
    totalVisitadas: fila.total_visitadas,
    // Foto de la primera parada que tenga una: es la portada de la tarjeta en la agenda.
    portada: fila.portada,
    creadoEn: fila.creado_en,
    actualizadoEn: fila.actualizado_en,
  };
}

// Lee un itinerario solo si es del usuario. Devuelve null si no existe o es ajeno.
async function leerPropio(db, id, usuarioId, { bloquear = false } = {}) {
  const { rows } = await db.query(
    `SELECT ${COLUMNAS_ITINERARIO} FROM itinerarios i WHERE i.id = $1 AND i.usuario_id = $2 ${bloquear ? 'FOR UPDATE' : ''}`,
    [id, usuarioId],
  );
  return rows[0] ?? null;
}

async function exigirPropio(db, id, usuarioId, opciones) {
  const fila = await leerPropio(db, id, usuarioId, opciones);
  if (!fila) throw errores.noEncontrado('Itinerario no encontrado');
  return fila;
}

async function leerParadas(db, itinerarioId) {
  const { rows } = await db.query(
    `SELECT p.id AS parada_id, p.orden, p.nota, p.visitado, ${COLUMNAS_LUGAR}
       FROM itinerario_paradas p
       JOIN lugares l ON l.id = p.lugar_id
       JOIN categorias c ON c.id = l.categoria_id
      WHERE p.itinerario_id = $1
      ORDER BY p.orden, p.id`,
    [itinerarioId],
  );
  return rows.map((f) => ({
    id: f.parada_id,
    orden: f.orden,
    nota: f.nota,
    visitado: f.visitado,
    // Si el administrador ocultó el lugar después de agregarlo, la parada sigue, pero marcada.
    publicado: f.estado === 'PUBLICADO',
    lugar: lugarResumen(f),
  }));
}

async function itinerarioCompleto(db, fila) {
  return { ...itinerarioResumen(fila), paradas: await leerParadas(db, fila.id) };
}

// Deja las paradas numeradas 1, 2, 3... sin huecos (después de quitar una).
async function renumerar(db, itinerarioId) {
  await db.query(
    `UPDATE itinerario_paradas p SET orden = n.nuevo
       FROM (SELECT id, row_number() OVER (ORDER BY orden, id) AS nuevo FROM itinerario_paradas WHERE itinerario_id = $1) n
      WHERE p.id = n.id`,
    [itinerarioId],
  );
}

async function tocar(db, itinerarioId) {
  await db.query('UPDATE itinerarios SET actualizado_en = now() WHERE id = $1', [itinerarioId]);
}

function crearRutaItinerarios({ db, sesion }) {
  const router = express.Router();
  router.use(sesion.autenticar);

  // GET /itinerarios: los del usuario, por fecha (vista de agenda).
  router.get(
    '/',
    ruta(async (req, res) => {
      const { rows } = await db.query(
        `SELECT ${COLUMNAS_ITINERARIO} FROM itinerarios i WHERE i.usuario_id = $1 ORDER BY i.fecha, i.id`,
        [req.usuario.id],
      );
      res.json({ datos: rows.map(itinerarioResumen) });
    }),
  );

  // POST /itinerarios: nombre y fecha.
  router.post(
    '/',
    validar(esquemaNuevo),
    ruta(async (req, res) => {
      const { nombre, fecha: dia, notas: texto } = req.body;
      const { rows } = await db.query(
        'INSERT INTO itinerarios (usuario_id, nombre, fecha, notas) VALUES ($1, $2, $3, $4) RETURNING id',
        [req.usuario.id, nombre, dia, texto ?? null],
      );
      const fila = await leerPropio(db, rows[0].id, req.usuario.id);
      res.status(201).json(await itinerarioCompleto(db, fila));
    }),
  );

  router.get(
    '/:id',
    validar(idParam, 'params'),
    ruta(async (req, res) => {
      const fila = await exigirPropio(db, req.params.id, req.usuario.id);
      res.json(await itinerarioCompleto(db, fila));
    }),
  );

  router.patch(
    '/:id',
    validar(idParam, 'params'),
    validar(esquemaCambio),
    ruta(async (req, res) => {
      const { id } = req.params;
      await exigirPropio(db, id, req.usuario.id);
      const campos = Object.keys(req.body);
      await db.query(
        `UPDATE itinerarios SET ${campos.map((c, i) => `${c} = $${i + 2}`).join(', ')}, actualizado_en = now()
          WHERE id = $1`,
        [id, ...campos.map((c) => req.body[c])],
      );
      res.json(await itinerarioCompleto(db, await leerPropio(db, id, req.usuario.id)));
    }),
  );

  router.delete(
    '/:id',
    validar(idParam, 'params'),
    ruta(async (req, res) => {
      const { rowCount } = await db.query('DELETE FROM itinerarios WHERE id = $1 AND usuario_id = $2', [
        req.params.id,
        req.usuario.id,
      ]);
      if (rowCount === 0) throw errores.noEncontrado('Itinerario no encontrado');
      res.status(204).end();
    }),
  );

  // POST /itinerarios/{id}/paradas: agrega un lugar publicado al final.
  router.post(
    '/:id/paradas',
    validar(idParam, 'params'),
    validar(esquemaParada),
    ruta(async (req, res) => {
      const { id } = req.params;
      const resultado = await enTransaccion(db, async (cliente) => {
        await exigirPropio(cliente, id, req.usuario.id, { bloquear: true });
        const lugar = await cliente.query("SELECT id FROM lugares WHERE id = $1 AND estado = 'PUBLICADO'", [req.body.lugarId]);
        if (!lugar.rows[0]) {
          throw errores.validacion([{ campo: 'lugarId', mensaje: 'El lugar no existe o no está publicado' }]);
        }
        const { rows } = await cliente.query(
          `INSERT INTO itinerario_paradas (itinerario_id, lugar_id, orden, nota)
           SELECT $1, $2, coalesce(max(orden), 0) + 1, $3 FROM itinerario_paradas WHERE itinerario_id = $1
           ON CONFLICT (itinerario_id, lugar_id) DO NOTHING RETURNING id`,
          [id, req.body.lugarId, req.body.nota ?? null],
        );
        if (!rows[0]) throw errores.conflicto('PARADA_REPETIDA', 'Ese lugar ya está en el itinerario');
        await tocar(cliente, id);
        return itinerarioCompleto(cliente, await leerPropio(cliente, id, req.usuario.id));
      });
      res.status(201).json(resultado);
    }),
  );

  // PUT /itinerarios/{id}/orden: { paradas: [ids en el nuevo orden] }. Deben estar todas, sin repetir.
  router.put(
    '/:id/orden',
    validar(idParam, 'params'),
    validar(esquemaOrden),
    ruta(async (req, res) => {
      const { id } = req.params;
      const nuevoOrden = req.body.paradas;
      const resultado = await enTransaccion(db, async (cliente) => {
        await exigirPropio(cliente, id, req.usuario.id, { bloquear: true });
        const actuales = (await cliente.query('SELECT id FROM itinerario_paradas WHERE itinerario_id = $1', [id])).rows
          .map((r) => r.id);
        const mismas = new Set(nuevoOrden).size === nuevoOrden.length
          && nuevoOrden.length === actuales.length
          && nuevoOrden.every((p) => actuales.includes(p));
        if (!mismas) {
          throw errores.validacion([{ campo: 'paradas', mensaje: 'Envía todas las paradas del itinerario, una vez cada una' }]);
        }
        await cliente.query(
          `UPDATE itinerario_paradas p SET orden = n.orden
             FROM unnest($2::int[]) WITH ORDINALITY AS n(id, orden)
            WHERE p.id = n.id AND p.itinerario_id = $1`,
          [id, nuevoOrden],
        );
        await tocar(cliente, id);
        return itinerarioCompleto(cliente, await leerPropio(cliente, id, req.usuario.id));
      });
      res.json(resultado);
    }),
  );

  // PATCH /itinerarios/{id}/paradas/{paradaId}: marcar visitado o cambiar la nota.
  router.patch(
    '/:id/paradas/:paradaId',
    validar(paradaParams, 'params'),
    validar(esquemaCambioParada),
    ruta(async (req, res) => {
      const { id, paradaId } = req.params;
      await exigirPropio(db, id, req.usuario.id);
      const campos = Object.keys(req.body);
      const { rowCount } = await db.query(
        `UPDATE itinerario_paradas SET ${campos.map((c, i) => `${c} = $${i + 3}`).join(', ')}
          WHERE id = $1 AND itinerario_id = $2`,
        [paradaId, id, ...campos.map((c) => req.body[c])],
      );
      if (rowCount === 0) throw errores.noEncontrado('Parada no encontrada');
      await tocar(db, id);
      res.json(await itinerarioCompleto(db, await leerPropio(db, id, req.usuario.id)));
    }),
  );

  // DELETE /itinerarios/{id}/paradas/{paradaId}: quita la parada y renumera las demás.
  router.delete(
    '/:id/paradas/:paradaId',
    validar(paradaParams, 'params'),
    ruta(async (req, res) => {
      const { id, paradaId } = req.params;
      const resultado = await enTransaccion(db, async (cliente) => {
        await exigirPropio(cliente, id, req.usuario.id, { bloquear: true });
        const { rowCount } = await cliente.query('DELETE FROM itinerario_paradas WHERE id = $1 AND itinerario_id = $2', [
          paradaId,
          id,
        ]);
        if (rowCount === 0) throw errores.noEncontrado('Parada no encontrada');
        await renumerar(cliente, id);
        await tocar(cliente, id);
        return itinerarioCompleto(cliente, await leerPropio(cliente, id, req.usuario.id));
      });
      res.json(resultado);
    }),
  );

  return router;
}

module.exports = crearRutaItinerarios;
