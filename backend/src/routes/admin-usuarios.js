const express = require('express');
const bcrypt = require('bcryptjs');
const ruta = require('../utils/ruta');
const validar = require('../utils/validar');
const audit = require('../utils/audit');
const { enTransaccion } = require('../config/db');
const { errores } = require('../utils/errores');
const { generarClaveTemporal } = require('../utils/tokens');
const { usuarioPublico, COLUMNAS_USUARIO } = require('../utils/usuarios');
const { aSlug } = require('../utils/texto');
const { categoriaPublica, COLUMNAS_CATEGORIA } = require('./categorias');
const { z, idParam, paginacion, ROLES, TIPOS_CATEGORIA } = require('../utils/esquemas');

const esquemaListado = z.object({
  q: z.string().trim().max(100).optional(),
  rol: z.enum(ROLES, { error: 'El rol debe ser USUARIO, RESPONSABLE o ADMIN' }).optional(),
  ...paginacion,
});

const esquemaCambioUsuario = z
  .object({
    rol: z.enum(ROLES, { error: 'El rol debe ser USUARIO, RESPONSABLE o ADMIN' }).optional(),
    activo: z.boolean({ error: 'activo debe ser true o false' }).optional(),
  })
  .refine((d) => d.rol !== undefined || d.activo !== undefined, { message: 'Envía rol, activo o ambos' });

const nombreCategoria = z.string().trim().min(2, 'El nombre debe tener al menos 2 caracteres').max(60, 'Máximo 60 caracteres');
const descripcionCategoria = z.string().trim().max(300, 'Máximo 300 caracteres').nullable();

const esquemaNuevaCategoria = z.object({
  nombre: nombreCategoria,
  tipo: z.enum(TIPOS_CATEGORIA, { error: 'El tipo debe ser ATRACTIVO o NEGOCIO' }),
  descripcion: descripcionCategoria.optional(),
});

const esquemaCambioCategoria = z
  .object({
    nombre: nombreCategoria.optional(),
    descripcion: descripcionCategoria.optional(),
    activa: z.boolean({ error: 'activa debe ser true o false' }).optional(),
  })
  .refine((d) => Object.keys(d).length > 0, { message: 'Envía al menos un campo para cambiar' });

