// Validación de los campos de un lugar (I2). La usan la solicitud del responsable y el administrador.
const { z } = require('./esquemas');
const { TIPOS_LUGAR, ESTADOS_LUGAR } = require('./lugares');

const textoOpcional = (max, mensaje) => z.string().trim().max(max, mensaje).nullable();

const camposEditables = {
  telefono: z
    .string()
    .trim()
    .regex(/^\+?[0-9 ()-]{6,30}$/, 'El teléfono solo puede tener números, espacios, guiones y un + al inicio')
    .nullable(),
  horario: textoOpcional(200, 'El horario no puede pasar de 200 caracteres'),
  sitioWeb: z
    .string()
    .trim()
    .max(300, 'La web no puede pasar de 300 caracteres')
    .regex(/^https?:\/\/[^\s]+\.[^\s]+$/i, 'La web debe empezar con http:// o https://')
    .nullable(),
  descripcion: z
    .string({ error: 'La descripción es obligatoria' })
    .trim()
    .min(20, 'La descripción debe tener al menos 20 caracteres')
    .max(2000, 'La descripción no puede pasar de 2000 caracteres'),
};

const imagen = z.object({
  url: z.string().trim().regex(/^https?:\/\/[^\s]+$/i, 'La imagen debe ser una URL http:// o https://').max(500),
  descripcion: z.string().trim().min(3, 'Describe la imagen para el lector de pantalla').max(200),
  credito: z.string().trim().max(200).nullable().optional(),
});

// Campos del lugar que el administrador crea o edita.
const camposLugar = {
  tipo: z.enum(TIPOS_LUGAR, { error: 'El tipo debe ser ATRACTIVO o NEGOCIO' }),
  categoriaId: z.coerce.number({ error: 'categoriaId debe ser un número' }).int().positive(),
  nombre: z.string({ error: 'El nombre es obligatorio' }).trim().min(3, 'El nombre debe tener al menos 3 caracteres').max(120),
  descripcion: camposEditables.descripcion,
  recomendaciones: textoOpcional(2000, 'Máximo 2000 caracteres'),
  direccion: textoOpcional(200, 'Máximo 200 caracteres'),
  distrito: textoOpcional(80, 'Máximo 80 caracteres'),
  latitud: z.number({ error: 'La latitud es obligatoria y debe ser un número' }).min(-90).max(90),
  longitud: z.number({ error: 'La longitud es obligatoria y debe ser un número' }).min(-180).max(180),
  horario: camposEditables.horario,
  telefono: camposEditables.telefono,
  sitioWeb: camposEditables.sitioWeb,
  precioReferencial: textoOpcional(120, 'Máximo 120 caracteres'),
  estado: z.enum(ESTADOS_LUGAR, { error: 'El estado debe ser BORRADOR, PUBLICADO u OCULTO' }),
  esDemo: z.boolean({ error: 'esDemo debe ser true o false' }),
  fuente: textoOpcional(300, 'Máximo 300 caracteres'),
  imagenes: z.array(imagen).max(10, 'Como máximo 10 imágenes'),
};

// Nombre de cada campo de la API → columna de la tabla lugares.
const COLUMNA_DE = {
  tipo: 'tipo',
  categoriaId: 'categoria_id',
  nombre: 'nombre',
  descripcion: 'descripcion',
  recomendaciones: 'recomendaciones',
  direccion: 'direccion',
  distrito: 'distrito',
  latitud: 'latitud',
  longitud: 'longitud',
  horario: 'horario',
  telefono: 'telefono',
  sitioWeb: 'sitio_web',
  precioReferencial: 'precio_referencial',
  estado: 'estado',
  esDemo: 'es_demo',
  fuente: 'fuente',
};

module.exports = { camposEditables, camposLugar, COLUMNA_DE };
