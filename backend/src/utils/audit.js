// Registra una acción de administración en la tabla auditoria.
// Recibe el cliente de la transacción para que la acción y su registro se guarden juntos.
async function audit(db, { usuarioId, accion, entidad, entidadId, detalle }) {
  await db.query(
    `INSERT INTO auditoria (usuario_id, accion, entidad, entidad_id, detalle)
     VALUES ($1, $2, $3, $4, $5)`,
    [usuarioId ?? null, accion, entidad, entidadId == null ? null : String(entidadId), detalle ?? null],
  );
}

module.exports = audit;
