// Datos demo de I3: un itinerario para turista y otro para turista2 (este sirve para probar CA-07).
// Se puede correr varias veces: un itinerario demo se reconoce por su dueño y su nombre.

const ITINERARIOS = [
  {
    correo: 'turista@explorepuno.pe',
    nombre: 'Fin de semana en Puno (demo)',
    fecha: '2027-01-16',
    notas: 'Itinerario de demostración. Llevar abrigo y bloqueador.',
    paradas: ['islas-flotantes-de-los-uros', 'catedral-de-puno', 'mirador-kuntur-wasi'],
  },
  {
    correo: 'turista2@explorepuno.pe',
    nombre: 'Ruta arqueológica (demo)',
    fecha: '2027-01-20',
    notas: null,
    paradas: ['complejo-arqueologico-de-sillustani', 'complejo-arqueologico-de-cutimbo'],
  },
];

async function sembrar(db) {
  for (const it of ITINERARIOS) {
    const usuario = await db.query('SELECT id FROM usuarios WHERE lower(correo) = $1', [it.correo]);
    if (!usuario.rows[0]) continue;
    const usuarioId = usuario.rows[0].id;
    const existe = await db.query('SELECT 1 FROM itinerarios WHERE usuario_id = $1 AND nombre = $2', [usuarioId, it.nombre]);
    if (existe.rows[0]) continue;

    const { rows } = await db.query(
      'INSERT INTO itinerarios (usuario_id, nombre, fecha, notas) VALUES ($1, $2, $3, $4) RETURNING id',
      [usuarioId, it.nombre, it.fecha, it.notas],
    );
    let orden = 1;
    for (const slug of it.paradas) {
      const lugar = await db.query('SELECT id FROM lugares WHERE slug = $1', [slug]);
      if (!lugar.rows[0]) continue;
      await db.query(
        'INSERT INTO itinerario_paradas (itinerario_id, lugar_id, orden) VALUES ($1, $2, $3)',
        [rows[0].id, lugar.rows[0].id, orden],
      );
      orden += 1;
    }
  }
}

module.exports = { sembrar };
