// Pruebas de I2 (paso 2.12): CA-01 explorar y abrir detalle, CA-02 búsqueda y filtros,
// CA-08 el administrador actualiza un registro, y el responsable sobre un negocio ajeno.
// La tabla de resultados está en docs/06-pruebas/ca01-ca02-ca08-catalogo.md.
const assert = require('node:assert/strict');
const { pruebaBd } = require('./helpers/bd');

async function idPorSlug(pool, slug) {
  const { rows } = await pool.query('SELECT id FROM lugares WHERE slug = $1', [slug]);
  return rows[0].id;
}

pruebaBd('datos demo: 10 atractivos reales y negocios demo de las cuatro clases', async ({ pool }) => {
  const { rows } = await pool.query(
    `SELECT l.tipo, c.slug, l.es_demo, l.fuente FROM lugares l JOIN categorias c ON c.id = l.categoria_id`,
  );
  const atractivos = rows.filter((r) => r.tipo === 'ATRACTIVO');
  const negocios = rows.filter((r) => r.tipo === 'NEGOCIO');
  assert.equal(atractivos.length, 10);
  assert.ok(atractivos.every((r) => !r.es_demo), 'los atractivos son lugares reales');
  assert.ok(negocios.every((r) => r.es_demo), 'todos los negocios son ficticios y van marcados como demo');
  assert.deepEqual(
    [...new Set(negocios.map((r) => r.slug))].sort(),
    ['hospedaje', 'restaurante', 'servicio-turistico', 'transporte'],
  );
  assert.ok(rows.every((r) => r.fuente), 'cada lugar dice de dónde salió');
});

pruebaBd('datos demo: volver a sembrar no duplica lugares', async ({ pool }) => {
  const antes = (await pool.query('SELECT count(*)::int AS n FROM lugares')).rows[0].n;
  await require('../db/seeds/002_lugares_negocios').sembrar(pool);
  const despues = (await pool.query('SELECT count(*)::int AS n FROM lugares')).rows[0].n;
  assert.equal(despues, antes);
});

pruebaBd('CA-01: el visitante explora la lista y abre la ficha de un lugar', async ({ api, pool }) => {
  const lista = await api.get('/lugares');
  assert.equal(lista.status, 200);
  assert.equal(lista.cuerpo.pagina, 1);
  assert.equal(lista.cuerpo.tamano, 20, 'páginas de 20 por defecto (RNF-03)');
  assert.equal(lista.cuerpo.total, 14, '10 atractivos y 4 negocios publicados');
  const tarjeta = lista.cuerpo.datos.find((l) => l.nombre === 'Complejo arqueológico de Sillustani');
  assert.ok(tarjeta);
  for (const campo of ['id', 'tipo', 'categoria', 'latitud', 'longitud', 'promedio', 'totalResenas', 'esDemo']) {
    assert.ok(campo in tarjeta, `la tarjeta trae ${campo}`);
  }

  const ficha = await api.get(`/lugares/${tarjeta.id}`);
  assert.equal(ficha.status, 200);
  assert.equal(ficha.cuerpo.nombre, 'Complejo arqueológico de Sillustani');
  assert.equal(ficha.cuerpo.categoria.slug, 'arqueologia');
  for (const campo of ['descripcion', 'recomendaciones', 'horario', 'telefono', 'sitioWeb', 'imagenes', 'fuente']) {
    assert.ok(campo in ficha.cuerpo, `la ficha trae ${campo}`);
  }
  assert.ok(Array.isArray(ficha.cuerpo.imagenes));

  // Un negocio demo llega marcado para que la Ficha muestre "Dato de muestra".
  const restaurante = await api.get(`/lugares/${await idPorSlug(pool, 'demo-restaurante-totora')}`);
  assert.equal(restaurante.cuerpo.esDemo, true);
  assert.equal(restaurante.cuerpo.telefono, '+51 951 000 001');
});

