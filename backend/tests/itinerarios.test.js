// Pruebas de I3: CA-04 itinerario con dos lugares, reordenar y volver a consultar; RF-07, RF-08 y CA-07.
// La tabla de resultados está en docs/06-pruebas/ca03-ca04-mapa-itinerarios.md.
const assert = require('node:assert/strict');
const { pruebaBd } = require('./helpers/bd');

async function idPorSlug(pool, slug) {
  const { rows } = await pool.query('SELECT id FROM lugares WHERE slug = $1', [slug]);
  return rows[0].id;
}

pruebaBd('CA-04: crear un itinerario, agregar dos lugares, reordenar y volver a consultar', async ({ api, pool }) => {
  const token = await api.login('turista@explorepuno.pe');
  const creado = await api.post('/itinerarios', { nombre: 'Visita CA-04', fecha: '2027-02-01' }, { token });
  assert.equal(creado.status, 201);
  assert.equal(creado.cuerpo.fecha, '2027-02-01');
  assert.deepEqual(creado.cuerpo.paradas, []);
  const id = creado.cuerpo.id;

  const taquile = await idPorSlug(pool, 'isla-taquile');
  const yavari = await idPorSlug(pool, 'buque-museo-yavari');
  assert.equal((await api.post(`/itinerarios/${id}/paradas`, { lugarId: taquile }, { token })).status, 201);
  const dos = await api.post(`/itinerarios/${id}/paradas`, { lugarId: yavari, nota: 'Por la tarde' }, { token });
  assert.equal(dos.status, 201);
  assert.deepEqual(dos.cuerpo.paradas.map((p) => [p.orden, p.lugar.id]), [[1, taquile], [2, yavari]]);
  assert.equal(dos.cuerpo.paradas[1].nota, 'Por la tarde');

  const [primera, segunda] = dos.cuerpo.paradas.map((p) => p.id);
  const reordenado = await api.put(`/itinerarios/${id}/orden`, { paradas: [segunda, primera] }, { token });
  assert.equal(reordenado.status, 200);

  // Se vuelve a consultar: el orden quedó guardado en el servidor.
  const consulta = await api.get(`/itinerarios/${id}`, { token });
  assert.deepEqual(consulta.cuerpo.paradas.map((p) => [p.orden, p.lugar.id]), [[1, yavari], [2, taquile]]);
  assert.equal(consulta.cuerpo.totalParadas, 2);
  assert.ok(consulta.cuerpo.paradas[0].lugar.latitud, 'cada parada trae las coordenadas para el mapa');
});

pruebaBd('RF-08: no se repite un lugar, no se agrega uno oculto y el orden debe tener todas las paradas', async ({ api, pool }) => {
  const token = await api.login('turista@explorepuno.pe');
  const { cuerpo } = await api.post('/itinerarios', { nombre: 'Validaciones', fecha: '2027-02-02' }, { token });
  const uros = await idPorSlug(pool, 'islas-flotantes-de-los-uros');
  const oculto = await idPorSlug(pool, 'demo-cafe-cerrado');

  const una = await api.post(`/itinerarios/${cuerpo.id}/paradas`, { lugarId: uros }, { token });
  assert.equal((await api.post(`/itinerarios/${cuerpo.id}/paradas`, { lugarId: uros }, { token })).status, 409);
  const r = await api.post(`/itinerarios/${cuerpo.id}/paradas`, { lugarId: oculto }, { token });
  assert.equal(r.status, 400);
  assert.equal(r.cuerpo.error.detalles[0].campo, 'lugarId');

  const parada = una.cuerpo.paradas[0].id;
  assert.equal((await api.put(`/itinerarios/${cuerpo.id}/orden`, { paradas: [parada, parada] }, { token })).status, 400);
  assert.equal((await api.put(`/itinerarios/${cuerpo.id}/orden`, { paradas: [parada, 99999] }, { token })).status, 400);
});

