// Fotografías de los atractivos para el mapa y los itinerarios (I3).
const assert = require('node:assert/strict');
const { pruebaBd } = require('./helpers/bd');
const { sembrar, FOTOS } = require('../db/seeds/005_fotos_lugares');

pruebaBd('cada atractivo tiene una foto con descripción, autor y licencia', async ({ api }) => {
  const { cuerpo } = await api.get('/lugares?tipo=ATRACTIVO');
  assert.equal(cuerpo.datos.length, FOTOS.length);
  for (const lugar of cuerpo.datos) {
    assert.match(lugar.imagenPrincipal, /^https:\/\/upload\.wikimedia\.org\/.+\/960px-/, lugar.nombre);
    const ficha = await api.get(`/lugares/${lugar.id}`);
    assert.ok(ficha.cuerpo.imagenes[0].descripcion);
    assert.match(ficha.cuerpo.imagenes[0].credito, /^.+, CC.+, Wikimedia Commons$/);
  }
});

pruebaBd('volver a sembrar no duplica fotos ni reemplaza las del administrador', async ({ pool }) => {
  const lugar = (await pool.query("SELECT id FROM lugares WHERE slug = 'isla-taquile'")).rows[0].id;
  await pool.query("UPDATE imagenes_lugar SET url = 'https://example.com/propia.jpg' WHERE lugar_id = $1", [lugar]);
  await sembrar(pool);
  const { rows } = await pool.query('SELECT url FROM imagenes_lugar WHERE lugar_id = $1', [lugar]);
  assert.deepEqual(rows, [{ url: 'https://example.com/propia.jpg' }]);
});
