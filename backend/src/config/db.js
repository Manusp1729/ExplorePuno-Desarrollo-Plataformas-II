const { Pool } = require('pg');
const env = require('./env');

const pool = new Pool({
  ...env.db,
  connectionTimeoutMillis: 3000,
});

async function verificarConexion() {
  await pool.query('SELECT 1');
}

module.exports = { pool, verificarConexion };