pruebaBd('CA-01: lo OCULTO o en BORRADOR no aparece en la lista y su ficha responde 404', async ({ api, pool }) => {
  const oculto = await idPorSlug(pool, 'demo-cafe-cerrado');
  const lista = await api.get('/lugares?tamano=100');
  assert.ok(!lista.cuerpo.datos.some((l) => l.id === oculto));
  assert.equal((await api.get(`/lugares/${oculto}`)).status, 404);
  assert.equal((await api.get('/lugares/999999')).status, 404);
  assert.equal((await api.get('/lugares/abc')).status, 400);
});

pruebaBd('CA-02: búsqueda por texto sin importar tildes ni mayúsculas', async ({ api }) => {
  const r = await api.get('/lugares?q=AMANTANI');
  assert.equal(r.status, 200);
  assert.ok(r.cuerpo.datos.some((l) => l.nombre === 'Isla Amantaní'));
  const nada = await api.get('/lugares?q=zzzz-no-existe');
  assert.equal(nada.cuerpo.total, 0);
  assert.deepEqual(nada.cuerpo.datos, []);
});

pruebaBd('CA-02: filtros por tipo y por categoría (id o slug)', async ({ api, pool }) => {
  const negocios = await api.get('/lugares?tipo=NEGOCIO');
  assert.equal(negocios.cuerpo.total, 4);
  assert.ok(negocios.cuerpo.datos.every((l) => l.tipo === 'NEGOCIO'));

  const arqueologia = await api.get('/lugares?categoria=arqueologia');
  assert.deepEqual(arqueologia.cuerpo.datos.map((l) => l.nombre).sort(), [
    'Complejo arqueológico de Cutimbo',
    'Complejo arqueológico de Sillustani',
  ]);
  const idCategoria = (await pool.query("SELECT id FROM categorias WHERE slug = 'arqueologia'")).rows[0].id;
  assert.equal((await api.get(`/lugares?categoria=${idCategoria}`)).cuerpo.total, 2);

  const combinado = await api.get('/lugares?tipo=ATRACTIVO&categoria=turismo-vivencial&q=taquile');
  assert.deepEqual(combinado.cuerpo.datos.map((l) => l.nombre), ['Isla Taquile']);

  assert.equal((await api.get('/lugares?tipo=HOTEL')).status, 400);
});

pruebaBd('CA-02: con 5 por página, "Cargar más" recorre todos los lugares sin repetir', async ({ api }) => {
  const vistos = [];
  let pagina = 1;
  let total;
  do {
    const r = await api.get(`/lugares?tamano=5&pagina=${pagina}`);
    assert.equal(r.status, 200);
    total = r.cuerpo.total;
    vistos.push(...r.cuerpo.datos.map((l) => l.id));
    pagina += 1;
  } while (vistos.length < total && pagina < 10);
  assert.equal(vistos.length, 14);
  assert.equal(new Set(vistos).size, 14);
});

pruebaBd('RNF-03: GET /lugares responde en menos de 1 s', async ({ api }) => {
  const inicio = process.hrtime.bigint();
  const r = await api.get('/lugares');
  const ms = Number(process.hrtime.bigint() - inicio) / 1e6;
  assert.equal(r.status, 200);
  assert.ok(ms < 1000, `tardó ${ms.toFixed(1)} ms`);
});

pruebaBd('RF-13: el responsable ve su restaurante y pide un cambio que queda pendiente', async ({ api }) => {
  const token = await api.login('responsable@explorepuno.pe');
  const mios = await api.get('/negocios/mios', { token });
  assert.equal(mios.status, 200);
  assert.deepEqual(mios.cuerpo.datos.map((n) => n.nombre), ['Restaurante La Totora (demo)']);
  const negocio = mios.cuerpo.datos[0];

  const r = await api.post(`/negocios/${negocio.id}/solicitudes`, { horario: 'Lunes a domingo, 10:00 a 23:00' }, { token });
  assert.equal(r.status, 201);
  assert.equal(r.cuerpo.estado, 'PENDIENTE');
  assert.deepEqual(r.cuerpo.cambios, { horario: 'Lunes a domingo, 10:00 a 23:00' });

  // Una segunda solicitud espera a que se revise la primera.
  const otra = await api.post(`/negocios/${negocio.id}/solicitudes`, { telefono: '+51 951 111 222' }, { token });
  assert.equal(otra.status, 409);

  const despues = await api.get('/negocios/mios', { token });
  assert.equal(despues.cuerpo.datos[0].solicitudes[0].estado, 'PENDIENTE');
  // La ficha pública no cambia hasta que el administrador apruebe.
  assert.equal((await api.get(`/lugares/${negocio.id}`)).cuerpo.horario, 'Lunes a domingo, 11:00 a 22:00');
});

