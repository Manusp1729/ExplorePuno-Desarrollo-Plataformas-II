const express = require('express');
const ruta = require('../utils/ruta');
const validar = require('../utils/validar');
const audit = require('../utils/audit');
const { enTransaccion } = require('../config/db');
const { errores } = require('../utils/errores');
const { aSlug } = require('../utils/texto');
const { z, idParam, paginacion } = require('../utils/esquemas');
const { camposLugar, COLUMNA_DE } = require('../utils/esquemas-catalogo');
const { TIPOS_LUGAR, ESTADOS_LUGAR, COLUMNAS_LUGAR, lugarAdmin, leerImagenes, leerLugar } = require('../utils/lugares');
const { solicitudPublica, COLUMNAS_SOLICITUD, DESDE_SOLICITUD } = require('./negocios');

const ESTADOS_SOLICITUD = ['PENDIENTE', 'APROBADA', 'RECHAZADA'];

const esquemaListadoLugares = z.object({
  q: z.string().trim().max(100).optional(),
  tipo: z.enum(TIPOS_LUGAR, { error: 'El tipo debe ser ATRACTIVO o NEGOCIO' }).optional(),
  estado: z.enum(ESTADOS_LUGAR, { error: 'El estado debe ser BORRADOR, PUBLICADO u OCULTO' }).optional(),
  ...paginacion,
});

const esquemaNuevoLugar = z.object({
  tipo: camposLugar.tipo,
  categoriaId: camposLugar.categoriaId,
  nombre: camposLugar.nombre,
  descripcion: camposLugar.descripcion,
  latitud: camposLugar.latitud,
  longitud: camposLugar.longitud,
  recomendaciones: camposLugar.recomendaciones.optional(),
  direccion: camposLugar.direccion.optional(),
  distrito: camposLugar.distrito.optional(),
  horario: camposLugar.horario.optional(),
  telefono: camposLugar.telefono.optional(),
  sitioWeb: camposLugar.sitioWeb.optional(),
  precioReferencial: camposLugar.precioReferencial.optional(),
  estado: camposLugar.estado.default('BORRADOR'),
  esDemo: camposLugar.esDemo.default(false),
  fuente: camposLugar.fuente.optional(),
  imagenes: camposLugar.imagenes.default([]),
});

// En la edición todo es opcional, pero llega al menos un campo.
const esquemaCambioLugar = z
  .object(Object.fromEntries(Object.entries(camposLugar).map(([campo, esquema]) => [campo, esquema.optional()])))
  .refine((d) => Object.keys(d).length > 0, { message: 'Envía al menos un campo para cambiar' });

const esquemaAsignacion = z.object({
  usuarioId: z.coerce.number({ error: 'usuarioId debe ser un número' }).int().positive(),
});
const paramsResponsable = z.object({
  id: idParam.shape.id,
  usuarioId: idParam.shape.id,
});

const esquemaListadoSolicitudes = z.object({
  estado: z.enum(ESTADOS_SOLICITUD, { error: 'El estado debe ser PENDIENTE, APROBADA o RECHAZADA' }).optional(),
  ...paginacion,
});

const esquemaRevision = z
  .object({
    decision: z.enum(['APROBAR', 'RECHAZAR'], { error: 'La decisión debe ser APROBAR o RECHAZAR' }),
    motivo: z.string().trim().max(300, 'El motivo no puede pasar de 300 caracteres').optional(),
  })
  .refine((d) => d.decision !== 'RECHAZAR' || (d.motivo && d.motivo.length >= 5), {
    path: ['motivo'],
    message: 'Para rechazar escribe el motivo (al menos 5 caracteres)',
  });

// La categoría debe existir y ser del mismo tipo que el lugar (un hospedaje no va en "Arqueología").
async function comprobarCategoria(db, categoriaId, tipo) {
  const { rows } = await db.query('SELECT tipo FROM categorias WHERE id = $1', [categoriaId]);
  if (!rows[0]) throw errores.validacion([{ campo: 'categoriaId', mensaje: 'La categoría no existe' }]);
  if (rows[0].tipo !== tipo) {
    throw errores.validacion([{ campo: 'categoriaId', mensaje: `La categoría es de tipo ${rows[0].tipo} y el lugar es ${tipo}` }]);
  }
}

async function reemplazarImagenes(db, lugarId, imagenes) {
  await db.query('DELETE FROM imagenes_lugar WHERE lugar_id = $1', [lugarId]);
  for (const [orden, imagen] of imagenes.entries()) {
    await db.query(
      'INSERT INTO imagenes_lugar (lugar_id, url, descripcion, credito, orden) VALUES ($1, $2, $3, $4, $5)',
      [lugarId, imagen.url, imagen.descripcion, imagen.credito ?? null, orden],
    );
  }
}

