// CA-07 (paso 1.14): nadie modifica datos ajenos ni usa rutas de otro rol.
// Cada ruta de I1 se prueba con cada actor; la tabla está en docs/06-pruebas/ca07-control-de-acceso.md.
// I2, I3 e I4 agregan sus rutas a RUTAS con el estado que espera cada actor.
const assert = require('node:assert/strict');
const { pruebaBd } = require('./helpers/bd');

// Estado esperado por actor: visitante (sin token), turista2 (USUARIO), responsable, admin.
// El id 2 es turista@explorepuno.pe: para turista2 es una cuenta ajena.
const RUTAS = [
  { metodo: 'get', ruta: '/categorias', esperado: { visitante: 200, turista2: 200, responsable: 200, admin: 200 } },
  { metodo: 'get', ruta: '/auth/perfil', esperado: { visitante: 401, turista2: 200, responsable: 200, admin: 200 } },
  {
    metodo: 'patch', ruta: '/auth/perfil', cuerpo: { nombre: 'Nombre Propio' },
    esperado: { visitante: 401, turista2: 200, responsable: 200, admin: 200 },
  },
  {
    metodo: 'patch', ruta: '/auth/clave', cuerpo: { claveActual: 'incorrecta1', claveNueva: 'OtraClave2026' },
    // Con sesión llega a validar la clave actual (400): nunca cambia la de otra persona.
    esperado: { visitante: 401, turista2: 400, responsable: 400, admin: 400 },
  },
  { metodo: 'get', ruta: '/admin/usuarios', esperado: { visitante: 401, turista2: 403, responsable: 403, admin: 200 } },
  {
    metodo: 'patch', ruta: '/admin/usuarios/2', cuerpo: { rol: 'USUARIO' },
    esperado: { visitante: 401, turista2: 403, responsable: 403, admin: 200 },
  },
  {
    metodo: 'post', ruta: '/admin/usuarios/2/clave-temporal',
    esperado: { visitante: 401, turista2: 403, responsable: 403, admin: 200 },
  },
  {
    metodo: 'post', ruta: '/admin/categorias', cuerpo: { nombre: 'Prueba CA-07', tipo: 'ATRACTIVO' },
    esperado: { visitante: 401, turista2: 403, responsable: 403, admin: 201 },
  },
  {
    metodo: 'patch', ruta: '/admin/categorias/1', cuerpo: { descripcion: 'Editada en CA-07' },
    esperado: { visitante: 401, turista2: 403, responsable: 403, admin: 200 },
  },
  // I2 · catálogo. En la base de pruebas el lugar 1 es Uros y el 12 es el hostal demo, que no es del responsable.
  { metodo: 'get', ruta: '/lugares', esperado: { visitante: 200, turista2: 200, responsable: 200, admin: 200 } },
  { metodo: 'get', ruta: '/lugares/1', esperado: { visitante: 200, turista2: 200, responsable: 200, admin: 200 } },
  { metodo: 'get', ruta: '/negocios/mios', esperado: { visitante: 401, turista2: 403, responsable: 200, admin: 403 } },
  {
    metodo: 'post', ruta: '/negocios/12/solicitudes', cuerpo: { horario: 'Negocio ajeno' },
    esperado: { visitante: 401, turista2: 403, responsable: 403, admin: 403 },
  },
  { metodo: 'get', ruta: '/admin/lugares', esperado: { visitante: 401, turista2: 403, responsable: 403, admin: 200 } },
  {
    metodo: 'patch', ruta: '/admin/lugares/1', cuerpo: { recomendaciones: 'Editada en CA-07' },
    esperado: { visitante: 401, turista2: 403, responsable: 403, admin: 200 },
  },
  {
    metodo: 'post', ruta: '/admin/lugares/12/responsables', cuerpo: { usuarioId: 4 },
    esperado: { visitante: 401, turista2: 403, responsable: 403, admin: 201 },
  },
  { metodo: 'get', ruta: '/admin/solicitudes', esperado: { visitante: 401, turista2: 403, responsable: 403, admin: 200 } },
  // I3 · itinerarios. El 1 es de turista: para los demás actores no existe (404, no 403).
  { metodo: 'get', ruta: '/itinerarios', esperado: { visitante: 401, turista2: 200, responsable: 200, admin: 200 } },
  { metodo: 'get', ruta: '/itinerarios/1', esperado: { visitante: 401, turista2: 404, responsable: 404, admin: 404 } },
  {
    metodo: 'patch', ruta: '/itinerarios/1', cuerpo: { nombre: 'Intruso CA-07' },
    esperado: { visitante: 401, turista2: 404, responsable: 404, admin: 404 },
  },
  {
    metodo: 'post', ruta: '/itinerarios/1/paradas', cuerpo: { lugarId: 2 },
    esperado: { visitante: 401, turista2: 404, responsable: 404, admin: 404 },
  },
  { metodo: 'delete', ruta: '/itinerarios/1', esperado: { visitante: 401, turista2: 404, responsable: 404, admin: 404 } },
  // I4 · reseñas, favoritos, recomendaciones y moderación. La reseña 1 es de turista (en Uros):
  // nadie más la cambia ni la borra, ni siquiera el admin, que solo puede ocultarla.
  { metodo: 'get', ruta: '/lugares/1/resenas', esperado: { visitante: 200, turista2: 200, responsable: 200, admin: 200 } },
  {
    metodo: 'patch', ruta: '/resenas/1', cuerpo: { calificacion: 1 },
    esperado: { visitante: 401, turista2: 403, responsable: 403, admin: 403 },
  },
  { metodo: 'delete', ruta: '/resenas/1', esperado: { visitante: 401, turista2: 403, responsable: 403, admin: 403 } },
  // Reportar está abierto a cualquier cuenta que no sea la autora.
  {
    metodo: 'post', ruta: '/resenas/1/reportes', cuerpo: { motivo: 'SPAM' },
    esperado: { visitante: 401, turista2: 201, responsable: 201, admin: 201 },
  },
  { metodo: 'get', ruta: '/favoritos', esperado: { visitante: 401, turista2: 200, responsable: 200, admin: 200 } },
  { metodo: 'get', ruta: '/recomendaciones', esperado: { visitante: 200, turista2: 200, responsable: 200, admin: 200 } },
  { metodo: 'get', ruta: '/admin/resenas', esperado: { visitante: 401, turista2: 403, responsable: 403, admin: 200 } },
  { metodo: 'get', ruta: '/admin/resenas?reportadas=true', esperado: { visitante: 401, turista2: 403, responsable: 403, admin: 200 } },
  {
    metodo: 'patch', ruta: '/admin/resenas/1', cuerpo: { estado: 'VISIBLE' },
    esperado: { visitante: 401, turista2: 403, responsable: 403, admin: 200 },
  },
];