pruebaBd('RF-13: la solicitud se valida antes de guardarse', async ({ api, pool }) => {
  const token = await api.login('responsable@explorepuno.pe');
  const id = await idPorSlug(pool, 'demo-restaurante-totora');
  const vacia = await api.post(`/negocios/${id}/solicitudes`, {}, { token });
  assert.equal(vacia.status, 400);
  const mala = await api.post(`/negocios/${id}/solicitudes`, { sitioWeb: 'no-es-una-web', telefono: 'abc' }, { token });
  assert.equal(mala.status, 400);
  const campos = mala.cuerpo.error.detalles.map((d) => d.campo).sort();
  assert.deepEqual(campos, ['sitioWeb', 'telefono']);
});

pruebaBd('el responsable no puede pedir cambios sobre un negocio ajeno (403) ni sobre un atractivo (404)', async ({ api, pool }) => {
  const token = await api.login('responsable@explorepuno.pe');
  const hostal = await idPorSlug(pool, 'demo-hostal-lago-azul');
  const r = await api.post(`/negocios/${hostal}/solicitudes`, { horario: 'Abierto siempre' }, { token });
  assert.equal(r.status, 403);
  assert.equal(r.cuerpo.error.codigo, 'PROHIBIDO');

  const sillustani = await idPorSlug(pool, 'complejo-arqueologico-de-sillustani');
  assert.equal((await api.post(`/negocios/${sillustani}/solicitudes`, { horario: 'x' }, { token })).status, 404);
  assert.equal((await api.post('/negocios/999999/solicitudes', { horario: 'x' }, { token })).status, 404);

  const { rows } = await pool.query('SELECT count(*)::int AS n FROM solicitudes_cambio WHERE lugar_id = $1', [hostal]);
  assert.equal(rows[0].n, 0, 'no se guardó nada');
});

pruebaBd('CA-08: el administrador actualiza un lugar y queda en auditoría; el turista recibe 403', async ({ api, pool }) => {
  const admin = await api.login('admin@explorepuno.pe');
  const turista = await api.login('turista@explorepuno.pe');
  const id = await idPorSlug(pool, 'museo-carlos-dreyer');

  const prohibido = await api.patch(`/admin/lugares/${id}`, { horario: 'Cambiado por turista' }, { token: turista });
  assert.equal(prohibido.status, 403);
  assert.equal((await api.patch(`/admin/lugares/${id}`, { horario: 'Sin sesión' })).status, 401);

  const r = await api.patch(`/admin/lugares/${id}`, { horario: 'Lunes a sábado, 9:00 a 18:00' }, { token: admin });
  assert.equal(r.status, 200);
  assert.equal(r.cuerpo.horario, 'Lunes a sábado, 9:00 a 18:00');
  // Persiste: la ficha pública ya lo muestra.
  assert.equal((await api.get(`/lugares/${id}`)).cuerpo.horario, 'Lunes a sábado, 9:00 a 18:00');

  const { rows } = await pool.query(
    "SELECT accion, detalle FROM auditoria WHERE entidad = 'lugares' AND entidad_id = $1 ORDER BY id DESC LIMIT 1",
    [String(id)],
  );
  assert.equal(rows[0].accion, 'EDITAR_LUGAR');
  assert.equal(rows[0].detalle.despues.horario, 'Lunes a sábado, 9:00 a 18:00');
});

