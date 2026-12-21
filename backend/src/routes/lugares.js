const express = require('express');
const ruta = require('../utils/ruta');
const validar = require('../utils/validar');
const { errores } = require('../utils/errores');
const { z, idParam, paginacion } = require('../utils/esquemas');
const { TIPOS_LUGAR, COLUMNAS_LUGAR, lugarResumen, lugarDetalle, leerImagenes, leerLugar } = require('../utils/lugares');

// La categoría se acepta por id (3) o por slug (arqueologia), como llegue del filtro de la app.
const esquemaBusqueda = z.object({
  q: z.string().trim().max(100, 'Máximo 100 caracteres').optional(),
  tipo: z.enum(TIPOS_LUGAR, { error: 'El tipo debe ser ATRACTIVO o NEGOCIO' }).optional(),
  categoria: z.string().trim().max(70).optional(),
  ...paginacion,
});

// "Amantaní" y "amantani" deben encontrar lo mismo. translate() evita depender de la extensión unaccent.
const sinTildes = (texto) => texto.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase();
const SQL_SIN_TILDES = (columna) => `translate(lower(${columna}), 'áéíóúüñ', 'aeiouun')`;

// Arma el WHERE de la búsqueda pública. Solo lo PUBLICADO llega al visitante.
function filtroPublico({ q, tipo, categoria }) {
  const condiciones = ["l.estado = 'PUBLICADO'"];
  const valores = [];
  if (q) {
    valores.push(`%${sinTildes(q)}%`);
    const n = valores.length;
    condiciones.push(`(${SQL_SIN_TILDES('l.nombre')} LIKE $${n} OR ${SQL_SIN_TILDES('l.descripcion')} LIKE $${n}
                       OR ${SQL_SIN_TILDES("coalesce(l.distrito, '')")} LIKE $${n})`);
  }
  if (tipo) {
    valores.push(tipo);
    condiciones.push(`l.tipo = $${valores.length}`);
  }
  if (categoria) {
    if (/^\d+$/.test(categoria)) {
      valores.push(Number(categoria));
      condiciones.push(`c.id = $${valores.length}`);
    } else {
      valores.push(categoria);
      condiciones.push(`c.slug = $${valores.length}`);
    }
  }
  return { where: condiciones.join(' AND '), valores };
}

// Módulos 2 y 3 (I2): lugares públicos para Explorar, la Ficha y el mapa de I3. No exige sesión.
function crearRutaLugares({ db }) {
  const router = express.Router();

  // GET /lugares?q=&tipo=&categoria=&pagina=&tamano=  (RF-02, RF-03, RF-04; páginas de 20, RNF-03)
  router.get(
    '/',
    validar(esquemaBusqueda, 'query'),
    ruta(async (req, res) => {
      const { pagina, tamano } = req.consulta;
      const { where, valores } = filtroPublico(req.consulta);
      const n = valores.length;
      const [lista, conteo] = await Promise.all([
        db.query(
          `SELECT ${COLUMNAS_LUGAR} FROM lugares l JOIN categorias c ON c.id = l.categoria_id
            WHERE ${where} ORDER BY l.tipo, l.nombre, l.id LIMIT $${n + 1} OFFSET $${n + 2}`,
          [...valores, tamano, (pagina - 1) * tamano],
        ),
        db.query(
          `SELECT count(*)::int AS total FROM lugares l JOIN categorias c ON c.id = l.categoria_id WHERE ${where}`,
          valores,
        ),
      ]);
      res.json({ datos: lista.rows.map(lugarResumen), pagina, tamano, total: conteo.rows[0].total });
    }),
  );

  // GET /lugares/{id}: la Ficha. Un lugar en BORRADOR u OCULTO responde 404, como si no existiera.
  router.get(
    '/:id',
    validar(idParam, 'params'),
    ruta(async (req, res) => {
      const fila = await leerLugar(db, req.params.id, { soloPublicado: true });
      if (!fila) throw errores.noEncontrado('Lugar no encontrado');
      res.json(lugarDetalle(fila, await leerImagenes(db, fila.id)));
    }),
  );

  return router;
}

module.exports = crearRutaLugares;