// Aplica { campoApi: valor } a la fila del lugar. Devuelve la lista de columnas cambiadas.
async function actualizarLugar(db, id, cambios) {
  const columnas = Object.keys(cambios).filter((campo) => COLUMNA_DE[campo]);
  if (columnas.length === 0) return;
  const asignaciones = columnas.map((campo, i) => `${COLUMNA_DE[campo]} = $${i + 2}`);
  await db.query(
    `UPDATE lugares SET ${asignaciones.join(', ')}, actualizado_en = now() WHERE id = $1`,
    [id, ...columnas.map((campo) => cambios[campo])],
  );
}

// Solo los campos que cambiaron, para que la auditoría se lea fácil.
function diferencias(antes, despues) {
  const resultado = { antes: {}, despues: {} };
  for (const campo of Object.keys(despues)) {
    if (JSON.stringify(antes[campo]) !== JSON.stringify(despues[campo])) {
      resultado.antes[campo] = antes[campo];
      resultado.despues[campo] = despues[campo];
    }
  }
  return resultado;
}

// Módulo 8 (I2): administración del catálogo y de las solicitudes (RF-14). Solo ADMIN, con auditoría.
function crearRutaAdminCatalogo({ db, sesion }) {
  const router = express.Router();
  // /admin también lo usan I1 e I4: el permiso se pone solo sobre las rutas de este módulo.
  router.use(['/lugares', '/solicitudes'], sesion.autenticar, sesion.exigirRol('ADMIN'));

  // GET /admin/lugares?q=&tipo=&estado=: todos los lugares, también los BORRADOR y OCULTO.
  router.get(
    '/lugares',
    validar(esquemaListadoLugares, 'query'),
    ruta(async (req, res) => {
      const { q, tipo, estado, pagina, tamano } = req.consulta;
      const condicion = `($1::text IS NULL OR lower(l.nombre) LIKE $1)
                         AND ($2::text IS NULL OR l.tipo = $2) AND ($3::text IS NULL OR l.estado = $3)`;
      const valores = [q ? `%${q.toLowerCase()}%` : null, tipo ?? null, estado ?? null];
      const [lista, conteo] = await Promise.all([
        db.query(
          `SELECT ${COLUMNAS_LUGAR} FROM lugares l JOIN categorias c ON c.id = l.categoria_id
            WHERE ${condicion} ORDER BY l.id LIMIT $4 OFFSET $5`,
          [...valores, tamano, (pagina - 1) * tamano],
        ),
        db.query(`SELECT count(*)::int AS total FROM lugares l WHERE ${condicion}`, valores),
      ]);
      res.json({ datos: lista.rows.map((f) => lugarAdmin(f)), pagina, tamano, total: conteo.rows[0].total });
    }),
  );

  // GET /admin/lugares/{id}: la ficha en cualquier estado, con sus imágenes.
  router.get(
    '/lugares/:id',
    validar(idParam, 'params'),
    ruta(async (req, res) => {
      const fila = await leerLugar(db, req.params.id);
      if (!fila) throw errores.noEncontrado('Lugar no encontrado');
      res.json(lugarAdmin(fila, await leerImagenes(db, fila.id)));
    }),
  );

  // POST /admin/lugares: crea un atractivo o negocio (por defecto en BORRADOR).
  router.post(
    '/lugares',
    validar(esquemaNuevoLugar),
    ruta(async (req, res) => {
      const { imagenes, ...datos } = req.body;
      await comprobarCategoria(db, datos.categoriaId, datos.tipo);
      const creado = await enTransaccion(db, async (cliente) => {
        const columnas = Object.keys(datos).filter((campo) => COLUMNA_DE[campo]);
        const { rows } = await cliente.query(
          `INSERT INTO lugares (slug, creado_por, ${columnas.map((c) => COLUMNA_DE[c]).join(', ')})
           VALUES ($1, $2, ${columnas.map((_, i) => `$${i + 3}`).join(', ')})
           ON CONFLICT (slug) DO NOTHING RETURNING id`,
          [aSlug(datos.nombre), req.usuario.id, ...columnas.map((c) => datos[c])],
        );
        if (!rows[0]) throw errores.conflicto('LUGAR_REPETIDO', 'Ya existe un lugar con ese nombre');
        await reemplazarImagenes(cliente, rows[0].id, imagenes);
        const fila = await leerLugar(cliente, rows[0].id);
        const lugar = lugarAdmin(fila, await leerImagenes(cliente, fila.id));
        await audit(cliente, {
          usuarioId: req.usuario.id, accion: 'CREAR_LUGAR', entidad: 'lugares', entidadId: lugar.id,
          detalle: { despues: { nombre: lugar.nombre, tipo: lugar.tipo, estado: lugar.estado } },
        });
        return lugar;
      });
      res.status(201).json(creado);
    }),
  );

  // PATCH /admin/lugares/{id}: editar datos, publicar u ocultar (estado). Si llegan imagenes, reemplazan a las anteriores.
  router.patch(
    '/lugares/:id',
    validar(idParam, 'params'),
    validar(esquemaCambioLugar),
    ruta(async (req, res) => {
      const { id } = req.params;
      const { imagenes, ...cambios } = req.body;
      const actualizado = await enTransaccion(db, async (cliente) => {
        const filaAntes = await leerLugar(cliente, id, { bloquear: true });
        if (!filaAntes) throw errores.noEncontrado('Lugar no encontrado');
        const antes = lugarAdmin(filaAntes, await leerImagenes(cliente, id));
        if (cambios.tipo !== undefined || cambios.categoriaId !== undefined) {
          await comprobarCategoria(cliente, cambios.categoriaId ?? antes.categoria.id, cambios.tipo ?? antes.tipo);
        }
        await actualizarLugar(cliente, id, cambios);
        if (imagenes !== undefined) await reemplazarImagenes(cliente, id, imagenes);

        const despues = lugarAdmin(await leerLugar(cliente, id), await leerImagenes(cliente, id));
        const comparables = (l) => ({
          ...Object.fromEntries(Object.keys(cambios).map((campo) => [campo, campo === 'categoriaId' ? l.categoria.id : l[campo]])),
          ...(imagenes !== undefined ? { imagenes: l.imagenes.map((i) => i.url) } : {}),
        });
        const detalle = diferencias(comparables(antes), comparables(despues));
        if (Object.keys(detalle.despues).length > 0) {
          await audit(cliente, {
            usuarioId: req.usuario.id,
            accion: detalle.despues.estado && Object.keys(detalle.despues).length === 1 ? `ESTADO_LUGAR_${despues.estado}` : 'EDITAR_LUGAR',
            entidad: 'lugares', entidadId: id, detalle,
          });
        }
        return despues;
      });
      res.json(actualizado);
    }),
  );

  // GET /admin/lugares/{id}/responsables
  router.get(
    '/lugares/:id/responsables',
    validar(idParam, 'params'),
    ruta(async (req, res) => {
      const lugar = await leerLugar(db, req.params.id);
      if (!lugar) throw errores.noEncontrado('Lugar no encontrado');
      const { rows } = await db.query(
        `SELECT u.id, u.nombre, u.correo, r.asignado_en FROM negocio_responsables r JOIN usuarios u ON u.id = r.usuario_id
          WHERE r.lugar_id = $1 ORDER BY u.nombre`,
        [req.params.id],
      );
      res.json({ datos: rows.map((r) => ({ id: r.id, nombre: r.nombre, correo: r.correo, asignadoEn: r.asignado_en })) });
    }),
  );

  // POST /admin/lugares/{id}/responsables: asigna un usuario con rol RESPONSABLE a un negocio.
  router.post(
    '/lugares/:id/responsables',
    validar(idParam, 'params'),
    validar(esquemaAsignacion),
    ruta(async (req, res) => {
      const { id } = req.params;
      const { usuarioId } = req.body;
      await enTransaccion(db, async (cliente) => {
        const lugar = await leerLugar(cliente, id);
        if (!lugar) throw errores.noEncontrado('Lugar no encontrado');
        if (lugar.tipo !== 'NEGOCIO') throw errores.conflicto('NO_ES_NEGOCIO', 'Solo los negocios tienen responsable');
        const usuario = await cliente.query('SELECT rol FROM usuarios WHERE id = $1', [usuarioId]);
        if (!usuario.rows[0]) throw errores.noEncontrado('Usuario no encontrado');
        if (usuario.rows[0].rol !== 'RESPONSABLE') {
          throw errores.conflicto('NO_ES_RESPONSABLE', 'Primero cambia el rol del usuario a RESPONSABLE en /admin/usuarios');
        }
        const { rowCount } = await cliente.query(
          `INSERT INTO negocio_responsables (lugar_id, usuario_id, asignado_por) VALUES ($1, $2, $3) ON CONFLICT DO NOTHING`,
          [id, usuarioId, req.usuario.id],
        );
        if (rowCount === 0) throw errores.conflicto('YA_ASIGNADO', 'Ese usuario ya es responsable de este negocio');
        await audit(cliente, {
          usuarioId: req.usuario.id, accion: 'ASIGNAR_RESPONSABLE', entidad: 'lugares', entidadId: id,
          detalle: { usuarioId },
        });
      });
      res.status(201).json({ lugarId: id, usuarioId, mensaje: 'Responsable asignado' });
    }),
  );

  // DELETE /admin/lugares/{id}/responsables/{usuarioId}
  router.delete(
    '/lugares/:id/responsables/:usuarioId',
    validar(paramsResponsable, 'params'),
    ruta(async (req, res) => {
      const { id, usuarioId } = req.params;
      await enTransaccion(db, async (cliente) => {
        const { rowCount } = await cliente.query(
          'DELETE FROM negocio_responsables WHERE lugar_id = $1 AND usuario_id = $2',
          [id, usuarioId],
        );
        if (rowCount === 0) throw errores.noEncontrado('Esa asignación no existe');
        await audit(cliente, {
          usuarioId: req.usuario.id, accion: 'QUITAR_RESPONSABLE', entidad: 'lugares', entidadId: id,
          detalle: { usuarioId },
        });
      });
      res.status(204).end();
    }),
  );

  // GET /admin/solicitudes?estado=PENDIENTE
  router.get(
    '/solicitudes',
    validar(esquemaListadoSolicitudes, 'query'),
    ruta(async (req, res) => {
      const { estado, pagina, tamano } = req.consulta;
      const [lista, conteo] = await Promise.all([
        db.query(
          `SELECT ${COLUMNAS_SOLICITUD} FROM ${DESDE_SOLICITUD}
            WHERE ($1::text IS NULL OR s.estado = $1) ORDER BY s.creado_en, s.id LIMIT $2 OFFSET $3`,
          [estado ?? null, tamano, (pagina - 1) * tamano],
        ),
        db.query('SELECT count(*)::int AS total FROM solicitudes_cambio s WHERE ($1::text IS NULL OR s.estado = $1)', [estado ?? null]),
      ]);
      res.json({ datos: lista.rows.map(solicitudPublica), pagina, tamano, total: conteo.rows[0].total });
    }),
  );

  // PATCH /admin/solicitudes/{id}: aprobar (aplica los cambios a la ficha en la misma transacción)
  // o rechazar (exige motivo). Una solicitud ya revisada responde 409.
  router.patch(
    '/solicitudes/:id',
    validar(idParam, 'params'),
    validar(esquemaRevision),
    ruta(async (req, res) => {
      const { id } = req.params;
      const { decision, motivo } = req.body;
      const revisada = await enTransaccion(db, async (cliente) => {
        const { rows } = await cliente.query('SELECT * FROM solicitudes_cambio WHERE id = $1 FOR UPDATE', [id]);
        const solicitud = rows[0];
        if (!solicitud) throw errores.noEncontrado('Solicitud no encontrada');
        if (solicitud.estado !== 'PENDIENTE') {
          throw errores.conflicto('SOLICITUD_REVISADA', `Esta solicitud ya fue ${solicitud.estado.toLowerCase()}`);
        }
        const aprobar = decision === 'APROBAR';
        if (aprobar) await actualizarLugar(cliente, solicitud.lugar_id, solicitud.cambios);
        await cliente.query(
          `UPDATE solicitudes_cambio SET estado = $2, motivo_rechazo = $3, revisado_por = $4, revisado_en = now() WHERE id = $1`,
          [id, aprobar ? 'APROBADA' : 'RECHAZADA', aprobar ? null : motivo, req.usuario.id],
        );
        await audit(cliente, {
          usuarioId: req.usuario.id,
          accion: aprobar ? 'APROBAR_SOLICITUD' : 'RECHAZAR_SOLICITUD',
          entidad: 'solicitudes_cambio',
          entidadId: id,
          detalle: { lugarId: solicitud.lugar_id, cambios: solicitud.cambios, ...(aprobar ? {} : { motivo }) },
        });
        const final = await cliente.query(`SELECT ${COLUMNAS_SOLICITUD} FROM ${DESDE_SOLICITUD} WHERE s.id = $1`, [id]);
        return solicitudPublica(final.rows[0]);
      });
      res.json(revisada);
    }),
  );

  return router;
}

module.exports = crearRutaAdminCatalogo;
