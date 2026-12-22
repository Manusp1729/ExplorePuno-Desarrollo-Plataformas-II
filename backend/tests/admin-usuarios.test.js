// Pasos 1.11 y 1.14: administración de usuarios y categorías, roles (403) y auditoría.
const assert = require('node:assert/strict');
const { pruebaBd } = require('./helpers/bd');

async function idDe(pool, correo) {
  const { rows } = await pool.query('SELECT id FROM usuarios WHERE correo = $1', [correo]);
  return rows[0].id;
}

pruebaBd('las rutas de administración responden 401 sin sesión y 403 con rol USUARIO o RESPONSABLE', async ({ api }) => {
  assert.equal((await api.get('/admin/usuarios')).status, 401);
  for (const correo of ['turista@explorepuno.pe', 'responsable@explorepuno.pe']) {
    const token = await api.login(correo);
    const r = await api.get('/admin/usuarios', { token });
    assert.equal(r.status, 403, correo);
    assert.equal(r.cuerpo.error.codigo, 'PROHIBIDO');
    assert.equal((await api.post('/admin/categorias', { nombre: 'X1', tipo: 'NEGOCIO' }, { token })).status, 403);
  }
});

pruebaBd('el admin lista usuarios con búsqueda y paginación, sin exponer la clave', async ({ api }) => {
  const token = await api.login('admin@explorepuno.pe');
  const r = await api.get('/admin/usuarios?q=turista&tamano=1', { token });
  assert.equal(r.status, 200);
  assert.equal(r.cuerpo.total, 2);
  assert.equal(r.cuerpo.datos.length, 1);
  assert.equal(r.cuerpo.tamano, 1);
  assert.equal(r.cuerpo.datos[0].clave_hash, undefined);
  assert.equal((await api.get('/admin/usuarios?pagina=0', { token })).status, 400);
});

pruebaBd('cambiar un rol queda en auditoría y vale de inmediato con el token anterior', async ({ api, pool }) => {
  const admin = await api.login('admin@explorepuno.pe');
  const turista2 = await api.login('turista2@explorepuno.pe');
  const id = await idDe(pool, 'turista2@explorepuno.pe');

  const r = await api.patch(`/admin/usuarios/${id}`, { rol: 'ADMIN' }, { token: admin });
  assert.equal(r.status, 200);
  assert.equal(r.cuerpo.rol, 'ADMIN');

  const { rows } = await pool.query(
    "SELECT usuario_id, detalle FROM auditoria WHERE accion = 'CAMBIAR_ROL' AND entidad_id = $1",
    [String(id)],
  );
  assert.equal(rows.length, 1);
  assert.deepEqual(rows[0].detalle, { antes: 'USUARIO', despues: 'ADMIN' });
  assert.equal(rows[0].usuario_id, await idDe(pool, 'admin@explorepuno.pe'));

  // El rol se lee de la base en cada solicitud: el token viejo ya tiene acceso de admin...
  assert.equal((await api.get('/admin/usuarios', { token: turista2 })).status, 200);
  // ...y al devolverlo a USUARIO lo pierde.
  await api.patch(`/admin/usuarios/${id}`, { rol: 'USUARIO' }, { token: admin });
  assert.equal((await api.get('/admin/usuarios', { token: turista2 })).status, 403);
});

pruebaBd('un admin no puede quitarse su rol ni desactivarse', async ({ api, pool }) => {
  const admin = await api.login('admin@explorepuno.pe');
  const id = await idDe(pool, 'admin@explorepuno.pe');
  const r1 = await api.patch(`/admin/usuarios/${id}`, { rol: 'USUARIO' }, { token: admin });
  assert.equal(r1.status, 409);
  assert.equal(r1.cuerpo.error.codigo, 'OPERACION_NO_PERMITIDA');
  assert.equal((await api.patch(`/admin/usuarios/${id}`, { activo: false }, { token: admin })).status, 409);
});

pruebaBd('desactivar una cuenta corta su sesión y su login', async ({ api, pool }) => {
  const admin = await api.login('admin@explorepuno.pe');
  await api.post('/auth/registro', { nombre: 'Para Desactivar', correo: 'desactivar@correo.pe', clave: 'Desact2026' });
  const token = await api.login('desactivar@correo.pe', 'Desact2026');
  const id = await idDe(pool, 'desactivar@correo.pe');

  assert.equal((await api.patch(`/admin/usuarios/${id}`, { activo: false }, { token: admin })).status, 200);
  assert.equal((await api.get('/auth/perfil', { token })).status, 401);
  const login = await api.post('/auth/login', { correo: 'desactivar@correo.pe', clave: 'Desact2026' });
  assert.equal(login.status, 403);

  const { rows } = await pool.query("SELECT 1 FROM auditoria WHERE accion = 'DESACTIVAR_USUARIO' AND entidad_id = $1", [String(id)]);
  assert.equal(rows.length, 1);
});

