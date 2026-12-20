const test = require('node:test');
const assert = require('node:assert/strict');
const crearApp = require('../src/app');

async function pedir(app, ruta) {
  const servidor = app.listen(0);
  try {
    const { port } = servidor.address();
    const respuesta = await fetch(`http://127.0.0.1:${port}${ruta}`);
    return { status: respuesta.status, cuerpo: await respuesta.json() };
  } finally {
    servidor.close();
  }
}

test('salud responde 200 cuando la base de datos está conectada', async () => {
  const app = crearApp({ verificarBd: async () => {} });
  const { status, cuerpo } = await pedir(app, '/api/v1/salud');
  assert.equal(status, 200);
  assert.deepEqual(cuerpo, { estado: 'ok', baseDeDatos: 'conectada' });
});

test('salud responde 503 cuando no hay conexión a la base de datos', async () => {
  const app = crearApp({
    verificarBd: async () => {
      throw new Error('connect ECONNREFUSED');
    },
  });
  const { status, cuerpo } = await pedir(app, '/api/v1/salud');
  assert.equal(status, 503);
  assert.equal(cuerpo.baseDeDatos, 'sin conexión');
});

test('una ruta inexistente responde 404 con el formato de error', async () => {
  const app = crearApp({ verificarBd: async () => {} });
  const { status, cuerpo } = await pedir(app, '/api/v1/no-existe');
  assert.equal(status, 404);
  assert.equal(cuerpo.error.codigo, 'NO_ENCONTRADO');
});
