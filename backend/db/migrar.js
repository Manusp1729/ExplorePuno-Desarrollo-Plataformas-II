// Aplica en orden las migraciones de db/migrations que aún no se aplicaron.
// Uso: npm run db:migrate
const fs = require('node:fs');
const path = require('node:path');

const CARPETA = path.join(__dirname, 'migrations');

async function migrar(db, { escribir = console.log } = {}) {
  await db.query(`CREATE TABLE IF NOT EXISTS migraciones (
    nombre VARCHAR(200) PRIMARY KEY,
    aplicada_en TIMESTAMPTZ NOT NULL DEFAULT now()
  )`);
  const { rows } = await db.query('SELECT nombre FROM migraciones');
  const aplicadas = new Set(rows.map((r) => r.nombre));
  const archivos = fs.readdirSync(CARPETA).filter((f) => f.endsWith('.sql')).sort();

  for (const archivo of archivos) {
    if (aplicadas.has(archivo)) continue;
    const sql = fs.readFileSync(path.join(CARPETA, archivo), 'utf8');
    const cliente = await db.connect();
    try {
      await cliente.query('BEGIN');
      await cliente.query(sql);
      await cliente.query('INSERT INTO migraciones (nombre) VALUES ($1)', [archivo]);
      await cliente.query('COMMIT');
      escribir(`Migración aplicada: ${archivo}`);
    } catch (error) {
      await cliente.query('ROLLBACK');
      error.message = `Falló la migración ${archivo}: ${error.message}`;
      throw error;
    } finally {
      cliente.release();
    }
  }
}

module.exports = migrar;

if (require.main === module) {
  const { pool } = require('../src/config/db');
  migrar(pool)
    .then(() => console.log('Base de datos al día.'))
    .catch((error) => {
      console.error(error.message);
      process.exitCode = 1;
    })
    .finally(() => pool.end());
}