pruebaBd('CA-08: ocultar un lugar lo saca de Explorar y publicarlo lo devuelve', async ({ api, pool }) => {
  const admin = await api.login('admin@explorepuno.pe');
  const id = await idPorSlug(pool, 'arco-deustua');
  const ocultar = await api.patch(`/admin/lugares/${id}`, { estado: 'OCULTO' }, { token: admin });
  assert.equal(ocultar.status, 200);
  assert.equal((await api.get(`/lugares/${id}`)).status, 404);
  const accion = await pool.query("SELECT accion FROM auditoria WHERE entidad = 'lugares' AND entidad_id = $1 ORDER BY id DESC LIMIT 1", [String(id)]);
  assert.equal(accion.rows[0].accion, 'ESTADO_LUGAR_OCULTO');

  await api.patch(`/admin/lugares/${id}`, { estado: 'PUBLICADO' }, { token: admin });
  assert.equal((await api.get(`/lugares/${id}`)).status, 200);
});

pruebaBd('el administrador crea un lugar en BORRADOR, valida la categoría y lo publica', async ({ api, pool }) => {
  const admin = await api.login('admin@explorepuno.pe');
  const hospedaje = (await pool.query("SELECT id FROM categorias WHERE slug = 'hospedaje'")).rows[0].id;
  const miradores = (await pool.query("SELECT id FROM categorias WHERE slug = 'miradores'")).rows[0].id;
  const base = {
    tipo: 'ATRACTIVO', nombre: 'Mirador de Huajsapata', latitud: -15.8445, longitud: -70.0316,
    descripcion: 'Mirador en un cerro del centro de Puno con la estatua de Manco Cápac.',
    imagenes: [{ url: 'https://example.com/huajsapata.jpg', descripcion: 'Estatua de Manco Cápac sobre el cerro' }],
  };

  const malaCategoria = await api.post('/admin/lugares', { ...base, categoriaId: hospedaje }, { token: admin });
  assert.equal(malaCategoria.status, 400, 'un atractivo no puede ir en una categoría de negocio');
  assert.equal((await api.post('/admin/lugares', { ...base, latitud: 'x', categoriaId: miradores }, { token: admin })).status, 400);

  const creado = await api.post('/admin/lugares', { ...base, categoriaId: miradores }, { token: admin });
  assert.equal(creado.status, 201);
  assert.equal(creado.cuerpo.estado, 'BORRADOR');
  assert.equal(creado.cuerpo.imagenes.length, 1);
  assert.equal((await api.get(`/lugares/${creado.cuerpo.id}`)).status, 404, 'el borrador no es público');
  assert.equal((await api.post('/admin/lugares', { ...base, categoriaId: miradores }, { token: admin })).status, 409);

  await api.patch(`/admin/lugares/${creado.cuerpo.id}`, { estado: 'PUBLICADO' }, { token: admin });
  const publico = await api.get(`/lugares/${creado.cuerpo.id}`);
  assert.equal(publico.status, 200);
  assert.equal(publico.cuerpo.imagenPrincipal, 'https://example.com/huajsapata.jpg');

  const listado = await api.get('/admin/lugares?estado=OCULTO', { token: admin });
  assert.equal(listado.status, 200);
  assert.ok(listado.cuerpo.datos.every((l) => l.estado === 'OCULTO'));
});

pruebaBd('el administrador asigna responsables solo a negocios y solo a usuarios RESPONSABLE', async ({ api, pool }) => {
  const admin = await api.login('admin@explorepuno.pe');
  const hostal = await idPorSlug(pool, 'demo-hostal-lago-azul');
  const uros = await idPorSlug(pool, 'islas-flotantes-de-los-uros');
  const idUsuario = async (correo) => (await pool.query('SELECT id FROM usuarios WHERE correo = $1', [correo])).rows[0].id;
  const responsable = await idUsuario('responsable@explorepuno.pe');
  const turista = await idUsuario('turista@explorepuno.pe');

  assert.equal((await api.post(`/admin/lugares/${uros}/responsables`, { usuarioId: responsable }, { token: admin })).status, 409);
  assert.equal((await api.post(`/admin/lugares/${hostal}/responsables`, { usuarioId: turista }, { token: admin })).status, 409);
  assert.equal((await api.post(`/admin/lugares/${hostal}/responsables`, { usuarioId: 99999 }, { token: admin })).status, 404);

  const asignado = await api.post(`/admin/lugares/${hostal}/responsables`, { usuarioId: responsable }, { token: admin });
  assert.equal(asignado.status, 201);
  const tokenResp = await api.login('responsable@explorepuno.pe');
  assert.equal((await api.get('/negocios/mios', { token: tokenResp })).cuerpo.datos.length, 2);

  const lista = await api.get(`/admin/lugares/${hostal}/responsables`, { token: admin });
  assert.deepEqual(lista.cuerpo.datos.map((u) => u.correo), ['responsable@explorepuno.pe']);

  assert.equal((await api.delete(`/admin/lugares/${hostal}/responsables/${responsable}`, { token: admin })).status, 204);
  assert.equal((await api.get('/negocios/mios', { token: tokenResp })).cuerpo.datos.length, 1);
});

