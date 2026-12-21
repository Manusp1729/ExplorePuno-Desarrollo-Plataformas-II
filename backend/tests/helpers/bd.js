// Prepara la base de pruebas (DB_NAME_TEST, por defecto explorepuno_test): borra todo,
// aplica las migraciones y carga los datos demo. Si PostgreSQL no responde, las pruebas que
// necesitan base se saltan con un aviso (en CI fallan, porque ahí siempre debe haber base).
process.env.NODE_ENV = 'test';
const test = require('node:test');
const env = require('../../src/config/env');
const { crearPool } = require('../../src/config/db');
const migrar = require('../../db/migrar');
const sembrarTodo = require('../../db/sembrar');
const crearApp = require('../../src/app');

const JWT_PRUEBAS = { secreto: 'secreto-de-pruebas', expiraEn: '1h' };
let preparada;

async function prepararBd() {
  if (preparada) return preparada;
  preparada = (async () => {
    const pool = crearPool({ ...env.db, database: env.dbPruebas });
    try {
      await pool.query('SELECT 1');
    } catch (error) {
      await pool.end().catch(() => {});
      if (process.env.CI) throw error;
      return { error };
    }
    await pool.query('DROP SCHEMA public CASCADE; CREATE SCHEMA public;');
    const silencio = () => {};
    await migrar(pool, { escribir: silencio });
    await sembrarTodo(pool, { bcryptRondas: 4, escribir: silencio });
    const app = crearApp({ db: pool, jwt: JWT_PRUEBAS, bcryptRondas: 4, registrar: false });
    const servidor = app.listen(0);
    await new Promise((resolve) => servidor.once('listening', resolve));
    const base = `http://127.0.0.1:${servidor.address().port}/api/v1`;
    return { pool, base, servidor };
  })();
  return preparada;
}

// Al terminar el archivo de pruebas se cierra el servidor y la conexión.
test.after(async () => {
  if (!preparada) return;
  const ctx = await preparada.catch(() => ({}));
  if (ctx.servidor) ctx.servidor.close();
  if (ctx.pool) await ctx.pool.end();
});

// Igual que test(), pero recibe { pool, api } y se salta si no hay PostgreSQL.
function pruebaBd(nombre, fn) {
  test(nombre, async (t) => {
    const ctx = await prepararBd();
    if (ctx.error) {
      t.skip(`sin PostgreSQL en ${env.db.host}:${env.db.port}/${env.dbPruebas} (${ctx.error.message})`);
      return;
    }
    await fn({ pool: ctx.pool, api: crearCliente(ctx.base) });
  });
}

function crearCliente(base) {
  async function pedir(metodo, ruta, { token, cuerpo } = {}) {
    const headers = {};
    if (token) headers.authorization = `Bearer ${token}`;
    if (cuerpo !== undefined) headers['content-type'] = 'application/json';
    const respuesta = await fetch(base + ruta, {
      method: metodo,
      headers,
      body: cuerpo === undefined ? undefined : JSON.stringify(cuerpo),
    });
    const texto = await respuesta.text();
    return { status: respuesta.status, cuerpo: texto ? JSON.parse(texto) : null };
  }
  async function crudo(metodo, ruta, cuerpo, headers = {}) {
    const respuesta = await fetch(base + ruta, { method: metodo, headers, body: cuerpo });
    const texto = await respuesta.text();
    return { status: respuesta.status, cuerpo: texto ? JSON.parse(texto) : null };
  }
  return {
    crudo,
    get: (ruta, op) => pedir('GET', ruta, op),
    post: (ruta, cuerpo, op = {}) => pedir('POST', ruta, { ...op, cuerpo }),
    patch: (ruta, cuerpo, op = {}) => pedir('PATCH', ruta, { ...op, cuerpo }),
    put: (ruta, cuerpo, op = {}) => pedir('PUT', ruta, { ...op, cuerpo }),
    delete: (ruta, op) => pedir('DELETE', ruta, op),
    async login(correo, clave = 'ExplorePuno2026') {
      const r = await pedir('POST', '/auth/login', { cuerpo: { correo, clave } });
      if (r.status !== 200) throw new Error(`login de ${correo} falló: ${r.status} ${JSON.stringify(r.cuerpo)}`);
      return r.cuerpo.token;
    },
  };
}

module.exports = { pruebaBd, JWT_PRUEBAS };