// Administración de usuarios, roles y categorías (RF-14, parte de I1). Todo exige rol ADMIN
// y cada cambio queda en la tabla auditoria dentro de la misma transacción.
function crearRutaAdminUsuarios({ db, sesion, bcryptRondas }) {
  const router = express.Router();
  // Solo en sus rutas: /admin también lo usan I2 e I4 con sus propios routers.
  router.use(['/usuarios', '/categorias'], sesion.autenticar, sesion.exigirRol('ADMIN'));

  // GET /admin/usuarios?q=&rol=&pagina=&tamano=
  router.get(
    '/usuarios',
    validar(esquemaListado, 'query'),
    ruta(async (req, res) => {
      const { q, rol, pagina, tamano } = req.consulta;
      const filtro = q ? `%${q.toLowerCase()}%` : null;
      const condicion = `($1::text IS NULL OR lower(nombre) LIKE $1 OR lower(correo) LIKE $1)
                         AND ($2::text IS NULL OR rol = $2)`;
      const [lista, conteo] = await Promise.all([
        db.query(
          `SELECT ${COLUMNAS_USUARIO} FROM usuarios WHERE ${condicion} ORDER BY id LIMIT $3 OFFSET $4`,
          [filtro, rol ?? null, tamano, (pagina - 1) * tamano],
        ),
        db.query(`SELECT count(*)::int AS total FROM usuarios WHERE ${condicion}`, [filtro, rol ?? null]),
      ]);
      res.json({ datos: lista.rows.map(usuarioPublico), pagina, tamano, total: conteo.rows[0].total });
    }),
  );

  // PATCH /admin/usuarios/{id}: cambiar rol, activar o desactivar.
  router.patch(
    '/usuarios/:id',
    validar(idParam, 'params'),
    validar(esquemaCambioUsuario),
    ruta(async (req, res) => {
      const { id } = req.params;
      const { rol, activo } = req.body;
      const esElMismo = id === req.usuario.id;
      if (esElMismo && ((rol && rol !== 'ADMIN') || activo === false)) {
        throw errores.conflicto(
          'OPERACION_NO_PERMITIDA',
          'Un administrador no puede quitarse su propio rol ni desactivar su propia cuenta',
        );
      }

      const actualizado = await enTransaccion(db, async (cliente) => {
        const antes = await cliente.query(`SELECT ${COLUMNAS_USUARIO} FROM usuarios WHERE id = $1 FOR UPDATE`, [id]);
        if (!antes.rows[0]) throw errores.noEncontrado('Usuario no encontrado');
        const previo = antes.rows[0];

        const { rows } = await cliente.query(
          `UPDATE usuarios SET rol = COALESCE($2, rol), activo = COALESCE($3, activo), actualizado_en = now()
            WHERE id = $1 RETURNING ${COLUMNAS_USUARIO}`,
          [id, rol ?? null, activo ?? null],
        );
        const nuevo = rows[0];
        if (previo.rol !== nuevo.rol) {
          await audit(cliente, {
            usuarioId: req.usuario.id, accion: 'CAMBIAR_ROL', entidad: 'usuarios', entidadId: id,
            detalle: { antes: previo.rol, despues: nuevo.rol },
          });
        }
        if (previo.activo !== nuevo.activo) {
          await audit(cliente, {
            usuarioId: req.usuario.id, accion: nuevo.activo ? 'ACTIVAR_USUARIO' : 'DESACTIVAR_USUARIO',
            entidad: 'usuarios', entidadId: id, detalle: { antes: previo.activo, despues: nuevo.activo },
          });
        }
        return nuevo;
      });
      res.json(usuarioPublico(actualizado));
    }),
  );

  // POST /admin/usuarios/{id}/clave-temporal: recuperación de cuenta ("flujo equivalente" de la guía §6).
  // La clave se muestra una sola vez; el usuario debe cambiarla al entrar y sus sesiones anteriores se cierran.
  router.post(
    '/usuarios/:id/clave-temporal',
    validar(idParam, 'params'),
    ruta(async (req, res) => {
      const { id } = req.params;
      const claveTemporal = generarClaveTemporal();
      const claveHash = await bcrypt.hash(claveTemporal, bcryptRondas);
      await enTransaccion(db, async (cliente) => {
        const { rowCount } = await cliente.query(
          `UPDATE usuarios SET clave_hash = $2, debe_cambiar_clave = TRUE,
                  sesiones_desde = date_trunc('second', now()), actualizado_en = now()
            WHERE id = $1`,
          [id, claveHash],
        );
        if (rowCount === 0) throw errores.noEncontrado('Usuario no encontrado');
        // La clave nunca se guarda en la auditoría.
        await audit(cliente, { usuarioId: req.usuario.id, accion: 'CLAVE_TEMPORAL', entidad: 'usuarios', entidadId: id });
      });
      res.json({
        claveTemporal,
        mensaje: 'Entrega esta clave a la persona. Deberá cambiarla al iniciar sesión.',
      });
    }),
  );

  // GET /admin/categorias: todas, también las inactivas, para poder volver a activarlas desde la app.
  router.get(
    '/categorias',
    ruta(async (_req, res) => {
      const { rows } = await db.query(`SELECT ${COLUMNAS_CATEGORIA} FROM categorias ORDER BY tipo, nombre`);
      res.json({ datos: rows.map(categoriaPublica) });
    }),
  );

  // POST /admin/categorias
  router.post(
    '/categorias',
    validar(esquemaNuevaCategoria),
    ruta(async (req, res) => {
      const { nombre, tipo, descripcion } = req.body;
      const categoria = await enTransaccion(db, async (cliente) => {
        const { rows } = await cliente.query(
          `INSERT INTO categorias (nombre, slug, tipo, descripcion) VALUES ($1, $2, $3, $4)
           ON CONFLICT DO NOTHING RETURNING ${COLUMNAS_CATEGORIA}`,
          [nombre, aSlug(nombre), tipo, descripcion ?? null],
        );
        if (!rows[0]) throw errores.conflicto('CATEGORIA_REPETIDA', 'Ya existe una categoría con ese nombre');
        await audit(cliente, {
          usuarioId: req.usuario.id, accion: 'CREAR_CATEGORIA', entidad: 'categorias', entidadId: rows[0].id,
          detalle: { despues: categoriaPublica(rows[0]) },
        });
        return rows[0];
      });
      res.status(201).json(categoriaPublica(categoria));
    }),
  );

  // PATCH /admin/categorias/{id}: renombrar, cambiar la descripción, activar o desactivar.
  router.patch(
    '/categorias/:id',
    validar(idParam, 'params'),
    validar(esquemaCambioCategoria),
    ruta(async (req, res) => {
      const { id } = req.params;
      const { nombre, descripcion, activa } = req.body;
      const categoria = await enTransaccion(db, async (cliente) => {
        const antes = await cliente.query(`SELECT ${COLUMNAS_CATEGORIA} FROM categorias WHERE id = $1 FOR UPDATE`, [id]);
        if (!antes.rows[0]) throw errores.noEncontrado('Categoría no encontrada');
        const { rows } = await cliente.query(
          `UPDATE categorias
              SET nombre = COALESCE($2, nombre),
                  slug = COALESCE($3, slug),
                  descripcion = CASE WHEN $4::boolean THEN $5 ELSE descripcion END,
                  activa = COALESCE($6, activa),
                  actualizado_en = now()
            WHERE id = $1 RETURNING ${COLUMNAS_CATEGORIA}`,
          [id, nombre ?? null, nombre ? aSlug(nombre) : null, descripcion !== undefined, descripcion ?? null, activa ?? null],
        );
        await audit(cliente, {
          usuarioId: req.usuario.id, accion: 'EDITAR_CATEGORIA', entidad: 'categorias', entidadId: id,
          detalle: { antes: categoriaPublica(antes.rows[0]), despues: categoriaPublica(rows[0]) },
        });
        return rows[0];
      });
      res.json(categoriaPublica(categoria));
    }),
  );

  return router;
}

module.exports = crearRutaAdminUsuarios;
