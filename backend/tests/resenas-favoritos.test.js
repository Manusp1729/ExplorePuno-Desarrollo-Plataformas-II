// Pruebas de I4: CA-05 favoritos que persisten, CA-06 reseña válida e inválida con su promedio,
// CA-07 reseña ajena, CA-08 moderación y reportes con auditoría, y RF-12 recomendaciones con reglas.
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
  assert.ok(!JSON.stringify(uros.cuerpo).includes('@'), 'nunca se publica el correo del autor');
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

pruebaBd('Reportes: una persona reporta una vez, el admin lo ve sin saber quién y al moderar queda atendido', async ({ api, pool }) => {
  const admin = await api.login('admin@explorepuno.pe');
  const turista = await api.login('turista@explorepuno.pe');
  const turista2 = await api.login('turista2@explorepuno.pe');
  const taquile = await idPorSlug(pool, 'isla-taquile');
  const id = await resenaDe(pool, 'turista2@explorepuno.pe', 'isla-taquile');
  const reportar = (cuerpo, token) => api.post(`/resenas/${id}/reportes`, cuerpo, { token });
  const reportada = async (token) => (await api.get(`/lugares/${taquile}/resenas`, { token })).cuerpo.datos.find((r) => r.id === id).reportada;

  // Casos inválidos: motivo desconocido, OTRO sin explicar, sin sesión, la propia y una que no existe.
  const desconocido = await reportar({ motivo: 'NO_ME_GUSTA' }, turista);
  assert.equal(desconocido.status, 400);
  assert.equal(desconocido.cuerpo.error.detalles[0].campo, 'motivo');
  const sinDetalle = await reportar({ motivo: 'OTRO' }, turista);
  assert.equal(sinDetalle.status, 400);
  assert.equal(sinDetalle.cuerpo.error.detalles[0].campo, 'detalle');
  assert.equal((await reportar({ motivo: 'SPAM' })).status, 401);
  assert.equal((await reportar({ motivo: 'SPAM' }, turista2)).status, 403);
  assert.equal((await api.post('/resenas/999999/reportes', { motivo: 'SPAM' }, { token: turista })).status, 404);
  assert.equal(await reportada(turista), false);

  assert.equal((await reportar({ motivo: 'OTRO', detalle: 'Habla de otra isla' }, turista)).status, 201);
  const repetido = await reportar({ motivo: 'SPAM' }, turista);
  assert.equal(repetido.status, 409);
  assert.equal(repetido.cuerpo.error.codigo, 'REPORTE_REPETIDO');
  assert.equal(await reportada(turista), true);
  assert.equal(await reportada(undefined), undefined, 'al visitante no se le dice nada de reportes');
  assert.equal((await api.get(`/lugares/${taquile}`)).cuerpo.totalResenas, 1, 'reportar no la oculta');

  const enCola = async () => (await api.get('/admin/resenas?reportadas=true', { token: admin })).cuerpo.datos.find((r) => r.id === id);
  const pendiente = await enCola();
  assert.deepEqual(pendiente.reportesPendientes.map((p) => [p.motivo, p.detalle]), [['OTRO', 'Habla de otra isla']]);
  assert.deepEqual(Object.keys(pendiente.reportesPendientes[0]).sort(), ['creadoEn', 'detalle', 'motivo'], 'no revela quién reportó');
  assert.equal((await api.get('/admin/resenas?reportadas=quizas', { token: admin })).status, 400);
  const sinReportes = await api.get('/admin/resenas?reportadas=false', { token: admin });
  assert.ok(sinReportes.cuerpo.datos.length > 0 && sinReportes.cuerpo.datos.every((r) => r.id !== id && !r.reportesPendientes.length));

  // El admin la oculta: sale de la cola, y la auditoría dice cuántos reportes atendió.
  assert.equal((await api.patch(`/admin/resenas/${id}`, { estado: 'OCULTA', motivo: 'Habla de otro lugar' }, { token: admin })).status, 200);
  assert.equal(await enCola(), undefined);
  const { rows } = await pool.query(
    "SELECT detalle FROM auditoria WHERE accion = 'OCULTAR_RESENA' AND entidad_id = $1 ORDER BY id DESC LIMIT 1",
    [String(id)],
  );
  assert.equal(rows[0].detalle.reportesAtendidos, 1);
  assert.equal((await reportar({ motivo: 'SPAM' }, turista)).status, 404, 'una oculta ya no se reporta');
  assert.equal((await api.patch(`/admin/resenas/${id}`, { estado: 'VISIBLE' }, { token: admin })).status, 200);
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
