// Datos demo de I4: reseñas de ejemplo (marcadas como demo en el texto), una oculta por moderación,
// un reporte pendiente y favoritos del turista. Se puede correr varias veces: la reseña es única por lugar y usuario.

const RESENAS = [
  { correo: 'turista@explorepuno.pe', lugar: 'islas-flotantes-de-los-uros', calificacion: 5, comentario: '(Demo) Muy buena visita, la explicación de cómo hacen las islas con totora fue lo mejor.' },
  { correo: 'turista2@explorepuno.pe', lugar: 'islas-flotantes-de-los-uros', calificacion: 4, comentario: '(Demo) Bonito, aunque hay bastante gente a media mañana. Mejor ir temprano.' },
  { correo: 'turista@explorepuno.pe', lugar: 'complejo-arqueologico-de-sillustani', calificacion: 5, comentario: '(Demo) Las chullpas al atardecer valen la pena. Llevar abrigo.' },
  { correo: 'turista2@explorepuno.pe', lugar: 'isla-taquile', calificacion: 4, comentario: '(Demo) El viaje en lancha es largo, pero los tejidos y la vista lo compensan.' },
  { correo: 'turista2@explorepuno.pe', lugar: 'demo-restaurante-totora', calificacion: 3, comentario: '(Demo) Comida rica, la atención fue lenta un sábado.' },
  {
    correo: 'turista@explorepuno.pe', lugar: 'catedral-de-puno', calificacion: 1, comentario: '(Demo) Reseña de prueba para la moderación: contenido fuera de tema.',
    estado: 'OCULTA', motivo: 'Demo: oculta por el administrador porque no habla del lugar',
  },
];

const FAVORITOS = [
  { correo: 'turista@explorepuno.pe', lugares: ['complejo-arqueologico-de-sillustani', 'isla-taquile'] },
];

// turista reporta la reseña de turista2 en el restaurante demo: el administrador la encuentra en ?reportadas=true.
const REPORTES = [
  { correo: 'turista@explorepuno.pe', autor: 'turista2@explorepuno.pe', lugar: 'demo-restaurante-totora', motivo: 'FALSA', detalle: '(Demo) Reporte de ejemplo para la moderación' },
];

async function id(db, sql, valor) {
  const { rows } = await db.query(sql, [valor]);
  return rows[0]?.id ?? null;
}

const usuarioId = (db, correo) => id(db, 'SELECT id FROM usuarios WHERE lower(correo) = $1', correo);
const lugarId = (db, slug) => id(db, 'SELECT id FROM lugares WHERE slug = $1', slug);

async function sembrar(db) {
  for (const r of RESENAS) {
    const [u, l] = [await usuarioId(db, r.correo), await lugarId(db, r.lugar)];
    if (!u || !l) continue;
    await db.query(
      `INSERT INTO resenas (lugar_id, usuario_id, calificacion, comentario, estado, motivo_moderacion)
       VALUES ($1, $2, $3, $4, $5, $6) ON CONFLICT (lugar_id, usuario_id) DO NOTHING`,
      [l, u, r.calificacion, r.comentario, r.estado ?? 'VISIBLE', r.motivo ?? null],
    );
  }
  for (const p of REPORTES) {
    await db.query(
      `INSERT INTO reportes_resena (resena_id, usuario_id, motivo, detalle)
       SELECT r.id, $1, $4, $5 FROM resenas r WHERE r.usuario_id = $2 AND r.lugar_id = $3
       ON CONFLICT (resena_id, usuario_id) DO NOTHING`,
      [await usuarioId(db, p.correo), await usuarioId(db, p.autor), await lugarId(db, p.lugar), p.motivo, p.detalle],
    );
  }
  for (const f of FAVORITOS) {
    const u = await usuarioId(db, f.correo);
    if (!u) continue;
    for (const slug of f.lugares) {
      const l = await lugarId(db, slug);
      if (l) await db.query('INSERT INTO favoritos (usuario_id, lugar_id) VALUES ($1, $2) ON CONFLICT DO NOTHING', [u, l]);
    }
  }
}

module.exports = { sembrar };