pruebaBd('validaciones del cambio de usuario: cuerpo vacío 400, rol inválido 400, id inexistente 404', async ({ api }) => {
  const admin = await api.login('admin@explorepuno.pe');
  assert.equal((await api.patch('/admin/usuarios/2', {}, { token: admin })).status, 400);
  assert.equal((await api.patch('/admin/usuarios/2', { rol: 'SUPERADMIN' }, { token: admin })).status, 400);
  assert.equal((await api.patch('/admin/usuarios/abc', { rol: 'USUARIO' }, { token: admin })).status, 400);
  assert.equal((await api.patch('/admin/usuarios/99999', { rol: 'USUARIO' }, { token: admin })).status, 404);
});

pruebaBd('turista2 entra con la clave temporal, debe cambiarla y su sesión anterior se cierra', async ({ api, pool }) => {
  const admin = await api.login('admin@explorepuno.pe');
  const sesionVieja = await api.login('turista2@explorepuno.pe');
  const id = await idDe(pool, 'turista2@explorepuno.pe');
  // El corte de sesiones es por segundo: se espera a que el token viejo quede en un segundo anterior.
  await new Promise((resolve) => setTimeout(resolve, 1100));

  const r = await api.post(`/admin/usuarios/${id}/clave-temporal`, undefined, { token: admin });
  assert.equal(r.status, 200);
  const { claveTemporal } = r.cuerpo;
  assert.match(claveTemporal, /^[A-Za-z2-9]{10}$/);

  assert.equal((await api.get('/auth/perfil', { token: sesionVieja })).status, 401);
  assert.equal((await api.post('/auth/login', { correo: 'turista2@explorepuno.pe', clave: 'ExplorePuno2026' })).status, 401);

  const login = await api.post('/auth/login', { correo: 'turista2@explorepuno.pe', clave: claveTemporal });
  assert.equal(login.status, 200);
  assert.equal(login.cuerpo.usuario.debeCambiarClave, true);

  const cambio = await api.patch('/auth/clave', { claveActual: claveTemporal, claveNueva: 'ExplorePuno2026' }, { token: login.cuerpo.token });
  assert.equal(cambio.status, 200);
  assert.equal((await api.get('/auth/perfil', { token: login.cuerpo.token })).cuerpo.debeCambiarClave, false);

  const { rows } = await pool.query("SELECT detalle FROM auditoria WHERE accion = 'CLAVE_TEMPORAL' AND entidad_id = $1", [String(id)]);
  assert.equal(rows.length, 1);
  assert.equal(rows[0].detalle, null, 'la clave temporal no se guarda en la auditoría');
});

pruebaBd('el admin crea y edita categorías con auditoría; GET /categorias muestra solo las activas', async ({ api, pool }) => {
  const admin = await api.login('admin@explorepuno.pe');

  const creada = await api.post('/admin/categorias', { nombre: 'Festividades', tipo: 'ATRACTIVO', descripcion: 'Candelaria' }, { token: admin });
  assert.equal(creada.status, 201);
  assert.equal(creada.cuerpo.slug, 'festividades');
  assert.equal((await api.post('/admin/categorias', { nombre: 'festividades', tipo: 'ATRACTIVO' }, { token: admin })).status, 409);
  assert.equal((await api.post('/admin/categorias', { nombre: 'Otra', tipo: 'PLAYA' }, { token: admin })).status, 400);

  const atractivos = await api.get('/categorias?tipo=ATRACTIVO');
  assert.equal(atractivos.status, 200);
  assert.ok(atractivos.cuerpo.datos.some((c) => c.slug === 'festividades'));
  assert.ok(atractivos.cuerpo.datos.every((c) => c.tipo === 'ATRACTIVO'));

  const id = creada.cuerpo.id;
  const editada = await api.patch(`/admin/categorias/${id}`, { nombre: 'Fiestas y danzas', activa: false }, { token: admin });
  assert.equal(editada.status, 200);
  assert.equal(editada.cuerpo.slug, 'fiestas-y-danzas');
  assert.equal(editada.cuerpo.descripcion, 'Candelaria', 'lo que no se envía no cambia');

  const todas = await api.get('/categorias');
  assert.ok(!todas.cuerpo.datos.some((c) => c.id === id), 'una categoría inactiva no aparece');
  const delAdmin = await api.get('/admin/categorias', { token: admin });
  assert.equal(delAdmin.status, 200);
  assert.equal(delAdmin.cuerpo.datos.find((c) => c.id === id)?.activa, false, 'el admin sí ve la inactiva');
  assert.equal((await api.get('/admin/categorias')).status, 401);
  assert.equal((await api.patch('/admin/categorias/99999', { activa: true }, { token: admin })).status, 404);

  const { rows } = await pool.query(
    "SELECT accion FROM auditoria WHERE entidad = 'categorias' AND entidad_id = $1 ORDER BY id",
    [String(id)],
  );
  assert.deepEqual(rows.map((r) => r.accion), ['CREAR_CATEGORIA', 'EDITAR_CATEGORIA']);
});

pruebaBd('/categorias es pública y trae las categorías demo de los dos tipos', async ({ api }) => {
  const r = await api.get('/categorias');
  assert.equal(r.status, 200);
  const tipos = new Set(r.cuerpo.datos.map((c) => c.tipo));
  assert.deepEqual([...tipos].sort(), ['ATRACTIVO', 'NEGOCIO']);
  assert.equal((await api.get('/categorias?tipo=PLAYA')).status, 400);
});
