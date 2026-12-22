// Pruebas de I4: CA-05 favoritos que persisten, CA-06 reseña válida e inválida con su promedio,
// CA-07 reseña ajena, CA-08 moderación con auditoría y RF-12 recomendaciones con reglas.
// La tabla de resultados está en docs/06-pruebas/ca05-ca06-resenas-favoritos.md.
const assert = require('node:assert/strict');
const { pruebaBd } = require('./helpers/bd');

async function idPorSlug(pool, slug) {
  const { rows } = await pool.query('SELECT id FROM lugares WHERE slug = $1', [slug]);
  return rows[0].id;
}

async function resenaDe(pool, correo, slug) {
  const { rows } = await pool.query(
    `SELECT r.id FROM resenas r JOIN usuarios u ON u.id = r.usuario_id JOIN lugares l ON l.id = r.lugar_id
      WHERE lower(u.correo) = $1 AND l.slug = $2`,
    [correo, slug],
  );
  return rows[0]?.id;
}

pruebaBd('CA-06: una reseña válida se guarda y se refleja en el promedio; una inválida se rechaza', async ({ api, pool }) => {
  const token = await api.login('turista2@explorepuno.pe');
  const amantani = await idPorSlug(pool, 'isla-amantani');
  assert.equal((await api.get(`/lugares/${amantani}`)).cuerpo.promedio, null, 'sin reseñas todavía');

  for (const [cuerpo, campo] of [
    [{ calificacion: 0, comentario: 'Muy bonito todo' }, 'calificacion'],
    [{ calificacion: 6, comentario: 'Muy bonito todo' }, 'calificacion'],
    [{ calificacion: 3.5, comentario: 'Muy bonito todo' }, 'calificacion'],
    [{ calificacion: 4, comentario: 'ok' }, 'comentario'],
    [{ calificacion: 4 }, 'comentario'],
  ]) {
    const r = await api.post(`/lugares/${amantani}/resenas`, cuerpo, { token });
    assert.equal(r.status, 400, JSON.stringify(cuerpo));
    assert.equal(r.cuerpo.error.detalles[0].campo, campo);
  }
  assert.equal((await api.get(`/lugares/${amantani}/resenas`)).cuerpo.total, 0, 'lo inválido no se guardó');

  const creada = await api.post(`/lugares/${amantani}/resenas`, { calificacion: 5, comentario: '  Gente muy amable  ' }, { token });
  assert.equal(creada.status, 201);
  assert.equal(creada.cuerpo.resena.comentario, 'Gente muy amable');
  assert.equal(creada.cuerpo.resena.propia, true);
  assert.deepEqual([creada.cuerpo.promedio, creada.cuerpo.totalResenas], [5, 1]);

  // El promedio también llega a la ficha y a la lista de Explorar.
  const ficha = await api.get(`/lugares/${amantani}`);
  assert.deepEqual([ficha.cuerpo.promedio, ficha.cuerpo.totalResenas], [5, 1]);
  const lista = await api.get('/lugares?q=amantani');
  assert.equal(lista.cuerpo.datos[0].promedio, 5);

  // Anti-duplicado: una sola reseña por persona y lugar.
  const repetida = await api.post(`/lugares/${amantani}/resenas`, { calificacion: 1, comentario: 'Otra vez yo' }, { token });
  assert.equal(repetida.status, 409);
  assert.equal(repetida.cuerpo.error.codigo, 'RESENA_REPETIDA');

  // Uros tiene dos reseñas demo (5 y 4): el promedio es 4.5.
  const uros = await api.get(`/lugares/${await idPorSlug(pool, 'islas-flotantes-de-los-uros')}/resenas`);
  assert.deepEqual([uros.cuerpo.promedio, uros.cuerpo.totalResenas], [4.5, 2]);
  assert.deepEqual(uros.cuerpo.distribucion, { 1: 0, 2: 0, 3: 0, 4: 1, 5: 1 });
  assert.ok(!JSON.stringify(uros.cuerpo).includes('@'), 'nunca se publica el correo del autor');
});

pruebaBd('RF-11: las reseñas se ordenan y se filtran por estrellas sin cambiar el promedio', async ({ api, pool }) => {
  const base = `/lugares/${await idPorSlug(pool, 'islas-flotantes-de-los-uros')}/resenas`;
  const notas = async (consulta) => (await api.get(base + consulta)).cuerpo.datos.map((r) => r.calificacion);
  assert.deepEqual(await notas('?orden=mejores'), [5, 4]);
  assert.deepEqual(await notas('?orden=peores'), [4, 5]);
  assert.deepEqual(await notas('?orden=peores&tamano=1&pagina=2'), [5], 'el orden se respeta entre páginas');

  const cuatro = (await api.get(`${base}?calificacion=4`)).cuerpo;
  assert.deepEqual(cuatro.datos.map((r) => r.calificacion), [4]);
  assert.deepEqual([cuatro.total, cuatro.totalResenas, cuatro.promedio], [1, 2, 4.5]);
  assert.equal((await api.get(`${base}?calificacion=1`)).cuerpo.total, 0);

  for (const consulta of ['?orden=creado_en;--', '?calificacion=6', '?calificacion=0']) {
    assert.equal((await api.get(base + consulta)).status, 400, consulta);
  }
});

