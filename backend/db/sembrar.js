// Carga los datos demo de db/seeds en orden (001, 002, ...). Cada archivo exporta sembrar(db).
// Uso: npm run db:seed
const fs = require('node:fs');
const path = require('node:path');

const CARPETA = path.join(__dirname, 'seeds');

async function sembrarTodo(db, opciones = {}) {
  const escribir = opciones.escribir || console.log;
  const archivos = fs.readdirSync(CARPETA).filter((f) => f.endsWith('.js')).sort();
  for (const archivo of archivos) {
    const { sembrar } = require(path.join(CARPETA, archivo));
    await sembrar(db, opciones);
    escribir(`Datos demo cargados: ${archivo}`);
  }
}

module.exports = sembrarTodo;

if (require.main === module) {
  const env = require('../src/config/env');
  const { pool } = require('../src/config/db');
  sembrarTodo(pool, { bcryptRondas: env.bcryptRondas })
    .then(() => console.log('Datos demo listos.'))
    .catch((error) => {
      console.error(error.message);
      process.exitCode = 1;
    })
    .finally(() => pool.end());
}