pruebaBd('RF-07: validar, editar, marcar visitado, quitar paradas sin huecos y eliminar', async ({ api, pool }) => {
  const token = await api.login('turista@explorepuno.pe');
  const invalido = await api.post('/itinerarios', { nombre: 'x', fecha: '2027-13-45' }, { token });
  assert.equal(invalido.status, 400);
  assert.deepEqual(invalido.cuerpo.error.detalles.map((d) => d.campo).sort(), ['fecha', 'nombre']);

  const { cuerpo } = await api.post('/itinerarios', { nombre: 'Para borrar', fecha: '2027-03-01' }, { token });
  const id = cuerpo.id;
  for (const slug of ['arco-deustua', 'catedral-de-puno', 'museo-carlos-dreyer']) {
    await api.post(`/itinerarios/${id}/paradas`, { lugarId: await idPorSlug(pool, slug) }, { token });
  }
  const editado = await api.patch(`/itinerarios/${id}`, { nombre: 'Centro de Puno', fecha: '2027-03-02' }, { token });
  assert.equal(editado.status, 200);
  assert.equal(editado.cuerpo.nombre, 'Centro de Puno');
  assert.equal(editado.cuerpo.fecha, '2027-03-02');

  const [p1, p2, p3] = editado.cuerpo.paradas.map((p) => p.id);
  const visitado = await api.patch(`/itinerarios/${id}/paradas/${p1}`, { visitado: true }, { token });
  assert.equal(visitado.cuerpo.paradas[0].visitado, true);

  const sinLaDeEnMedio = await api.delete(`/itinerarios/${id}/paradas/${p2}`, { token });
  assert.equal(sinLaDeEnMedio.status, 200);
  assert.deepEqual(sinLaDeEnMedio.cuerpo.paradas.map((p) => [p.id, p.orden]), [[p1, 1], [p3, 2]]);

  assert.equal((await api.delete(`/itinerarios/${id}`, { token })).status, 204);
  assert.equal((await api.get(`/itinerarios/${id}`, { token })).status, 404);
});

pruebaBd('RF-07: las notas del itinerario y de cada parada se editan, se limitan y se borran', async ({ api, pool }) => {
  const token = await api.login('turista@explorepuno.pe');
  const creado = await api.post('/itinerarios', { nombre: 'Con notas', fecha: '2027-03-10', notas: '  Llevar abrigo ' }, { token });
  assert.equal(creado.cuerpo.notas, 'Llevar abrigo');
  const id = creado.cuerpo.id;
  const con = await api.post(`/itinerarios/${id}/paradas`, { lugarId: await idPorSlug(pool, 'isla-taquile') }, { token });
  const parada = con.cuerpo.paradas[0].id;

  const nota = await api.patch(`/itinerarios/${id}/paradas/${parada}`, { nota: 'Lancha a las 7:00' }, { token });
  assert.equal(nota.cuerpo.paradas[0].nota, 'Lancha a las 7:00');
  assert.equal(nota.cuerpo.paradas[0].visitado, false, 'cambiar la nota no toca lo demás');
  assert.equal((await api.patch(`/itinerarios/${id}/paradas/${parada}`, { nota: 'x'.repeat(301) }, { token })).status, 400);
  assert.equal((await api.patch(`/itinerarios/${id}`, { notas: 'x'.repeat(501) }, { token })).status, 400);

  // Un texto vacío borra la nota.
  assert.equal((await api.patch(`/itinerarios/${id}/paradas/${parada}`, { nota: '' }, { token })).cuerpo.paradas[0].nota, null);
  const sinNotas = await api.patch(`/itinerarios/${id}`, { notas: '  ' }, { token });
  assert.equal(sinNotas.cuerpo.notas, null);
  assert.equal(sinNotas.cuerpo.nombre, 'Con notas');
});

