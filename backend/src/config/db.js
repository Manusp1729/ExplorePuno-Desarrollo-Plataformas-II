const { Pool } = require('pg');
const env = require('./env');

function crearPool(config = env.db) {
  return new Pool({ ...config, connectionTimeoutMillis: 3000 });
}

const pool = crearPool();

async function verificarConexion(db = pool) {
  await db.query('SELECT 1');
}

// Ejecuta fn dentro de una transacción: si fn lanza un error, se deshace todo.
async function enTransaccion(db, fn) {
  const cliente = await db.connect();
  try {
    await cliente.query('BEGIN');
    const resultado = await fn(cliente);
    await cliente.query('COMMIT');
    return resultado;
  } catch (error) {
    await cliente.query('ROLLBACK');
    throw error;
  } finally {
    cliente.release();
  }
}

module.exports = { pool, crearPool, verificarConexion, enTransaccion };
