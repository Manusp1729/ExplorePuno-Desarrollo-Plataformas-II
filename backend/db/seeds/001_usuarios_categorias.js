// Datos demo de I1: cuentas de cada rol y categorías base. Se puede correr varias veces.
const bcrypt = require('bcryptjs');

// Cuentas demo (marcadas con es_demo). La clave es la misma para las cuatro y está en el README.
const CLAVE_DEMO = 'ExplorePuno2026';
const CUENTAS_DEMO = [
  { nombre: 'Administración ExplorePuno', correo: 'admin@explorepuno.pe', rol: 'ADMIN' },
  { nombre: 'Turista Demo', correo: 'turista@explorepuno.pe', rol: 'USUARIO' },
  { nombre: 'Turista Dos', correo: 'turista2@explorepuno.pe', rol: 'USUARIO' },
  { nombre: 'Responsable Demo', correo: 'responsable@explorepuno.pe', rol: 'RESPONSABLE' },
];

const CATEGORIAS = [
  ['Naturaleza y lago', 'naturaleza-y-lago', 'ATRACTIVO', 'Lago Titicaca, islas, reservas y paisajes'],
  ['Arqueología', 'arqueologia', 'ATRACTIVO', 'Sitios prehispánicos como Sillustani o Cutimbo'],
  ['Iglesias y arquitectura', 'iglesias-y-arquitectura', 'ATRACTIVO', 'Templos coloniales, catedrales y edificios históricos'],
  ['Museos y cultura', 'museos-y-cultura', 'ATRACTIVO', 'Museos, centros culturales y artesanía'],
  ['Miradores', 'miradores', 'ATRACTIVO', 'Puntos altos con vista a la ciudad o al lago'],
  ['Turismo vivencial', 'turismo-vivencial', 'ATRACTIVO', 'Comunidades que reciben visitantes'],
  ['Restaurante', 'restaurante', 'NEGOCIO', 'Restaurantes, cafés y comida típica'],
  ['Hospedaje', 'hospedaje', 'NEGOCIO', 'Hoteles, hostales y casas de hospedaje'],
  ['Transporte', 'transporte', 'NEGOCIO', 'Lanchas, buses, taxis y traslados'],
  ['Servicio turístico', 'servicio-turistico', 'NEGOCIO', 'Agencias, guías y otros servicios'],
];

async function sembrar(db, { bcryptRondas = 10 } = {}) {
  const hash = await bcrypt.hash(CLAVE_DEMO, bcryptRondas);
  for (const cuenta of CUENTAS_DEMO) {
    await db.query(
      `INSERT INTO usuarios (nombre, correo, clave_hash, rol, es_demo) VALUES ($1, $2, $3, $4, TRUE)
       ON CONFLICT (lower(correo)) DO NOTHING`,
      [cuenta.nombre, cuenta.correo, hash, cuenta.rol],
    );
  }
  for (const [nombre, slug, tipo, descripcion] of CATEGORIAS) {
    await db.query(
      `INSERT INTO categorias (nombre, slug, tipo, descripcion) VALUES ($1, $2, $3, $4)
       ON CONFLICT DO NOTHING`,
      [nombre, slug, tipo, descripcion],
    );
  }
}

module.exports = { sembrar, CLAVE_DEMO, CUENTAS_DEMO };