pruebaBd('RF-10: editar y borrar la reseña propia actualiza el promedio; la ajena responde 403 (CA-07)', async ({ api, pool }) => {
  const turista2 = await api.login('turista2@explorepuno.pe');
  const turista = await api.login('turista@explorepuno.pe');
  const amantani = await idPorSlug(pool, 'isla-amantani');
  const id = await resenaDe(pool, 'turista2@explorepuno.pe', 'isla-amantani');

  const ajena = await api.patch(`/resenas/${id}`, { calificacion: 1 }, { token: turista });
  assert.equal(ajena.status, 403);
  assert.equal((await api.delete(`/resenas/${id}`, { token: turista })).status, 403);
  assert.equal((await api.get(`/lugares/${amantani}`)).cuerpo.promedio, 5, 'la reseña ajena no cambió');

  const editada = await api.patch(`/resenas/${id}`, { calificacion: 3 }, { token: turista2 });
  assert.equal(editada.status, 200);
  assert.equal(editada.cuerpo.promedio, 3);
  assert.equal((await api.patch(`/resenas/${id}`, {}, { token: turista2 })).status, 400);

  assert.equal((await api.delete(`/resenas/${id}`, { token: turista2 })).status, 204);
  const ficha = await api.get(`/lugares/${amantani}`);
  assert.deepEqual([ficha.cuerpo.promedio, ficha.cuerpo.totalResenas], [null, 0]);
  assert.equal((await api.patch(`/resenas/${id}`, { calificacion: 2 }, { token: turista2 })).status, 404);
});

pruebaBd('Reseñas: no se califica un lugar oculto ni el negocio propio', async ({ api, pool }) => {
  const responsable = await api.login('responsable@explorepuno.pe');
  const restaurante = await idPorSlug(pool, 'demo-restaurante-totora');
  const oculto = await idPorSlug(pool, 'demo-cafe-cerrado');
  const propio = await api.post(`/lugares/${restaurante}/resenas`, { calificacion: 5, comentario: 'El mejor de Puno' }, { token: responsable });
  assert.equal(propio.status, 403);
  const r = await api.post(`/lugares/${oculto}/resenas`, { calificacion: 4, comentario: 'Buen café' }, { token: responsable });
  assert.equal(r.status, 404);
  assert.equal((await api.get(`/lugares/${oculto}/resenas`)).status, 404);
  assert.equal((await api.post(`/lugares/${restaurante}/resenas`, { calificacion: 5, comentario: 'Sin sesión' })).status, 401);
});

pruebaBd('CA-08: el admin oculta una reseña con motivo, sale del promedio y queda en auditoría', async ({ api, pool }) => {
  const admin = await api.login('admin@explorepuno.pe');
  const turista2 = await api.login('turista2@explorepuno.pe');
  const uros = await idPorSlug(pool, 'islas-flotantes-de-los-uros');
  const id = await resenaDe(pool, 'turista2@explorepuno.pe', 'islas-flotantes-de-los-uros');

  const sinMotivo = await api.patch(`/admin/resenas/${id}`, { estado: 'OCULTA' }, { token: admin });
  assert.equal(sinMotivo.status, 400);
  assert.equal(sinMotivo.cuerpo.error.detalles[0].campo, 'motivo');
  assert.equal((await api.patch(`/admin/resenas/${id}`, { estado: 'OCULTA', motivo: 'Fuera de tema' }, { token: turista2 })).status, 403);

  const oculta = await api.patch(`/admin/resenas/${id}`, { estado: 'OCULTA', motivo: 'Lenguaje ofensivo' }, { token: admin });
  assert.equal(oculta.status, 200);
  assert.deepEqual([oculta.cuerpo.promedio, oculta.cuerpo.totalResenas], [5, 1]);

  const publica = await api.get(`/lugares/${uros}/resenas`);
  assert.ok(publica.cuerpo.datos.every((r) => r.id !== id), 'la oculta no se muestra');
  assert.deepEqual(publica.cuerpo.distribucion, { 1: 0, 2: 0, 3: 0, 4: 0, 5: 1 }, 'la oculta tampoco cuenta en el desglose');
  // Su autor sí la ve, con el motivo, para saber qué pasó.
  const propia = await api.get(`/lugares/${uros}/resenas`, { token: turista2 });
  assert.deepEqual([propia.cuerpo.miResena.estado, propia.cuerpo.miResena.motivoModeracion], ['OCULTA', 'Lenguaje ofensivo']);

  const lista = await api.get('/admin/resenas?estado=OCULTA', { token: admin });
  assert.ok(lista.cuerpo.datos.some((r) => r.id === id && r.lugarNombre));

  const { rows } = await pool.query(
    "SELECT detalle FROM auditoria WHERE accion = 'OCULTAR_RESENA' AND entidad_id = $1 ORDER BY id DESC LIMIT 1",
    [String(id)],
  );
  assert.deepEqual(rows[0].detalle.despues, { estado: 'OCULTA', motivo: 'Lenguaje ofensivo' });

  const visible = await api.patch(`/admin/resenas/${id}`, { estado: 'VISIBLE' }, { token: admin });
  assert.deepEqual([visible.cuerpo.promedio, visible.cuerpo.totalResenas], [4.5, 2]);
  assert.equal(visible.cuerpo.resena.motivoModeracion, null);
});

