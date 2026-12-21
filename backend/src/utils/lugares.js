// Piezas comunes del catálogo (I2): columnas, forma pública de un lugar y sus imágenes.
// Las usan routes/lugares.js, routes/negocios.js y routes/admin-catalogo.js.

const TIPOS_LUGAR = ['ATRACTIVO', 'NEGOCIO'];
const ESTADOS_LUGAR = ['BORRADOR', 'PUBLICADO', 'OCULTO'];

// Promedio y total de reseñas visibles (I4): salen de la vista de la migración 004.
// Un lugar sin reseñas tiene promedio null y total 0.
const SQL_PROMEDIO = '(SELECT v.promedio FROM vista_promedio_lugar v WHERE v.lugar_id = l.id)';
const SQL_TOTAL_RESENAS = 'COALESCE((SELECT v.total FROM vista_promedio_lugar v WHERE v.lugar_id = l.id), 0)';

// Columnas de lugares con su categoría y su primera imagen. Se usa con "FROM lugares l JOIN categorias c".
const COLUMNAS_LUGAR = `
  l.id, l.tipo, l.nombre, l.slug, l.descripcion, l.recomendaciones, l.direccion, l.distrito,
  l.latitud::float8 AS latitud, l.longitud::float8 AS longitud, l.horario, l.telefono, l.sitio_web,
  l.precio_referencial, l.estado, l.es_demo, l.fuente, l.creado_en, l.actualizado_en,
  c.id AS categoria_id, c.nombre AS categoria_nombre, c.slug AS categoria_slug,
  (SELECT i.url FROM imagenes_lugar i WHERE i.lugar_id = l.id ORDER BY i.orden, i.id LIMIT 1) AS imagen_principal,
  ${SQL_PROMEDIO} AS promedio,
  ${SQL_TOTAL_RESENAS}::int AS total_resenas`;

function numeroONull(valor) {
  return valor == null ? null : Number(valor);
}

// Tarjeta de Explorar: lo justo para la lista y el mapa de I3.
function lugarResumen(fila) {
  return {
    id: fila.id,
    tipo: fila.tipo,
    nombre: fila.nombre,
    categoria: { id: fila.categoria_id, nombre: fila.categoria_nombre, slug: fila.categoria_slug },
    distrito: fila.distrito,
    latitud: fila.latitud,
    longitud: fila.longitud,
    imagenPrincipal: fila.imagen_principal,
    promedio: numeroONull(fila.promedio),
    totalResenas: fila.total_resenas,
    esDemo: fila.es_demo,
  };
}

// Ficha completa. imagenes llega aparte porque es una lista.
function lugarDetalle(fila, imagenes = []) {
  return {
    ...lugarResumen(fila),
    descripcion: fila.descripcion,
    recomendaciones: fila.recomendaciones,
    direccion: fila.direccion,
    horario: fila.horario,
    telefono: fila.telefono,
    sitioWeb: fila.sitio_web,
    precioReferencial: fila.precio_referencial,
    fuente: fila.fuente,
    imagenes,
    actualizadoEn: fila.actualizado_en,
  };
}

// Vista del administrador: la ficha más el estado.
function lugarAdmin(fila, imagenes = []) {
  return { ...lugarDetalle(fila, imagenes), estado: fila.estado, creadoEn: fila.creado_en };
}

function imagenPublica(fila) {
  return { id: fila.id, url: fila.url, descripcion: fila.descripcion, credito: fila.credito };
}

async function leerImagenes(db, lugarId) {
  const { rows } = await db.query(
    'SELECT id, url, descripcion, credito FROM imagenes_lugar WHERE lugar_id = $1 ORDER BY orden, id',
    [lugarId],
  );
  return rows.map(imagenPublica);
}

// Lee un lugar con su categoría. publicado = true filtra a los que ve el visitante.
async function leerLugar(db, id, { soloPublicado = false, bloquear = false } = {}) {
  const { rows } = await db.query(
    `SELECT ${COLUMNAS_LUGAR} FROM lugares l JOIN categorias c ON c.id = l.categoria_id
      WHERE l.id = $1 ${soloPublicado ? "AND l.estado = 'PUBLICADO'" : ''}
      ${bloquear ? 'FOR UPDATE OF l' : ''}`,
    [id],
  );
  return rows[0] ?? null;
}

module.exports = {
  TIPOS_LUGAR,
  ESTADOS_LUGAR,
  COLUMNAS_LUGAR,
  lugarResumen,
  lugarDetalle,
  lugarAdmin,
  leerImagenes,
  leerLugar,
};
