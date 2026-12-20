const { z } = require('zod');

// Piezas de validación comunes. Los mensajes van en español porque la app los muestra tal cual.
const correo = z
  .string({ error: 'El correo es obligatorio' })
  .trim()
  .toLowerCase()
  .pipe(z.email({ error: 'El correo no tiene un formato válido' }).max(255, 'El correo es demasiado largo'));

const nombre = z
  .string({ error: 'El nombre es obligatorio' })
  .trim()
  .min(2, 'El nombre debe tener al menos 2 caracteres')
  .max(100, 'El nombre no puede pasar de 100 caracteres');

// bcrypt solo usa los primeros 72 bytes, por eso el máximo.
const claveNueva = z
  .string({ error: 'La contraseña es obligatoria' })
  .min(8, 'La contraseña debe tener al menos 8 caracteres')
  .max(72, 'La contraseña no puede pasar de 72 caracteres')
  .regex(/[A-Za-zÁÉÍÓÚÑáéíóúñ]/, 'La contraseña debe tener al menos una letra')
  .regex(/\d/, 'La contraseña debe tener al menos un número');

const claveIngresada = z.string({ error: 'La contraseña es obligatoria' }).min(1, 'La contraseña es obligatoria');

const idParam = z.object({
  id: z.coerce.number({ error: 'El id debe ser un número' }).int('El id debe ser un número entero').positive('El id debe ser positivo'),
});

// Paginación común: ?pagina=1&tamano=20 → respuesta { datos, pagina, tamano, total }.
const paginacion = {
  pagina: z.coerce.number().int().min(1, 'La página empieza en 1').default(1),
  tamano: z.coerce.number().int().min(1).max(100, 'Como máximo 100 por página').default(20),
};

const ROLES = ['USUARIO', 'RESPONSABLE', 'ADMIN'];
const TIPOS_CATEGORIA = ['ATRACTIVO', 'NEGOCIO'];

module.exports = { z, correo, nombre, claveNueva, claveIngresada, idParam, paginacion, ROLES, TIPOS_CATEGORIA };