pruebaBd('Agenda: cada itinerario trae su avance y la foto de la primera parada que tenga una', async ({ api, pool }) => {
  const token = await api.login('turista@explorepuno.pe');
  const { cuerpo } = await api.post('/itinerarios', { nombre: 'Con portada', fecha: '2027-03-11' }, { token });
  assert.equal(cuerpo.portada, null);
  assert.equal(cuerpo.totalVisitadas, 0);

  const sinFoto = await idPorSlug(pool, 'demo-hostal-lago-azul');
  const conFoto = await idPorSlug(pool, 'isla-amantani');
  await pool.query('DELETE FROM imagenes_lugar WHERE lugar_id = ANY($1)', [[sinFoto, conFoto]]);
  await pool.query(
    "INSERT INTO imagenes_lugar (lugar_id, url, descripcion) VALUES ($1, 'https://example.com/amantani.jpg', 'Isla Amantaní')",
    [conFoto],
  );
  await api.post(`/itinerarios/${cuerpo.id}/paradas`, { lugarId: sinFoto }, { token });
  const dos = await api.post(`/itinerarios/${cuerpo.id}/paradas`, { lugarId: conFoto }, { token });
  await api.patch(`/itinerarios/${cuerpo.id}/paradas/${dos.cuerpo.paradas[0].id}`, { visitado: true }, { token });

  const lista = await api.get('/itinerarios', { token });
  const enLista = lista.cuerpo.datos.find((i) => i.id === cuerpo.id);
  assert.equal(enLista.portada, 'https://example.com/amantani.jpg');
  assert.equal(enLista.totalVisitadas, 1);
  assert.equal(enLista.totalParadas, 2);
});

pruebaBd('Agenda: la lista sale ordenada por fecha y solo con los itinerarios propios', async ({ api }) => {
  const token = await api.login('turista2@explorepuno.pe');
  await api.post('/itinerarios', { nombre: 'Antes', fecha: '2027-01-05' }, { token });
  const lista = await api.get('/itinerarios', { token });
  assert.equal(lista.status, 200);
  const fechas = lista.cuerpo.datos.map((i) => i.fecha);
  assert.deepEqual(fechas, [...fechas].sort());
  assert.ok(lista.cuerpo.datos.every((i) => i.nombre !== 'Fin de semana en Puno (demo)'), 'no ve el itinerario de turista');
});

pruebaBd('CA-07: turista2 no ve, edita, reordena ni borra el itinerario de turista', async ({ api, pool }) => {
  const turista2 = await api.login('turista2@explorepuno.pe');
  const ajeno = (await pool.query(
    "SELECT i.id FROM itinerarios i JOIN usuarios u ON u.id = i.usuario_id WHERE u.correo = 'turista@explorepuno.pe' AND i.nombre = 'Fin de semana en Puno (demo)'",
  )).rows[0].id;
  const paradas = (await pool.query('SELECT id FROM itinerario_paradas WHERE itinerario_id = $1 ORDER BY orden', [ajeno])).rows
    .map((r) => r.id);
  const antes = (await pool.query('SELECT nombre FROM itinerarios WHERE id = $1', [ajeno])).rows[0];

  assert.equal((await api.get(`/itinerarios/${ajeno}`, { token: turista2 })).status, 404);
  assert.equal((await api.patch(`/itinerarios/${ajeno}`, { nombre: 'Intruso' }, { token: turista2 })).status, 404);
  assert.equal((await api.put(`/itinerarios/${ajeno}/orden`, { paradas: [...paradas].reverse() }, { token: turista2 })).status, 404);
  assert.equal((await api.patch(`/itinerarios/${ajeno}/paradas/${paradas[0]}`, { visitado: true }, { token: turista2 })).status, 404);
  assert.equal((await api.delete(`/itinerarios/${ajeno}/paradas/${paradas[0]}`, { token: turista2 })).status, 404);
  assert.equal((await api.delete(`/itinerarios/${ajeno}`, { token: turista2 })).status, 404);

  // Con su propio itinerario y una parada ajena en la ruta, tampoco.
  const propio = (await api.post('/itinerarios', { nombre: 'Propio', fecha: '2027-04-01' }, { token: turista2 })).cuerpo.id;
  assert.equal((await api.delete(`/itinerarios/${propio}/paradas/${paradas[0]}`, { token: turista2 })).status, 404);

  const despues = (await pool.query('SELECT nombre FROM itinerarios WHERE id = $1', [ajeno])).rows[0];
  assert.deepEqual(despues, antes);
  const ordenDespues = (await pool.query('SELECT id FROM itinerario_paradas WHERE itinerario_id = $1 ORDER BY orden', [ajeno])).rows
    .map((r) => r.id);
  assert.deepEqual(ordenDespues, paradas);
});