const CUENTAS = {
  turista2: 'turista2@explorepuno.pe',
  responsable: 'responsable@explorepuno.pe',
  admin: 'admin@explorepuno.pe',
};

pruebaBd('CA-07: cada ruta de I1, I2, I3 e I4 responde 401, 403 o éxito según el actor', async ({ api }) => {
  const tokens = { visitante: undefined };
  for (const [actor, correo] of Object.entries(CUENTAS)) tokens[actor] = await api.login(correo);

  const fallas = [];
  // El admin va al final: sus cambios (clave temporal de turista) no afectan a los demás actores.
  for (const actor of ['visitante', 'turista2', 'responsable', 'admin']) {
    for (const { metodo, ruta, cuerpo, esperado } of RUTAS) {
      const r = metodo === 'get' || metodo === 'delete' ? await api[metodo](ruta, { token: tokens[actor] })
        : await api[metodo](ruta, cuerpo, { token: tokens[actor] });
      if (r.status !== esperado[actor]) {
        fallas.push(`${metodo.toUpperCase()} ${ruta} como ${actor}: esperaba ${esperado[actor]}, llegó ${r.status}`);
      }
    }
  }
  assert.deepEqual(fallas, []);
});

pruebaBd('CA-07: turista2 no puede cambiar el perfil de turista ni con su id en la ruta o el cuerpo', async ({ api, pool }) => {
  const turista2 = await api.login('turista2@explorepuno.pe');
  const antes = (await pool.query("SELECT nombre, rol FROM usuarios WHERE correo = 'turista@explorepuno.pe'")).rows[0];

  // PATCH /auth/perfil solo actúa sobre el usuario del token: los campos extra se ignoran.
  const r = await api.patch('/auth/perfil', { nombre: 'Intruso', id: 2, correo: 'turista@explorepuno.pe' }, { token: turista2 });
  assert.equal(r.status, 200);
  assert.equal(r.cuerpo.correo, 'turista2@explorepuno.pe');

  // Las rutas de otro usuario solo existen bajo /admin y exigen rol ADMIN.
  assert.equal((await api.patch('/admin/usuarios/2', { rol: 'ADMIN' }, { token: turista2 })).status, 403);
  assert.equal((await api.patch('/admin/usuarios/3', { rol: 'ADMIN' }, { token: turista2 })).status, 403, 'ni sobre sí mismo');

  const despues = (await pool.query("SELECT nombre, rol FROM usuarios WHERE correo = 'turista@explorepuno.pe'")).rows[0];
  assert.deepEqual(despues, antes);
});

pruebaBd('CA-07: un token con un rol falso en su contenido no da permisos', async ({ api }) => {
  const jwt = require('jsonwebtoken');
  const { JWT_PRUEBAS } = require('./helpers/bd');
  const turista2 = await api.login('turista2@explorepuno.pe');
  const datos = jwt.decode(turista2);
  // Mismo usuario y firma válida, pero dice ADMIN: el servidor lee el rol de la base.
  const conRolFalso = jwt.sign({ sub: datos.sub, rol: 'ADMIN' }, JWT_PRUEBAS.secreto, { jwtid: datos.jti, expiresIn: '1h' });
  assert.equal((await api.get('/admin/usuarios', { token: conRolFalso })).status, 403);
});