pruebaBd('RF-12: las recomendaciones dicen por qué y siguen las reglas publicadas', async ({ api, pool }) => {
  const token = await api.login('turista@explorepuno.pe');
  const favoritos = (await api.get('/favoritos', { token })).cuerpo.datos.map((l) => l.id);

  const conSesion = await api.get('/recomendaciones?tamano=6', { token });
  assert.equal(conSesion.status, 200);
  assert.equal(conSesion.cuerpo.datos.length, 6);
  assert.deepEqual(conSesion.cuerpo.reglas.map((r) => r.regla), ['CATEGORIA_FAVORITA', 'POPULAR', 'CATALOGO', 'CERCANIA']);
  assert.ok(conSesion.cuerpo.datos.every((d) => !favoritos.includes(d.lugar.id)), 'no recomienda lo que ya guardó');
  const porCategoria = conSesion.cuerpo.datos.filter((d) => d.regla === 'CATEGORIA_FAVORITA').map((d) => d.lugar.id).sort();
  // Sus favoritos demo son Sillustani (arqueología) y Taquile (turismo vivencial).
  assert.deepEqual(porCategoria, [await idPorSlug(pool, 'complejo-arqueologico-de-cutimbo'), await idPorSlug(pool, 'isla-amantani')].sort());
  assert.match(conSesion.cuerpo.datos.find((d) => d.regla === 'CATEGORIA_FAVORITA').motivo, /guardaste en favoritos/);

  const visitante = await api.get('/recomendaciones?tamano=30');
  assert.ok(visitante.cuerpo.datos.every((d) => d.regla !== 'CATEGORIA_FAVORITA'));
  assert.equal(visitante.cuerpo.datos[0].regla, 'POPULAR');
  assert.equal(visitante.cuerpo.datos[0].lugar.id, await idPorSlug(pool, 'complejo-arqueologico-de-sillustani'));
  assert.match(visitante.cuerpo.datos[0].motivo, /5\.0 de 5 con 1 reseña/);
  const oculto = await idPorSlug(pool, 'demo-cafe-cerrado');
  assert.ok(visitante.cuerpo.datos.every((d) => d.lugar.id !== oculto), 'nunca recomienda lo oculto');
  assert.equal((await api.get('/recomendaciones?tamano=99')).status, 400);
});

pruebaBd('CA-05: un favorito queda en el servidor y sigue ahí con una sesión nueva', async ({ api, pool }) => {
  const token = await api.login('turista@explorepuno.pe');
  const uros = await idPorSlug(pool, 'islas-flotantes-de-los-uros');
  const oculto = await idPorSlug(pool, 'demo-cafe-cerrado');

  assert.equal((await api.get('/favoritos', { token })).cuerpo.datos.length, 2);
  assert.equal((await api.put(`/favoritos/${uros}`, undefined, { token })).status, 201);
  assert.equal((await api.put(`/favoritos/${uros}`, undefined, { token })).status, 200, 'repetir no duplica');
  assert.equal((await api.put(`/favoritos/${oculto}`, undefined, { token })).status, 404);
  assert.equal((await api.put('/favoritos/999999', undefined, { token })).status, 404);

  // "Reiniciar la app": cerrar sesión y entrar de nuevo con otro token.
  await api.post('/auth/logout', undefined, { token });
  const nuevo = await api.login('turista@explorepuno.pe');
  const lista = await api.get('/favoritos', { token: nuevo });
  assert.equal(lista.cuerpo.datos[0].id, uros, 'el último guardado sale primero');
  assert.equal(lista.cuerpo.datos.length, 3);
  assert.ok(lista.cuerpo.datos[0].guardadoEn);

  // Cada quien ve solo los suyos.
  const otro = await api.login('turista2@explorepuno.pe');
  assert.equal((await api.get('/favoritos', { token: otro })).cuerpo.datos.length, 0);

  assert.equal((await api.delete(`/favoritos/${uros}`, { token: nuevo })).status, 204);
  assert.equal((await api.delete(`/favoritos/${uros}`, { token: nuevo })).status, 204, 'quitar dos veces no falla');
  assert.equal((await api.get('/favoritos', { token: nuevo })).cuerpo.datos.length, 2);
  assert.equal((await api.get('/favoritos')).status, 401);
});
