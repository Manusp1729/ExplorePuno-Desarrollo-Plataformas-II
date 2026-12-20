// Paso 1.10: perfil y cambio de clave.
const assert = require('node:assert/strict');
const { pruebaBd } = require('./helpers/bd');

pruebaBd('editar el nombre del perfil persiste', async ({ api }) => {
  const token = await api.login('turista@explorepuno.pe');
  const r = await api.patch('/auth/perfil', { nombre: '  Turista Renombrado  ' }, { token });
  assert.equal(r.status, 200);
  assert.equal(r.cuerpo.nombre, 'Turista Renombrado');
  const perfil = await api.get('/auth/perfil', { token });
  assert.equal(perfil.cuerpo.nombre, 'Turista Renombrado');
});

pruebaBd('el perfil no permite cambiar el propio rol', async ({ api }) => {
  const token = await api.login('turista@explorepuno.pe');
  const r = await api.patch('/auth/perfil', { nombre: 'Turista Demo', rol: 'ADMIN' }, { token });
  assert.equal(r.status, 200);
  assert.equal(r.cuerpo.rol, 'USUARIO');
});

pruebaBd('cambiar la clave exige la actual y responde 400 (no 401) si es incorrecta', async ({ api }) => {
  await api.post('/auth/registro', { nombre: 'Cambia Clave', correo: 'cambia@correo.pe', clave: 'Inicial2026' });
  const token = await api.login('cambia@correo.pe', 'Inicial2026');

  const mal = await api.patch('/auth/clave', { claveActual: 'otraCosa1', claveNueva: 'Nueva2026x' }, { token });
  assert.equal(mal.status, 400);
  assert.equal(mal.cuerpo.error.detalles[0].campo, 'claveActual');

  const igual = await api.patch('/auth/clave', { claveActual: 'Inicial2026', claveNueva: 'Inicial2026' }, { token });
  assert.equal(igual.status, 400);

  const ok = await api.patch('/auth/clave', { claveActual: 'Inicial2026', claveNueva: 'Nueva2026x' }, { token });
  assert.equal(ok.status, 200);

  assert.equal((await api.post('/auth/login', { correo: 'cambia@correo.pe', clave: 'Inicial2026' })).status, 401);
  assert.ok(await api.login('cambia@correo.pe', 'Nueva2026x'));
});