pruebaBd('CA-08: aprobar una solicitud cambia la ficha pública; rechazar exige motivo', async ({ api, pool }) => {
  const admin = await api.login('admin@explorepuno.pe');
  const responsable = await api.login('responsable@explorepuno.pe');
  const id = await idPorSlug(pool, 'demo-restaurante-totora');
  // Puede quedar una pendiente de otra prueba: se rechaza primero.
  await pool.query("UPDATE solicitudes_cambio SET estado = 'RECHAZADA', motivo_rechazo = 'limpieza de prueba' WHERE estado = 'PENDIENTE'");

  const pedida = await api.post(`/negocios/${id}/solicitudes`, { telefono: '+51 951 222 333', sitioWeb: null }, { token: responsable });
  assert.equal(pedida.status, 201);

  const pendientes = await api.get('/admin/solicitudes?estado=PENDIENTE', { token: admin });
  assert.equal(pendientes.status, 200);
  assert.deepEqual(pendientes.cuerpo.datos.map((s) => s.id), [pedida.cuerpo.id]);
  assert.equal((await api.get('/admin/solicitudes', { token: responsable })).status, 403);

  const sinMotivo = await api.patch(`/admin/solicitudes/${pedida.cuerpo.id}`, { decision: 'RECHAZAR' }, { token: admin });
  assert.equal(sinMotivo.status, 400);

  const aprobada = await api.patch(`/admin/solicitudes/${pedida.cuerpo.id}`, { decision: 'APROBAR' }, { token: admin });
  assert.equal(aprobada.status, 200);
  assert.equal(aprobada.cuerpo.estado, 'APROBADA');
  const ficha = await api.get(`/lugares/${id}`);
  assert.equal(ficha.cuerpo.telefono, '+51 951 222 333');
  assert.equal(ficha.cuerpo.sitioWeb, null);
  assert.equal((await api.patch(`/admin/solicitudes/${pedida.cuerpo.id}`, { decision: 'APROBAR' }, { token: admin })).status, 409);

  const otra = await api.post(`/negocios/${id}/solicitudes`, { horario: 'Solo fines de semana' }, { token: responsable });
  const rechazada = await api.patch(
    `/admin/solicitudes/${otra.cuerpo.id}`, { decision: 'RECHAZAR', motivo: 'El horario no coincide con la licencia' }, { token: admin },
  );
  assert.equal(rechazada.status, 200);
  assert.equal(rechazada.cuerpo.motivoRechazo, 'El horario no coincide con la licencia');
  assert.notEqual((await api.get(`/lugares/${id}`)).cuerpo.horario, 'Solo fines de semana');

  // El responsable ve el resultado de cada pedido en Mis negocios.
  const mios = await api.get('/negocios/mios', { token: responsable });
  const estados = mios.cuerpo.datos.find((n) => n.id === id).solicitudes.map((s) => s.estado);
  assert.equal(estados[0], 'RECHAZADA');
  assert.ok(estados.includes('APROBADA'));

  const auditoria = await pool.query(
    "SELECT accion FROM auditoria WHERE entidad = 'solicitudes_cambio' AND entidad_id IN ($1, $2) ORDER BY id",
    [String(pedida.cuerpo.id), String(otra.cuerpo.id)],
  );
  assert.deepEqual(auditoria.rows.map((r) => r.accion), ['APROBAR_SOLICITUD', 'RECHAZAR_SOLICITUD']);
});
