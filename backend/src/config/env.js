require('dotenv').config();

const esPrueba = process.env.NODE_ENV === 'test';
const esProduccion = process.env.NODE_ENV === 'production';

const SECRETO_DE_DESARROLLO = 'solo-para-desarrollo-cambia-JWT_SECRET-en-tu-.env';

if (!process.env.JWT_SECRET && esProduccion) {
  throw new Error('Falta JWT_SECRET en el .env: el servidor no arranca en producción sin él.');
}
if (!process.env.JWT_SECRET && !esPrueba) {
  console.warn('Aviso: JWT_SECRET no está en el .env; se usa una clave de desarrollo. No la uses fuera de tu PC.');
}

const env = {
  port: Number(process.env.PORT) || 3000,
  esPrueba,
  db: {
    host: process.env.DB_HOST || 'localhost',
    port: Number(process.env.DB_PORT) || 5432,
    database: process.env.DB_NAME || 'explorepuno',
    user: process.env.DB_USER || 'postgres',
    password: process.env.DB_PASSWORD || '',
  },
  // Base que usan las pruebas automáticas: se borra y se vuelve a crear en cada corrida.
  dbPruebas: process.env.DB_NAME_TEST || 'explorepuno_test',
  jwt: {
    secreto: process.env.JWT_SECRET || SECRETO_DE_DESARROLLO,
    expiraEn: process.env.JWT_EXPIRA || '8h',
  },
  bcryptRondas: Number(process.env.BCRYPT_RONDAS) || 10,
};

module.exports = env;
