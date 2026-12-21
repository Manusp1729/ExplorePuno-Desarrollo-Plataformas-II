// Paso 1.8 del esqueleto: pruebas de sesión (registro, login, logout y token).
const assert = require('node:assert/strict');
const { pruebaBd } = require('./helpers/bd');

const NUEVA = { nombre: 'Lucía Mamani', correo: 'Lucia@Correo.pe', clave: 'Titicaca2026' };

pruebaBd('registro crea la cuenta con rol USUARIO y devuelve un token', async ({ api }) => {
  const r = await api.post('/auth/registro', { ...NUEVA, rol: 'ADMIN' });
  assert.equal(r.status, 201);
  assert.ok(r.cuerpo.token);
  assert.equal(r.cuerpo.usuario.correo, 'lucia@correo.pe');
  assert.equal(r.cuerpo.usuario.rol, 'USUARIO', 'el rol enviado por el cliente se ignora');
  assert.equal(r.cuerpo.usuario.clave_hash, undefined);

  const perfil = await api.get('/auth/perfil', { token: r.cuerpo.token });
  assert.equal(perfil.status, 200);
  assert.equal(perfil.cuerpo.nombre, 'Lucía Mamani');
});

pruebaBd('registro con correo repetido responde 409, aunque cambien las mayúsculas', async ({ api }) => {
  const r = await api.post('/auth/registro', { ...NUEVA, correo: 'TURISTA@explorepuno.pe' });
  assert.equal(r.status, 409);
  assert.equal(r.cuerpo.error.codigo, 'CORREO_REGISTRADO');
});

pruebaBd('registro con datos inválidos responde 400 con el detalle de cada campo', async ({ api }) => {
  const r = await api.post('/auth/registro', { nombre: 'A', correo: 'no-es-correo', clave: 'corta' });
  assert.equal(r.status, 400);
  assert.equal(r.cuerpo.error.codigo, 'VALIDACION');
  const campos = r.cuerpo.error.detalles.map((d) => d.campo);
  assert.ok(campos.includes('nombre'));
  assert.ok(campos.includes('correo'));
  assert.ok(campos.includes('clave'));
});

pruebaBd('la contraseña se guarda con bcrypt, nunca en texto claro', async ({ api, pool }) => {
  await api.post('/auth/registro', { nombre: 'Clave Segura', correo: 'bcrypt@correo.pe', clave: 'Sillustani99' });
  const { rows } = await pool.query("SELECT clave_hash FROM usuarios WHERE correo = 'bcrypt@correo.pe'");
  assert.match(rows[0].clave_hash, /^\$2[aby]\$/);
  assert.ok(!rows[0].clave_hash.includes('Sillustani99'));
});

pruebaBd('login con clave incorrecta responde 401', async ({ api }) => {
  const r = await api.post('/auth/login', { correo: 'turista@explorepuno.pe', clave: 'equivocada1' });
  assert.equal(r.status, 401);
  assert.equal(r.cuerpo.error.mensaje, 'Correo o contraseña incorrectos');
});

pruebaBd('login con un correo que no existe responde el mismo 401', async ({ api }) => {
  const r = await api.post('/auth/login', { correo: 'nadie@explorepuno.pe', clave: 'ExplorePuno2026' });
  assert.equal(r.status, 401);
  assert.equal(r.cuerpo.error.mensaje, 'Correo o contraseña incorrectos');
});

pruebaBd('login correcto devuelve token, fecha de vencimiento y usuario', async ({ api }) => {
  const r = await api.post('/auth/login', { correo: ' Turista@ExplorePuno.pe ', clave: 'ExplorePuno2026' });
  assert.equal(r.status, 200);
  assert.ok(r.cuerpo.token);
  assert.ok(Date.parse(r.cuerpo.expiraEn) > Date.now());
  assert.equal(r.cuerpo.usuario.rol, 'USUARIO');
});

pruebaBd('una ruta con sesión sin token responde 401', async ({ api }) => {
  const r = await api.get('/auth/perfil');
  assert.equal(r.status, 401);
  assert.equal(r.cuerpo.error.codigo, 'NO_AUTENTICADO');
});

pruebaBd('un token alterado o firmado con otra clave responde 401', async ({ api }) => {
  const token = await api.login('turista@explorepuno.pe');
  const alterado = `${token.slice(0, -3)}abc`;
  assert.equal((await api.get('/auth/perfil', { token: alterado })).status, 401);

  const jwt = require('jsonwebtoken');
  const falso = jwt.sign({ sub: '1', rol: 'ADMIN' }, 'otra-clave', { jwtid: 'x' });
  assert.equal((await api.get('/auth/perfil', { token: falso })).status, 401);
});

pruebaBd('después de logout el mismo token ya no sirve', async ({ api }) => {
  const token = await api.login('turista@explorepuno.pe');
  assert.equal((await api.post('/auth/logout', undefined, { token })).status, 204);
  assert.equal((await api.get('/auth/perfil', { token })).status, 401);
  // Otra sesión de la misma persona sigue abierta.
  const otro = await api.login('turista@explorepuno.pe');
  assert.equal((await api.get('/auth/perfil', { token: otro })).status, 200);
});

pruebaBd('un JSON mal formado responde 400 con el formato de error', async ({ api }) => {
  const r = await api.crudo('POST', '/auth/login', '{"correo": ', { 'content-type': 'application/json' });
  assert.equal(r.status, 400);
  assert.equal(r.cuerpo.error.codigo, 'JSON_INVALIDO');
});
